package com.noframe.file.service;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.config.NoframeProperties;
import com.noframe.file.service.StorageConfigService.OssSettings;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 文件存储服务：优先 OSS 前端直传，配置不完整时回退本地存储。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileStorageService {

    private final NoframeProperties properties;
    private final StorageConfigService storageConfigService;
    private final ObjectMapper objectMapper;

    public OssSettings settings() {
        return storageConfigService.settings();
    }

    public boolean isOssEnabled() {
        return settings().active();
    }

    /**
     * 生成 OSS PostObject 上传凭证。
     */
    public Map<String, String> buildOssForm(String objectKey, long maxSize) {
        OssSettings oss = requireOss();
        try {
            long expireAt = System.currentTimeMillis() + properties.getOss().getUploadPolicyExpireSeconds() * 1000L;
            Map<String, Object> policyDocument = new LinkedHashMap<>();
            policyDocument.put("expiration", Instant.ofEpochMilli(expireAt).toString());
            policyDocument.put("conditions", List.of(
                    // OSS PostObject 要求 content-length-range 使用数组形式，对象形式会返回 InvalidPolicyDocument
                    List.of("content-length-range", 0, maxSize),
                    List.of("starts-with", "$key", objectKey.substring(0, objectKey.lastIndexOf('/') + 1))
            ));
            String policy = Base64.getEncoder()
                    .encodeToString(objectMapper.writeValueAsBytes(policyDocument));
            String signature = hmacSha1(oss.accessKeySecret(), policy);

            Map<String, String> fields = new LinkedHashMap<>();
            fields.put("key", objectKey);
            fields.put("policy", policy);
            fields.put("OSSAccessKeyId", oss.accessKeyId());
            fields.put("Signature", signature);
            fields.put("success_action_status", "200");
            return fields;
        } catch (Exception e) {
            throw new BusinessException("生成上传凭证失败");
        }
    }

    public String ossHost() {
        return ossHost(requireOss());
    }

    public String publicUrl(String objectKey) {
        OssSettings oss = settings();
        if (oss.active()) {
            String base = oss.publicBaseUrl();
            if (base != null && !base.isBlank()) {
                return ensureScheme(base) + "/" + objectKey;
            }
            return ossHost(oss) + "/" + objectKey;
        }
        return trimTrailingSlash(properties.getStorage().getLocalBaseUrl()) + "/" + objectKey;
    }

    /**
     * 本地存储：将文件写入本地目录。
     */
    public void storeLocal(MultipartFile file, String objectKey) {
        try {
            Path root = Paths.get(properties.getStorage().getLocalDir()).toAbsolutePath().normalize();
            Path target = root.resolve(objectKey).normalize();
            if (!target.startsWith(root)) {
                throw new BusinessException("非法的文件路径");
            }
            Files.createDirectories(target.getParent());
            file.transferTo(target.toFile());
        } catch (IOException e) {
            log.error("本地文件保存失败", e);
            throw new BusinessException("文件保存失败");
        }
    }

    public boolean exists(String objectKey) {
        OssSettings oss = settings();
        if (oss.active()) {
            OSS client = buildOssClient(oss);
            try {
                return client.doesObjectExist(oss.bucket(), objectKey);
            } catch (Exception e) {
                log.warn("检查 OSS 对象失败: {}", e.getMessage());
                return false;
            } finally {
                client.shutdown();
            }
        }
        return Files.exists(Paths.get(properties.getStorage().getLocalDir()).resolve(objectKey));
    }

    public void delete(String objectKey) {
        OssSettings oss = settings();
        if (oss.active()) {
            OSS client = buildOssClient(oss);
            try {
                client.deleteObject(oss.bucket(), objectKey);
            } finally {
                client.shutdown();
            }
            return;
        }
        try {
            Files.deleteIfExists(Paths.get(properties.getStorage().getLocalDir()).resolve(objectKey));
        } catch (IOException e) {
            log.warn("本地文件删除失败: {}", e.getMessage());
        }
    }

    private OssSettings requireOss() {
        OssSettings oss = settings();
        if (!oss.active()) {
            throw new BusinessException("OSS 配置不完整，已回退本地存储");
        }
        return oss;
    }

    private String ossHost(OssSettings oss) {
        String endpoint = oss.endpoint();
        if (endpoint == null || endpoint.isBlank()) {
            throw new BusinessException("OSS 配置不完整");
        }
        String clean = endpoint.replaceFirst("^https?://", "").replaceAll("/$", "");
        return "https://" + oss.bucket() + "." + clean;
    }

    private OSS buildOssClient(OssSettings oss) {
        return new OSSClientBuilder().build(oss.endpoint(), oss.accessKeyId(), oss.accessKeySecret());
    }

    private String hmacSha1(String secret, String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA1");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA1"));
        return Base64.getEncoder().encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }

    /**
     * 公开访问域名允许省略协议，统一补 https://，避免返回相对地址。
     */
    private String ensureScheme(String value) {
        String trimmed = trimTrailingSlash(value.trim());
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed;
        }
        return "https://" + trimmed;
    }

    private String trimTrailingSlash(String value) {
        return value.replaceAll("/$", "");
    }
}
