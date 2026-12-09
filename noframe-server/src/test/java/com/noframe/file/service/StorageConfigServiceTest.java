package com.noframe.file.service;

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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * OSS 配置解析与本地回退测试。
 */
@ExtendWith(MockitoExtension.class)
class StorageConfigServiceTest {

    @Mock
    private SysSiteConfigMapper configMapper;

    private StorageConfigService service;
    private NoframeProperties properties;

    @BeforeEach
    void setUp() {
        properties = new NoframeProperties();
        properties.getOss().setEnabled(true);
        service = new StorageConfigService(configMapper, properties);
    }

    private SysSiteConfig config(String key, String value) {
        SysSiteConfig config = new SysSiteConfig();
        config.setConfigGroup("storage");
        config.setConfigKey(key);
        config.setConfigValue(value);
        return config;
    }

    @Test
    void completeDatabaseConfigShouldActivateOss() {
        List<SysSiteConfig> configs = new ArrayList<>();
        configs.add(config("oss_enabled", "true"));
        configs.add(config("oss_endpoint", "oss-cn-hangzhou.aliyuncs.com"));
        configs.add(config("oss_bucket", "noframe-public"));
        configs.add(config("oss_access_key_id", "ak"));
        configs.add(config("oss_access_key_secret", "sk"));
        when(configMapper.selectList(any(Wrapper.class))).thenReturn(configs);

        var settings = service.settings();

        assertTrue(settings.active());
        assertTrue(settings.configured());
        assertTrue(settings.enabled());
    }

    @Test
    void missingSecretShouldFallBackToLocal() {
        List<SysSiteConfig> configs = new ArrayList<>();
        configs.add(config("oss_enabled", "true"));
        configs.add(config("oss_endpoint", "oss-cn-hangzhou.aliyuncs.com"));
        configs.add(config("oss_bucket", "noframe-public"));
        configs.add(config("oss_access_key_id", "ak"));
        when(configMapper.selectList(any(Wrapper.class))).thenReturn(configs);

        var settings = service.settings();

        assertFalse(settings.active());
        assertFalse(settings.configured());
    }

    @Test
    void disabledOssShouldNotBeActiveEvenWithCredentials() {
        List<SysSiteConfig> configs = new ArrayList<>();
        configs.add(config("oss_enabled", "false"));
        configs.add(config("oss_endpoint", "oss-cn-hangzhou.aliyuncs.com"));
        configs.add(config("oss_bucket", "noframe-public"));
        configs.add(config("oss_access_key_id", "ak"));
        configs.add(config("oss_access_key_secret", "sk"));
        when(configMapper.selectList(any(Wrapper.class))).thenReturn(configs);

        var settings = service.settings();

        assertFalse(settings.active());
        assertFalse(settings.enabled());
    }

    @Test
    void blankDatabaseFieldsShouldFallBackToEnvironment() {
        properties.getOss().setEndpoint("oss-cn-beijing.aliyuncs.com");
        properties.getOss().setBucket("env-bucket");
        properties.getOss().setAccessKeyId("env-ak");
        properties.getOss().setAccessKeySecret("env-sk");
        when(configMapper.selectList(any(Wrapper.class))).thenReturn(List.of());

        var settings = service.settings();

        assertTrue(settings.active());
        assertTrue(settings.endpoint().contains("beijing"));
    }
}
