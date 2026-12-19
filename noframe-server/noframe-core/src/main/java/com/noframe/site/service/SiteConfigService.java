package com.noframe.site.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.auth.service.SessionConfigService;
import com.noframe.common.exception.BusinessException;
import com.noframe.site.dto.SiteConfigUpdateRequest;
import com.noframe.site.entity.SysSiteConfig;
import com.noframe.site.mapper.SysSiteConfigMapper;
import com.noframe.site.vo.FooterVO;
import com.noframe.site.vo.SiteConfigVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Year;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 站点配置中心服务。
 */
@Service
@RequiredArgsConstructor
public class SiteConfigService {

    private static final List<String> GROUP_ORDER = List.of(
            "basic", "homepage", "copyright", "filing", "seo", "content", "map", "now", "other");
    private static final String STORAGE_GROUP = "storage";
    private static final String MAIL_GROUP = "mail";
    private static final String SECURITY_GROUP = "security";
    private static final String ALERT_GROUP = "alert";
    private static final String NEWSLETTER_GROUP = "newsletter";
    private static final String PUSH_GROUP = "push";
    private static final String OAUTH_GROUP = "oauth";
    private static final String PROXY_GROUP = "proxy";
    private static final String AI_GROUP = "ai";
    private static final String TELEGRAM_GROUP = "telegram";
    private static final String FEDERATION_GROUP = "federation";
    private static final String DIGEST_GROUP = "digest";
    private static final String IMAGE_GROUP = "image";
    private static final java.util.Set<String> SECRET_KEYS =
            java.util.Set.of("oss_access_key_secret", "mail_password",
                    "alert_webhook_url", "alert_webhook_secret",
                    "web_push_vapid_private_key", "oauth_github_client_secret", "oauth_gitee_client_secret",
                    "oauth_google_client_secret", "oauth_qq_client_secret",
                    "ai_api_key", "ai_chat_api_key",
                    "telegram_bot_token", "ap_private_key");
    private static final String MASK = "********";

    private final SysSiteConfigMapper configMapper;
    private final ObjectMapper objectMapper;
    private final SessionConfigService sessionConfigService;

    /**
     * 前台公开配置：按分组返回键值，后台修改后立即生效。
     */
    public Map<String, Map<String, String>> getPublicConfig() {
        List<SysSiteConfig> configs = configMapper.selectList(new LambdaQueryWrapper<SysSiteConfig>()
                .orderByAsc(SysSiteConfig::getSort));
        Map<String, Map<String, String>> grouped = new LinkedHashMap<>();
        GROUP_ORDER.forEach(group -> grouped.put(group, new LinkedHashMap<>()));
        for (SysSiteConfig config : configs) {
            // 存储 / 邮件 / 告警 / 订阅推送 / 第三方登录配置包含密钥或仅后台使用，禁止下发到前台
            if (STORAGE_GROUP.equals(config.getConfigGroup()) || MAIL_GROUP.equals(config.getConfigGroup())
                    || SECURITY_GROUP.equals(config.getConfigGroup()) || ALERT_GROUP.equals(config.getConfigGroup())
                    || NEWSLETTER_GROUP.equals(config.getConfigGroup()) || PUSH_GROUP.equals(config.getConfigGroup())
                    || OAUTH_GROUP.equals(config.getConfigGroup()) || PROXY_GROUP.equals(config.getConfigGroup())
                    || AI_GROUP.equals(config.getConfigGroup()) || TELEGRAM_GROUP.equals(config.getConfigGroup())
                    || FEDERATION_GROUP.equals(config.getConfigGroup()) || DIGEST_GROUP.equals(config.getConfigGroup())
                    || IMAGE_GROUP.equals(config.getConfigGroup())) {
                continue;
            }
            grouped.computeIfAbsent(config.getConfigGroup(), key -> new LinkedHashMap<>())
                    .put(config.getConfigKey(), config.getConfigValue() == null ? "" : config.getConfigValue());
        }
        return grouped;
    }

    public List<SiteConfigVO> listAll() {
        return configMapper.selectList(new LambdaQueryWrapper<SysSiteConfig>()
                        .orderByAsc(SysSiteConfig::getConfigGroup)
                        .orderByAsc(SysSiteConfig::getSort))
                .stream().map(this::toVO).toList();
    }

