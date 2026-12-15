package com.noframe.push.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.site.entity.SysSiteConfig;
import com.noframe.site.mapper.SysSiteConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Web Push 配置读取（管理后台 sys_site_config.push）。
 */
@Service
@RequiredArgsConstructor
public class WebPushConfigService {

    private final SysSiteConfigMapper configMapper;

    public WebPushSettings settings() {
        Map<String, String> values = new LinkedHashMap<>();
        configMapper.selectList(new LambdaQueryWrapper<SysSiteConfig>()
                        .eq(SysSiteConfig::getConfigGroup, "push"))
                .forEach(config -> values.put(config.getConfigKey(),
                        config.getConfigValue() == null ? "" : config.getConfigValue()));
        boolean enabled = "true".equalsIgnoreCase(values.get("web_push_enabled"))
                || "1".equals(values.get("web_push_enabled"));
        String publicKey = safe(values.get("web_push_vapid_public_key"));
        String privateKey = safe(values.get("web_push_vapid_private_key"));
        String subject = StringUtils.hasText(values.get("web_push_subject"))
                ? values.get("web_push_subject").trim() : "mailto:hello@noframe.local";
        boolean configured = enabled && StringUtils.hasText(publicKey) && StringUtils.hasText(privateKey);
        return new WebPushSettings(enabled, configured, publicKey, privateKey, subject);
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    public record WebPushSettings(
            boolean enabled,
            boolean configured,
            String publicKey,
            String privateKey,
            String subject) {
    }
}
