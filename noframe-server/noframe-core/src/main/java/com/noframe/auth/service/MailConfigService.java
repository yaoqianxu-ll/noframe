package com.noframe.auth.service;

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
 * 邮件配置解析：管理后台 sys_site_config(mail) 优先，未填写的字段回退到环境变量。
 */
@Service
@RequiredArgsConstructor
public class MailConfigService {

    private final SysSiteConfigMapper configMapper;
    private final NoframeProperties properties;

    public MailSettings settings() {
        Map<String, String> values = new LinkedHashMap<>();
        configMapper.selectList(new LambdaQueryWrapper<SysSiteConfig>()
                        .eq(SysSiteConfig::getConfigGroup, "mail"))
                .forEach(config -> values.put(config.getConfigKey(), config.getConfigValue()));

        boolean enabled = parseBoolean(values.get("mail_enabled"), properties.getMail().isEnabled());
        String host = firstNonBlank(values.get("mail_host"), properties.getMail().getHost());
        int port = parsePort(values.get("mail_port"), properties.getMail().getPort());
        String username = firstNonBlank(values.get("mail_username"), properties.getMail().getUsername());
        String password = firstNonBlank(values.get("mail_password"), properties.getMail().getPassword());
        String from = firstNonBlank(values.get("mail_from"), properties.getMail().getFrom());
        boolean ssl = parseBoolean(values.get("mail_ssl"), properties.getMail().isSsl());

        boolean configured = StringUtils.hasText(host) && StringUtils.hasText(from);
        return new MailSettings(enabled, configured, host, port, username, password, from, ssl);
    }

    private boolean parseBoolean(String value, boolean defaultValue) {
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        return "true".equalsIgnoreCase(value) || "1".equals(value);
    }

    private int parsePort(String value, int defaultValue) {
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private String firstNonBlank(String value, String fallback) {
        return StringUtils.hasText(value) ? value.trim() : (fallback == null ? "" : fallback.trim());
    }

    public record MailSettings(
            boolean enabled,
            boolean configured,
            String host,
            int port,
            String username,
            String password,
            String from,
            boolean ssl) {
    }
}
