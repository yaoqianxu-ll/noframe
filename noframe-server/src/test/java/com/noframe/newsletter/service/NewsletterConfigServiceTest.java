package com.noframe.newsletter.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.noframe.site.entity.SysSiteConfig;
import com.noframe.site.mapper.SysSiteConfigMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NewsletterConfigServiceTest {

    @Mock
    private SysSiteConfigMapper configMapper;

    private SysSiteConfig config(String key, String value) {
        SysSiteConfig config = new SysSiteConfig();
        config.setConfigGroup("newsletter");
        config.setConfigKey(key);
        config.setConfigValue(value);
        return config;
    }

    @Test
    void shouldParseValidSettings() {
        List<SysSiteConfig> configs = new ArrayList<>();
        configs.add(config("newsletter_enabled", "true"));
        configs.add(config("newsletter_weekday", "3"));
        configs.add(config("newsletter_hour", "20"));
        configs.add(config("newsletter_minute", "30"));
        configs.add(config("newsletter_subject", "每周精选"));
        configs.add(config("newsletter_max_articles", "5"));
        when(configMapper.selectList(any(Wrapper.class))).thenReturn(configs);

        var settings = new NewsletterConfigService(configMapper).settings();

        assertTrue(settings.enabled());
        assertEquals(3, settings.weekday());
        assertEquals(20, settings.hour());
        assertEquals(30, settings.minute());
        assertEquals("每周精选", settings.subject());
        assertEquals(5, settings.maxArticles());
    }

    @Test
    void shouldFallbackAndClampInvalidValues() {
        List<SysSiteConfig> configs = new ArrayList<>();
        configs.add(config("newsletter_enabled", "false"));
        configs.add(config("newsletter_weekday", "99"));
        configs.add(config("newsletter_hour", "abc"));
        configs.add(config("newsletter_max_articles", "0"));
        when(configMapper.selectList(any(Wrapper.class))).thenReturn(configs);

        var settings = new NewsletterConfigService(configMapper).settings();

        assertFalse(settings.enabled());
        assertEquals(7, settings.weekday());
        assertEquals(9, settings.hour());
        assertEquals(0, settings.minute());
        assertEquals(1, settings.maxArticles());
        assertEquals("NOFRAME 本周精选", settings.subject());
    }
}