    @Transactional
    public void updateConfigs(SiteConfigUpdateRequest request) {
        for (SiteConfigUpdateRequest.ConfigItem item : request.getConfigs()) {
            SysSiteConfig existing = configMapper.selectOne(new LambdaQueryWrapper<SysSiteConfig>()
                    .eq(SysSiteConfig::getConfigKey, item.getConfigKey()));
            if (existing == null) {
                throw new BusinessException("配置项不存在：" + item.getConfigKey());
            }
            // Secret 不回显：留空或保留掩码表示不修改
            if (SECRET_KEYS.contains(item.getConfigKey())
                    && (!StringUtils.hasText(item.getConfigValue()) || MASK.equals(item.getConfigValue()))) {
                continue;
            }
            configMapper.update(null, new LambdaUpdateWrapper<SysSiteConfig>()
                    .eq(SysSiteConfig::getId, existing.getId())
                    .set(SysSiteConfig::getConfigValue, item.getConfigValue() == null ? "" : item.getConfigValue()));
        }
        sessionConfigService.apply();
    }

    /**
     * 告警转发配置：优先读取系统配置，Webhook 地址为空时回退到环境变量。
     */
    public AlertSettings getAlertSettings() {
        Map<String, String> values = new LinkedHashMap<>();
        configMapper.selectList(new LambdaQueryWrapper<SysSiteConfig>()
                        .eq(SysSiteConfig::getConfigGroup, ALERT_GROUP))
                .forEach(config -> values.put(config.getConfigKey(),
                        config.getConfigValue() == null ? "" : config.getConfigValue()));
        return new AlertSettings(
                parseBoolean(values.get("alert_webhook_enabled"), false),
                values.getOrDefault("alert_webhook_type", "DINGTALK"),
                values.getOrDefault("alert_webhook_url", ""),
                values.getOrDefault("alert_webhook_secret", ""));
    }

    public record AlertSettings(boolean enabled, String type, String webhookUrl, String secret) {
    }

    /**
     * Footer 动态配置。
     */
    public FooterVO getFooter() {
        Map<String, String> values = new LinkedHashMap<>();
        configMapper.selectList(null).forEach(config -> values.put(config.getConfigKey(), config.getConfigValue()));

        FooterVO footer = new FooterVO();
        footer.setSiteName(values.getOrDefault("site_name", "NOFRAME"));
        footer.setCopyrightOwner(values.getOrDefault("copyright_owner", "NOFRAME"));
        footer.setCopyrightStatement(values.getOrDefault("copyright_statement", ""));
        footer.setPoweredBy(values.getOrDefault("powered_by", ""));
        footer.setShowCopyright(parseBoolean(values.get("show_copyright"), true));

        String startYear = values.getOrDefault("copyright_start_year", "");
        String displayYear = values.getOrDefault("copyright_display_year", "");
        String currentYear = String.valueOf(Year.now().getValue());
        if (StringUtils.hasText(displayYear)) {
            footer.setCopyrightYear(displayYear);
        } else if (StringUtils.hasText(startYear) && !startYear.equals(currentYear)) {
            footer.setCopyrightYear(startYear + "–" + currentYear);
        } else {
            footer.setCopyrightYear(currentYear);
        }

        footer.setIcpNumber(values.getOrDefault("icp_number", ""));
        footer.setIcpLink(values.getOrDefault("icp_link", ""));
        footer.setShowIcp(parseBoolean(values.get("show_icp"), false));
        footer.setPoliceNumber(values.getOrDefault("police_number", ""));
        footer.setPoliceLink(values.getOrDefault("police_link", ""));
        footer.setShowPolice(parseBoolean(values.get("show_police"), false));
        footer.setFooterExtra(values.getOrDefault("footer_extra", ""));
        footer.setSocialLinks(parseSocialLinks(values.get("social_links")));
        return footer;
    }

    private List<FooterVO.SocialLink> parseSocialLinks(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    private boolean parseBoolean(String value, boolean defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        return "true".equalsIgnoreCase(value) || "1".equals(value);
    }

    private SiteConfigVO toVO(SysSiteConfig config) {
        SiteConfigVO vo = new SiteConfigVO();
        vo.setId(config.getId());
        vo.setConfigGroup(config.getConfigGroup());
        vo.setConfigKey(config.getConfigKey());
        if (SECRET_KEYS.contains(config.getConfigKey()) && StringUtils.hasText(config.getConfigValue())) {
            vo.setConfigValue(MASK);
        } else {
            vo.setConfigValue(config.getConfigValue());
        }
        vo.setConfigType(config.getConfigType());
        vo.setDescription(config.getDescription());
        vo.setSort(config.getSort());
        return vo;
    }
}
