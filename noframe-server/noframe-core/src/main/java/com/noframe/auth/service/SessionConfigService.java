package com.noframe.auth.service;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.config.SaTokenConfig;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.site.entity.SysSiteConfig;
import com.noframe.site.mapper.SysSiteConfigMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * 会话有效期配置：登录有效期与无操作超时，可在后台「安全配置」中修改。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SessionConfigService {

    private static final String GROUP = "security";
    private static final String KEY_TOKEN_DAYS = "session_token_timeout_days";
    private static final String KEY_ACTIVE_MINUTES = "session_active_timeout_minutes";
    private static final long MAX_TOKEN_DAYS = 3650;
    private static final long MAX_ACTIVE_MINUTES = 525600;

    private final SysSiteConfigMapper configMapper;

    @EventListener(ApplicationReadyEvent.class)
    public void applyOnStartup() {
        try {
            apply();
        } catch (Exception e) {
            log.warn("加载安全配置失败，继续使用默认会话配置: {}", e.getMessage());
        }
    }

    /**
     * 读取数据库配置并应用到 Sa-Token；配置非法时抛出异常以阻止保存。
     */
    public void apply() {
        Map<String, String> values = new HashMap<>();
        configMapper.selectList(new LambdaQueryWrapper<SysSiteConfig>()
                        .eq(SysSiteConfig::getConfigGroup, GROUP))
                .forEach(config -> values.put(config.getConfigKey(), config.getConfigValue()));

        SaTokenConfig config = SaManager.getConfig();
        long tokenSeconds = config.getTimeout();
        String tokenDaysValue = values.get(KEY_TOKEN_DAYS);
        if (StringUtils.hasText(tokenDaysValue)) {
            long days = parseLong(tokenDaysValue.trim(), "登录有效期");
            if (days < 1 || days > MAX_TOKEN_DAYS) {
                throw new BusinessException("登录有效期需在 1-" + MAX_TOKEN_DAYS + " 天之间");
            }
            tokenSeconds = days * 86400;
        }

        long activeSeconds = config.getActiveTimeout();
        String activeMinutesValue = values.get(KEY_ACTIVE_MINUTES);
        if (StringUtils.hasText(activeMinutesValue)) {
            long minutes = parseLong(activeMinutesValue.trim(), "无操作超时");
            if (minutes < 0 || minutes > MAX_ACTIVE_MINUTES) {
                throw new BusinessException("无操作超时需在 0-" + MAX_ACTIVE_MINUTES + " 分钟之间（0 表示不启用）");
            }
            activeSeconds = minutes * 60;
        }

        config.setTimeout(tokenSeconds);
        // Sa-Token 中 -1 才表示关闭活跃超时；0 会被解释为“立即过期”
        config.setActiveTimeout(activeSeconds > 0 ? activeSeconds : -1);
        log.info("会话配置已应用: tokenTimeout={}秒, activeTimeout={}", tokenSeconds, activeSeconds > 0 ? activeSeconds + "秒" : "关闭");
    }

    private long parseLong(String value, String name) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new BusinessException(name + "必须为整数");
        }
    }
}
