package com.noframe.site.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.auth.service.SessionConfigService;
import com.noframe.site.entity.SysSiteConfig;
import com.noframe.site.mapper.SysSiteConfigMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 站点配置公开接口测试。
 */
@ExtendWith(MockitoExtension.class)
class SiteConfigServiceTest {

    @Mock
    private SysSiteConfigMapper configMapper;
    @Mock
    private SessionConfigService sessionConfigService;

    private SiteConfigService siteConfigService;

    @BeforeEach
    void setUp() {
        siteConfigService = new SiteConfigService(configMapper, new ObjectMapper(), sessionConfigService);
    }

    @Test
    void publicConfigShouldExposeHomepageAndKeepPrivateGroupsHidden() {
        when(configMapper.selectList(any())).thenReturn(List.of(
                config("homepage", "homepage_scene_enabled", "true"),
                config("homepage", "homepage_title", "打破"),
                config("basic", "site_name", "NOFRAME"),
                config("ai", "ai_api_key", "secret")));

        Map<String, Map<String, String>> publicConfig = siteConfigService.getPublicConfig();

        assertTrue(publicConfig.containsKey("homepage"));
        assertEquals("true", publicConfig.get("homepage").get("homepage_scene_enabled"));
        assertEquals("打破", publicConfig.get("homepage").get("homepage_title"));
        assertEquals("NOFRAME", publicConfig.get("basic").get("site_name"));
        assertFalse(publicConfig.containsKey("ai"));
        assertFalse(publicConfig.values().stream()
                .flatMap(values -> values.values().stream())
                .anyMatch("secret"::equals));
    }

    private SysSiteConfig config(String group, String key, String value) {
        SysSiteConfig config = new SysSiteConfig();
        config.setConfigGroup(group);
        config.setConfigKey(key);
        config.setConfigValue(value);
        return config;
    }
}
