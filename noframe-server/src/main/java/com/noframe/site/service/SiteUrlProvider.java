package com.noframe.site.service;

import com.noframe.config.NoframeProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Map;

/**
 * 站点地址与基础信息读取，供 Feed、推送等非 Controller 场景使用。
 */
@Component
@RequiredArgsConstructor
public class SiteUrlProvider {

    private final SiteConfigService siteConfigService;
    private final NoframeProperties properties;

    public String domain() {
        String domain = basic().getOrDefault("site_domain", "");
        if (!StringUtils.hasText(domain)) {
            domain = properties.getSiteUrl();
        }
        return domain.replaceAll("/$", "");
    }

    public String siteName() {
        String name = basic().getOrDefault("site_name", "");
        return StringUtils.hasText(name) ? name : "NOFRAME";
    }

    public String siteDescription() {
        String description = basic().getOrDefault("site_description", "");
        return StringUtils.hasText(description) ? description : siteName();
    }

    private Map<String, String> basic() {
        return siteConfigService.getPublicConfig().getOrDefault("basic", Map.of());
    }
}
