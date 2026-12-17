package com.noframe.newsletter.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.site.entity.SysSiteConfig;
import com.noframe.site.mapper.SysSiteConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Newsletter 配置读取（管理后台 sys_site_config.newsletter）。
 */
@Service
@RequiredArgsConstructor
public class NewsletterConfigService {

    private final SysSiteConfigMapper configMapper;

    public NewsletterSettings settings() {
        Map<String, String> values = new LinkedHashMap<>();
        configMapper.selectList(new LambdaQueryWrapper<SysSiteConfig>()
                        .eq(SysSiteConfig::getConfigGroup, "newsletter"))
                .forEach(config -> values.put(config.getConfigKey(),
                        config.getConfigValue() == null ? "" : config.getConfigValue()));
        boolean enabled = "true".equalsIgnoreCase(values.get("newsletter_enabled"))
                || "1".equals(values.get("newsletter_enabled"));
        int weekday = clamp(parseInt(values.get("newsletter_weekday"), 1), 1, 7);
        int hour = clamp(parseInt(values.get("newsletter_hour"), 9), 0, 23);
        int minute = clamp(parseInt(values.get("newsletter_minute"), 0), 0, 59);
        String subject = StringUtils.hasText(values.get("newsletter_subject"))
                ? values.get("newsletter_subject").trim() : "NOFRAME 本周精选";
        int maxArticles = clamp(parseInt(values.get("newsletter_max_articles"), 8), 1, 30);
        return new NewsletterSettings(enabled, weekday, hour, minute, subject, maxArticles);
    }

    private int parseInt(String value, int defaultValue) {
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public record NewsletterSettings(
            boolean enabled,
            int weekday,
            int hour,
            int minute,
            String subject,
            int maxArticles) {
    }
}
