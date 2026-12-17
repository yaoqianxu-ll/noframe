package com.noframe.proxy.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.site.entity.SysSiteConfig;
import com.noframe.site.mapper.SysSiteConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 代理控制台配置（管理后台 sys_site_config.proxy）。
 */
@Service
@RequiredArgsConstructor
public class ProxyConfigService {

    private final SysSiteConfigMapper configMapper;

    public ProxyConsoleSettings settings() {
        Map<String, String> values = new LinkedHashMap<>();
        configMapper.selectList(new LambdaQueryWrapper<SysSiteConfig>()
                        .eq(SysSiteConfig::getConfigGroup, "proxy"))
                .forEach(config -> values.put(config.getConfigKey(),
                        config.getConfigValue() == null ? "" : config.getConfigValue()));
        String controllerUrl = clean(values.get("proxy_controller_url"));
        String testUrl = clean(values.get("proxy_test_url"));
        if (!StringUtils.hasText(testUrl)) {
            testUrl = "https://www.gstatic.com/generate_204";
        }
        return new ProxyConsoleSettings(controllerUrl, testUrl);
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    public record ProxyConsoleSettings(String controllerUrl, String testUrl) {
    }
}
