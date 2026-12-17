package com.noframe.file.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.config.NoframeProperties;
import com.noframe.site.entity.SysSiteConfig;
import com.noframe.site.mapper.SysSiteConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 存储配置解析：
 * 1. 管理后台 sys_site_config(storage) 优先；
 * 2. 未填写的字段回退到环境变量 / application.yml；
 * 3. OSS 默认启用，但凭证不完整时自动回退本地存储。
 */
@Service
@RequiredArgsConstructor
public class StorageConfigService {

    private final SysSiteConfigMapper configMapper;
    private final NoframeProperties properties;

    public OssSettings settings() {
        Map<String, String> values = new LinkedHashMap<>();
        configMapper.selectList(new LambdaQueryWrapper<SysSiteConfig>()
                        .eq(SysSiteConfig::getConfigGroup, "storage"))
                .forEach(config -> values.put(config.getConfigKey(), config.getConfigValue()));

        boolean enabled = parseBoolean(values.get("oss_enabled"), properties.getOss().isEnabled());
        String endpoint = firstNonBlank(values.get("oss_endpoint"), properties.getOss().getEndpoint());
        String accessKeyId = firstNonBlank(values.get("oss_access_key_id"), properties.getOss().getAccessKeyId());
        String accessKeySecret = firstNonBlank(values.get("oss_access_key_secret"), properties.getOss().getAccessKeySecret());
        String bucket = firstNonBlank(values.get("oss_bucket"), properties.getOss().getBucket());
        String publicBaseUrl = firstNonBlank(values.get("oss_public_base_url"), properties.getOss().getPublicBaseUrl());

        boolean configured = StringUtils.hasText(endpoint)
                && StringUtils.hasText(accessKeyId)
                && StringUtils.hasText(accessKeySecret)
                && StringUtils.hasText(bucket);
        return new OssSettings(enabled && configured, enabled, configured,
                endpoint, accessKeyId, accessKeySecret, bucket, publicBaseUrl);
    }

    private boolean parseBoolean(String value, boolean defaultValue) {
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        return "true".equalsIgnoreCase(value) || "1".equals(value);
    }

    private String firstNonBlank(String value, String fallback) {
        return StringUtils.hasText(value) ? value.trim() : (fallback == null ? "" : fallback.trim());
    }

    /**
     * @param active         是否真正使用 OSS（启用且配置完整）
     * @param enabled        是否启用 OSS（可能配置不完整）
     * @param configured     凭证是否完整
     */
    public record OssSettings(
            boolean active,
            boolean enabled,
            boolean configured,
            String endpoint,
            String accessKeyId,
            String accessKeySecret,
            String bucket,
            String publicBaseUrl) {
    }
}
