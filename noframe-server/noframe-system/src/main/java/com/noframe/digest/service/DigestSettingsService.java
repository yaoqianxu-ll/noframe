package com.noframe.digest.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.site.entity.SysSiteConfig;
import com.noframe.site.mapper.SysSiteConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 站长日报调度配置（sys_site_config.digest）：开关与每日生成时间。
 */
@Service
@RequiredArgsConstructor
public class DigestSettingsService {

    private static final String GROUP = "digest";
    private static final String KEY_ENABLED = "digest_enabled";
    private static final String KEY_TIME = "digest_time";
    private static final String DEFAULT_TIME = "09:00";
    private static final Pattern TIME_PATTERN = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");

    private final SysSiteConfigMapper configMapper;

    /**
     * 读取日报调度设置，缺省为「启用 + 09:00」。
     */
    public DigestSettings settings() {
        Map<String, String> values = new LinkedHashMap<>();
        configMapper.selectList(new LambdaQueryWrapper<SysSiteConfig>()
                        .eq(SysSiteConfig::getConfigGroup, GROUP))
                .forEach(config -> values.put(config.getConfigKey(),
                        config.getConfigValue() == null ? "" : config.getConfigValue()));
        String rawEnabled = values.get(KEY_ENABLED);
        boolean enabled = !StringUtils.hasText(rawEnabled)
                || "true".equalsIgnoreCase(rawEnabled.trim())
                || "1".equals(rawEnabled.trim());
        String rawTime = values.get(KEY_TIME);
        String time = StringUtils.hasText(rawTime) && TIME_PATTERN.matcher(rawTime.trim()).matches()
                ? rawTime.trim() : DEFAULT_TIME;
        return new DigestSettings(enabled, time);
    }

    /**
     * 保存日报调度设置：写入 sys_site_config（键不存在时补建，保证幂等）。
     */
    @Transactional
    public DigestSettings update(boolean enabled, String time) {
        String normalized = time == null ? "" : time.trim();
        if (!TIME_PATTERN.matcher(normalized).matches()) {
            throw new BusinessException("生成时间格式必须为 HH:mm");
        }
        upsert(KEY_ENABLED, String.valueOf(enabled), "boolean",
                "是否启用站长日报（每日定时生成并发通知 / 邮件）", 1);
        upsert(KEY_TIME, normalized, "text",
                "站长日报每日生成时间（HH:mm，服务端时区）", 2);
        return new DigestSettings(enabled, normalized);
    }

    private void upsert(String key, String value, String type, String description, int sort) {
        SysSiteConfig existing = configMapper.selectOne(new LambdaQueryWrapper<SysSiteConfig>()
                .eq(SysSiteConfig::getConfigKey, key));
        if (existing == null) {
            SysSiteConfig config = new SysSiteConfig();
            config.setConfigGroup(GROUP);
            config.setConfigKey(key);
            config.setConfigValue(value);
            config.setConfigType(type);
            config.setDescription(description);
            config.setSort(sort);
            configMapper.insert(config);
            return;
        }
        configMapper.update(null, new LambdaUpdateWrapper<SysSiteConfig>()
                .eq(SysSiteConfig::getId, existing.getId())
                .set(SysSiteConfig::getConfigValue, value));
    }

    /**
     * @param enabled 是否启用每日自动生成
     * @param time    每日生成时间（HH:mm）
     */
    public record DigestSettings(boolean enabled, String time) {

        public int hour() {
            return Integer.parseInt(time.substring(0, 2));
        }

        public int minute() {
            return Integer.parseInt(time.substring(3));
        }
    }
}
