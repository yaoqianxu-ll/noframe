package com.noframe.ai.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.site.entity.SysSiteConfig;
import com.noframe.site.mapper.SysSiteConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 从管理后台「AI / 语义检索」配置读取运行参数。
 * 每次读取都取最新配置，保存后无需重启。
 */
@Service
@RequiredArgsConstructor
public class AiConfigService {

    private static final String AI_GROUP = "ai";
    private static final int DEFAULT_DIM = 1024;
    private static final int DEFAULT_TOP_K = 5;
    private static final double DEFAULT_MIN_SCORE = 0.25D;

    private final SysSiteConfigMapper configMapper;

    public AiSettings settings() {
        Map<String, String> values = new LinkedHashMap<>();
        for (SysSiteConfig config : configMapper.selectList(
                new LambdaQueryWrapper<SysSiteConfig>().eq(SysSiteConfig::getConfigGroup, AI_GROUP))) {
            values.put(config.getConfigKey(), config.getConfigValue() == null ? "" : config.getConfigValue());
        }
        return new AiSettings(
                parseBoolean(values.get("ai_enabled")),
                trim(values.get("ai_base_url")),
                trim(values.get("ai_api_key")),
                trim(values.get("ai_embedding_model")),
                clamp(parseInt(values.get("ai_embedding_dim"), DEFAULT_DIM), 1, 8192),
                trim(values.get("ai_chat_base_url")),
                trim(values.get("ai_chat_api_key")),
                trim(values.get("ai_chat_model")),
                clamp(parseInt(values.get("ai_top_k"), DEFAULT_TOP_K), 1, 10),
                clamp(parseDouble(values.get("ai_min_score"), DEFAULT_MIN_SCORE), 0D, 1D),
                trim(values.get("ai_system_prompt"))
        );
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static boolean parseBoolean(String value) {
        return value != null && ("true".equalsIgnoreCase(value) || "1".equals(value));
    }

    private static int parseInt(String value, int fallback) {
        if (!StringUtils.hasText(value)) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static double parseDouble(String value, double fallback) {
        if (!StringUtils.hasText(value)) {
            return fallback;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
