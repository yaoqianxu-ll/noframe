package com.noframe.auth.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.noframe.config.NoframeProperties;
import com.noframe.site.entity.SysSiteConfig;
import com.noframe.site.mapper.SysSiteConfigMapper;
import org.junit.jupiter.api.BeforeEach;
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

/**
 * 邮件配置解析与回退测试。
 */
@ExtendWith(MockitoExtension.class)
class MailConfigServiceTest {

    @Mock
    private SysSiteConfigMapper configMapper;

    private NoframeProperties properties;
    private MailConfigService service;

    @BeforeEach
    void setUp() {
        properties = new NoframeProperties();
        service = new MailConfigService(configMapper, properties);
    }

    private SysSiteConfig config(String key, String value) {
        SysSiteConfig config = new SysSiteConfig();
        config.setConfigGroup("mail");
        config.setConfigKey(key);
        config.setConfigValue(value);
        return config;
    }

    @Test
    void completeDatabaseConfigShouldBeUsable() {
        List<SysSiteConfig> configs = new ArrayList<>();
        configs.add(config("mail_enabled", "true"));
        configs.add(config("mail_host", "smtp.example.com"));
        configs.add(config("mail_port", "465"));
        configs.add(config("mail_username", "noreply@example.com"));
        configs.add(config("mail_password", "secret"));
        configs.add(config("mail_from", "noreply@example.com"));
        configs.add(config("mail_ssl", "true"));
        when(configMapper.selectList(any(Wrapper.class))).thenReturn(configs);

        var settings = service.settings();

        assertTrue(settings.enabled());
        assertTrue(settings.configured());
        assertEquals("smtp.example.com", settings.host());
        assertEquals(465, settings.port());
        assertTrue(settings.ssl());
    }

    @Test
    void missingHostShouldNotBeConfigured() {
        when(configMapper.selectList(any(Wrapper.class))).thenReturn(List.of());

        var settings = service.settings();

        assertFalse(settings.configured());
        assertFalse(settings.enabled());
    }

    @Test
    void emptyDatabaseShouldFallBackToEnvironment() {
        properties.getMail().setEnabled(true);
        properties.getMail().setHost("smtp.env.com");
        properties.getMail().setPort(587);
        properties.getMail().setFrom("env@example.com");
        properties.getMail().setSsl(false);
        when(configMapper.selectList(any(Wrapper.class))).thenReturn(List.of());

        var settings = service.settings();

        assertTrue(settings.enabled());
        assertTrue(settings.configured());
        assertEquals("smtp.env.com", settings.host());
        assertEquals(587, settings.port());
        assertFalse(settings.ssl());
    }

    @Test
    void disabledConfigShouldRemainDisabled() {
        List<SysSiteConfig> configs = new ArrayList<>();
        configs.add(config("mail_enabled", "false"));
        configs.add(config("mail_host", "smtp.example.com"));
        configs.add(config("mail_from", "noreply@example.com"));
        when(configMapper.selectList(any(Wrapper.class))).thenReturn(configs);

        var settings = service.settings();

        assertFalse(settings.enabled());
        assertTrue(settings.configured());
    }
}
