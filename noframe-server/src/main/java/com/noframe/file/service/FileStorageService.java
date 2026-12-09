package com.noframe.file.service;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.config.NoframeProperties;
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
 * 文件存储服务：支持阿里云 OSS 前端直传与本地存储（开发环境兜底）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileStorageService {

    private final NoframeProperties properties;
    private final ObjectMapper objectMapper;

    public boolean isOssEnabled() {
        return properties.getOss().isEnabled();
    }

    /**
     * 生成 OSS PostObject 上传凭证。
     */
    public Map<String, String> buildOssForm(String objectKey, long maxSize) {
        try {
            long expireAt = System.currentTimeMillis() + properties.getOss().getUploadPolicyExpireSeconds() * 1000L;
            Map<String, Object> policyDocument = new LinkedHashMap<>();
            policyDocument.put("expiration", Instant.ofEpochMilli(expireAt).toString());
            policyDocument.put("conditions", List.of(
                    Map.of("content-length-range", List.of(0, maxSize)),
                    List.of("starts-with", "$key", objectKey.substring(0, objectKey.lastIndexOf('/') + 1))
            ));
            String policy = Base64.getEncoder()
                    .encodeToString(objectMapper.writeValueAsBytes(policyDocument));
            String signature = hmacSha1(properties.getOss().getAccessKeySecret(), policy);

            Map<String, String> fields = new LinkedHashMap<>();
            fields.put("key", objectKey);
            fields.put("policy", policy);
            fields.put("OSSAccessKeyId", properties.getOss().getAccessKeyId());
            fields.put("Signature", signature);
            fields.put("success_action_status", "200");
            return fields;
        } catch (Exception e) {
            throw new BusinessException("生成上传凭证失败");
        }
    }

    public String ossHost() {
        String endpoint = properties.getOss().getEndpoint();
        if (endpoint == null || endpoint.isBlank()) {
            throw new BusinessException("OSS 配置不完整");
        }
        String clean = endpoint.replaceFirst("^https?://", "").replaceAll("/$", "");
        return "https://" + properties.getOss().getBucket() + "." + clean;
    }

    public String publicUrl(String objectKey) {
        if (isOssEnabled()) {
            String base = properties.getOss().getPublicBaseUrl();
            if (base != null && !base.isBlank()) {
                return trimTrailingSlash(base) + "/" + objectKey;
            }
            return ossHost() + "/" + objectKey;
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
        if (isOssEnabled()) {
            OSS client = buildOssClient();
            try {
                return client.doesObjectExist(properties.getOss().getBucket(), objectKey);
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
        if (isOssEnabled()) {
            OSS client = buildOssClient();
            try {
                client.deleteObject(properties.getOss().getBucket(), objectKey);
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

    private OSS buildOssClient() {
        return new OSSClientBuilder().build(
                properties.getOss().getEndpoint(),
                properties.getOss().getAccessKeyId(),
                properties.getOss().getAccessKeySecret());
    }

    private String hmacSha1(String secret, String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA1");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA1"));
        return Base64.getEncoder().encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }

    private String trimTrailingSlash(String value) {
        return value.replaceAll("/$", "");
    }
}
