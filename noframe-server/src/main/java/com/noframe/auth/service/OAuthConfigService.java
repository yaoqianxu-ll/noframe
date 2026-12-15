package com.noframe.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.site.entity.SysSiteConfig;
import com.noframe.site.mapper.SysSiteConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 第三方登录配置读取（管理后台 sys_site_config.oauth）。
 */
@Service
@RequiredArgsConstructor
public class OAuthConfigService {

    public static final String GITHUB = "GITHUB";
    public static final String GITEE = "GITEE";
    public static final String GOOGLE = "GOOGLE";
    public static final String QQ = "QQ";

    private final SysSiteConfigMapper configMapper;

    public OAuthSettings settings() {
        Map<String, String> values = new LinkedHashMap<>();
        configMapper.selectList(new LambdaQueryWrapper<SysSiteConfig>()
                        .eq(SysSiteConfig::getConfigGroup, "oauth"))
                .forEach(config -> values.put(config.getConfigKey(),
                        config.getConfigValue() == null ? "" : config.getConfigValue()));
        boolean enabled = parseBoolean(values.get("oauth_enabled"), true);
        ProviderConfig github = provider(values, GITHUB, "GitHub", "oauth_github");
        ProviderConfig gitee = provider(values, GITEE, "Gitee", "oauth_gitee");
        ProviderConfig google = provider(values, GOOGLE, "Google", "oauth_google");
        ProviderConfig qq = provider(values, QQ, "QQ", "oauth_qq");
        String googleProxy = safe(values.get("oauth_google_proxy"));
        return new OAuthSettings(enabled, github, gitee, google, qq, googleProxy);
    }

    public ProviderConfig requireProvider(String providerCode) {
        OAuthSettings settings = settings();
        if (!settings.enabled()) {
            throw new BusinessException("第三方登录暂未开启");
        }
        ProviderConfig provider = resolve(settings, providerCode);
        if (provider == null) {
            throw new BusinessException("不支持的第三方登录平台");
        }
        if (!provider.enabled() || !provider.configured()) {
            throw new BusinessException(provider.name() + " 登录尚未配置");
        }
        return provider;
    }

    public List<ProviderConfig> enabledProviders() {
        OAuthSettings settings = settings();
        if (!settings.enabled()) {
            return List.of();
        }
        return List.of(settings.github(), settings.gitee(), settings.google(), settings.qq()).stream()
                .filter(ProviderConfig::ready)
                .toList();
    }

    public ProviderConfig providerByCode(String providerCode) {
        OAuthSettings settings = settings();
        if (!settings.enabled()) {
            return null;
        }
        ProviderConfig provider = resolve(settings, providerCode);
        return provider != null && provider.ready() ? provider : null;
    }

    private ProviderConfig resolve(OAuthSettings settings, String providerCode) {
        if (!StringUtils.hasText(providerCode)) {
            return null;
        }
        String code = providerCode.trim().toUpperCase(Locale.ROOT);
        if (GITHUB.equals(code)) {
            return settings.github();
        }
        if (GITEE.equals(code)) {
            return settings.gitee();
        }
        if (GOOGLE.equals(code)) {
            return settings.google();
        }
        if (QQ.equals(code)) {
            return settings.qq();
        }
        return null;
    }

    private ProviderConfig provider(Map<String, String> values, String code, String name, String prefix) {
        boolean enabled = parseBoolean(values.get(prefix + "_enabled"), true);
        String clientId = safe(values.get(prefix + "_client_id"));
        String clientSecret = safe(values.get(prefix + "_client_secret"));
        boolean configured = StringUtils.hasText(clientId) && StringUtils.hasText(clientSecret);
        return new ProviderConfig(code, name, enabled, configured, clientId, clientSecret);
    }

    private boolean parseBoolean(String value, boolean defaultValue) {
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        return "true".equalsIgnoreCase(value) || "1".equals(value);
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    public record OAuthSettings(boolean enabled, ProviderConfig github, ProviderConfig gitee,
                                ProviderConfig google, ProviderConfig qq, String googleProxy) {
    }

    public record ProviderConfig(
            String code,
            String name,
            boolean enabled,
            boolean configured,
            String clientId,
            String clientSecret) {

        public boolean ready() {
            return enabled && configured;
        }
    }
}
