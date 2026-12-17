package com.noframe.file.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.common.constant.RedisKeys;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.config.NoframeProperties;
import com.noframe.file.dto.UploadPolicyRequest;
import com.noframe.file.entity.SysFile;
import com.noframe.file.mapper.FileReferenceMapper;
import com.noframe.file.mapper.SysFileMapper;
import com.noframe.file.vo.FileVO;
import com.noframe.file.vo.UploadPolicyVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 文件业务服务：上传凭证、文件记录、引用检查与删除。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileService {

    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp", "svg", "ico");
    private static final Set<String> AUDIO_EXTENSIONS = Set.of("mp3", "m4a", "aac", "ogg", "wav", "webm", "amr", "flac");
    private static final Set<String> VIDEO_EXTENSIONS = Set.of("mp4", "webm", "mov", "m4v", "ogv");
    private static final Set<String> ATTACHMENT_EXTENSIONS = Set.of(
            "pdf", "zip", "txt", "md", "doc", "docx", "xls", "xlsx", "ppt", "pptx");
    private static final Set<String> IMAGE_CATEGORIES =
            Set.of("logo", "avatar", "banner", "article", "project", "laboratory", "notes");
    private static final long MAX_IMAGE_SIZE = 20L * 1024 * 1024;
    private static final long MAX_AUDIO_SIZE = 20L * 1024 * 1024;
    private static final long MAX_VIDEO_SIZE = 100L * 1024 * 1024;
    private static final long MAX_ATTACHMENT_SIZE = 20L * 1024 * 1024;
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyyMM");

    private final SysFileMapper fileMapper;
    private final FileReferenceMapper referenceMapper;
    private final FileStorageService storageService;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final NoframeProperties properties;

    public UploadPolicyVO createUploadPolicy(UploadPolicyRequest request, Long userId) {
        return createUploadPolicy(request, userId, "/api/v1/admin/files/local-upload");
    }

    public UploadPolicyVO createUploadPolicy(UploadPolicyRequest request, Long userId, String localUploadPath) {
        String extension = validateAndGetExtension(request);
        long maxFileSize = maxFileSizeFor(extension, request.getFileType());
        if (request.getFileSize() > maxFileSize) {
            throw new BusinessException("文件大小不能超过" + maxFileSize / 1024 / 1024 + "MB");
        }
        String objectKey = "noframe/" + request.getCategory() + "/"
                + LocalDate.now().format(MONTH_FORMAT) + "/"
                + UUID.randomUUID().toString().replace("-", "") + "." + extension;

        String ticket = UUID.randomUUID().toString().replace("-", "");
        UploadTicket ticketData = new UploadTicket(
                objectKey, request.getCategory(), request.getBusiness(), userId,
                request.getFileName(), request.getFileType(), request.getFileSize(),
                System.currentTimeMillis());
        try {
            redisTemplate.opsForValue().set(RedisKeys.uploadTicket(ticket),
                    objectMapper.writeValueAsString(ticketData),
                    Duration.ofSeconds(properties.getOss().getUploadPolicyExpireSeconds()));
        } catch (Exception e) {
            throw new BusinessException("创建上传凭证失败");
        }

        UploadPolicyVO policy = new UploadPolicyVO();
        policy.setProvider(storageService.isOssEnabled() ? "oss" : "local");
        policy.setObjectKey(objectKey);
        policy.setPublicUrl(storageService.publicUrl(objectKey));
        policy.setTicket(ticket);
        policy.setExpiresAt(System.currentTimeMillis() + properties.getOss().getUploadPolicyExpireSeconds() * 1000L);
        if (storageService.isOssEnabled()) {
            policy.setUploadUrl(storageService.ossHost());
            policy.setMethod("POST");
            policy.setFields(storageService.buildOssForm(objectKey, maxFileSize));
        } else {
            policy.setUploadUrl(localUploadPath);
            policy.setMethod("POST");
            policy.setFields(new LinkedHashMap<>());
        }
        return policy;
    }

    public Map<String, String> uploadLocal(String ticketValue, MultipartFile file, Long userId) {
        if (storageService.isOssEnabled()) {
            throw new BusinessException("当前为 OSS 模式，请使用前端直传");
        }
        UploadTicket ticket = readTicket(ticketValue);
        if (!ticket.userId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "上传凭证不属于当前用户");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }
        validateFileName(ticket.fileName(), ticket.category());
        long maxFileSize = maxFileSizeFor(extensionOf(ticket.fileName()), ticket.fileType());
        if (file.getSize() > maxFileSize || ticket.fileSize() > maxFileSize) {
            throw new BusinessException("文件大小超过限制");
        }
        storageService.storeLocal(file, ticket.objectKey());
        Map<String, String> result = new LinkedHashMap<>();
        result.put("objectKey", ticket.objectKey());
        result.put("url", storageService.publicUrl(ticket.objectKey()));
        return result;
    }

    @Transactional
    public FileVO completeUpload(String ticketValue, Long userId) {
        UploadTicket ticket = readTicket(ticketValue);
        if (!ticket.userId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "上传凭证不属于当前用户");
        }
        if (!storageService.exists(ticket.objectKey())) {
            throw new BusinessException("文件尚未上传成功，请先完成上传");
        }
        SysFile file = new SysFile();
        file.setFileName(ticket.fileName());
        file.setFileType(ticket.fileType());
        file.setFileSize(ticket.fileSize());
        file.setObjectKey(ticket.objectKey());
        file.setUrl(storageService.publicUrl(ticket.objectKey()));
        file.setCategory(ticket.category());
        file.setUploadUserId(userId);
        file.setBusiness(ticket.business() == null ? "" : ticket.business());
        fileMapper.insert(file);
        redisTemplate.delete(RedisKeys.uploadTicket(ticketValue));
        return toVO(file);
    }

    public PageResult<FileVO> pageFiles(long page, long pageSize, String category, String business, String keyword) {
        LambdaQueryWrapper<SysFile> wrapper = new LambdaQueryWrapper<SysFile>().orderByDesc(SysFile::getCreateTime);
        if (StringUtils.hasText(category)) {
            wrapper.eq(SysFile::getCategory, category);
        }
        if (StringUtils.hasText(business)) {
            wrapper.eq(SysFile::getBusiness, business);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(SysFile::getFileName, keyword.trim());
        }
        Page<SysFile> result = fileMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toVO).toList(),
                result.getTotal(), page, pageSize);
    }

    @Transactional
    public void deleteFile(Long id) {
        SysFile file = fileMapper.selectById(id);
        if (file == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文件不存在");
        }
        long references = referenceMapper.countReferences(file.getUrl());
        if (references > 0) {
            throw new BusinessException("该文件正在被 " + references + " 处内容引用，请先解除引用后再删除");
        }
        storageService.delete(file.getObjectKey());
        fileMapper.deleteById(id);
    }

    private UploadTicket readTicket(String ticketValue) {
        String json = redisTemplate.opsForValue().get(RedisKeys.uploadTicket(ticketValue));
        if (json == null) {
            throw new BusinessException("上传凭证已失效，请重新上传");
        }
        try {
            return objectMapper.readValue(json, UploadTicket.class);
        } catch (Exception e) {
            throw new BusinessException("上传凭证无效");
        }
    }

    private String validateAndGetExtension(UploadPolicyRequest request) {
        validateFileName(request.getFileName(), request.getCategory());
        return extensionOf(request.getFileName());
    }

    private String extensionOf(String fileName) {
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    private long maxFileSizeFor(String extension, String fileType) {
        boolean video = VIDEO_EXTENSIONS.contains(extension)
                && (!AUDIO_EXTENSIONS.contains(extension) || (fileType != null && fileType.startsWith("video/")));
        long categoryMax;
        if (video) {
            categoryMax = MAX_VIDEO_SIZE;
        } else if (AUDIO_EXTENSIONS.contains(extension)) {
            categoryMax = MAX_AUDIO_SIZE;
        } else if (ATTACHMENT_EXTENSIONS.contains(extension)) {
            categoryMax = MAX_ATTACHMENT_SIZE;
        } else {
            categoryMax = MAX_IMAGE_SIZE;
        }
        return Math.min(categoryMax, properties.getOss().getMaxFileSize());
    }

    private void validateFileName(String fileName, String category) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            throw new BusinessException("文件缺少扩展名");
        }
        String extension = extensionOf(fileName);
        if ("chat".equals(category)) {
            if (!IMAGE_EXTENSIONS.contains(extension) && !AUDIO_EXTENSIONS.contains(extension)
                    && !VIDEO_EXTENSIONS.contains(extension)) {
                throw new BusinessException("聊天文件仅支持图片、音频或视频");
            }
            return;
        }
        if (IMAGE_CATEGORIES.contains(category) && !IMAGE_EXTENSIONS.contains(extension)) {
            throw new BusinessException("该分类只允许上传图片文件");
        }
        if (!IMAGE_CATEGORIES.contains(category) && !IMAGE_EXTENSIONS.contains(extension)
                && !ATTACHMENT_EXTENSIONS.contains(extension)) {
            throw new BusinessException("不支持的文件类型");
        }
    }

    private FileVO toVO(SysFile file) {
        FileVO vo = new FileVO();
        vo.setId(file.getId());
        vo.setFileName(file.getFileName());
        vo.setFileType(file.getFileType());
        vo.setFileSize(file.getFileSize());
        vo.setObjectKey(file.getObjectKey());
        vo.setUrl(file.getUrl());
        vo.setCategory(file.getCategory());
        vo.setUploadUserId(file.getUploadUserId());
        vo.setBusiness(file.getBusiness());
        vo.setCreateTime(file.getCreateTime());
        return vo;
    }

    /**
     * 上传凭证数据，保存在 Redis 中，一次性使用。
     */
    public record UploadTicket(
            String objectKey,
            String category,
            String business,
            Long userId,
            String fileName,
            String fileType,
            Long fileSize,
            Long createdAt) {
    }
}
