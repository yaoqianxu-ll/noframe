package com.noframe.federation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.noframe.site.entity.SysSiteConfig;
import com.noframe.site.mapper.SysSiteConfigMapper;
import com.noframe.site.service.SiteConfigService;
import com.noframe.site.service.SiteUrlProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * ActivityPub（联邦）配置读取。
 *
 * <p>配置存于 sys_site_config group=federation。首次需要密钥时（如生成 Actor 或对出站请求签名）
 * 自动生成 RSA 2048 密钥对，并以 PKCS#8（私钥）/ X.509（公钥）Base64 PEM 形式落库；私钥永不下发接口。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FederationConfigService {

    private static final String GROUP = "federation";
    private static final String DEFAULT_USERNAME = "blog";

    private final SysSiteConfigMapper configMapper;
    private final SiteUrlProvider siteUrlProvider;
    private final SiteConfigService siteConfigService;

    /**
     * 读取联邦配置，必要时生成并持久化 RSA 密钥对。
     */
    public FederationSettings settings() {
        Map<String, String> values = loadValues();
        boolean enabled = parseBoolean(values.get("ap_enabled"));
        String username = text(values.get("ap_username"), DEFAULT_USERNAME);
        String displayName = text(values.get("ap_display_name"), siteUrlProvider.siteName());
        String summary = text(values.get("ap_summary"), siteUrlProvider.siteDescription());
        KeyMaterial keys = ensureKeyMaterial(values);
        return new FederationSettings(enabled, username, displayName, summary,
                keys.publicKeyPem(), keys.privateKeyPem());
    }

    /**
     * 站点域名（含协议，去掉末尾斜杠）。
     */
    public String domain() {
        return siteUrlProvider.domain();
    }

    /**
     * Actor 图标：优先站点 logo，缺省回退到 /icon-512.png。
     */
    public String iconUrl() {
        Map<String, String> basic = siteConfigService.getPublicConfig().getOrDefault("basic", Map.of());
        String logo = basic.get("site_logo");
        if (StringUtils.hasText(logo)) {
            return logo.trim();
        }
        return domain() + "/icon-512.png";
    }

    private Map<String, String> loadValues() {
        Map<String, String> values = new LinkedHashMap<>();
        configMapper.selectList(new LambdaQueryWrapper<SysSiteConfig>()
                        .eq(SysSiteConfig::getConfigGroup, GROUP))
                .forEach(config -> values.put(config.getConfigKey(),
                        config.getConfigValue() == null ? "" : config.getConfigValue()));
        return values;
    }

    /**
     * 确保存在可用的 RSA 密钥对；已存在则直接复用，否则生成后落库。
     */
    private synchronized KeyMaterial ensureKeyMaterial(Map<String, String> values) {
        String privatePem = values.get("ap_private_key");
        String publicPem = values.get("ap_public_key");
        if (StringUtils.hasText(privatePem) && StringUtils.hasText(publicPem)) {
            return new KeyMaterial(publicPem.trim(), privatePem.trim());
        }
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair keyPair = generator.generateKeyPair();
            String newPrivatePem = toPem("PRIVATE KEY", keyPair.getPrivate().getEncoded());
            String newPublicPem = toPem("PUBLIC KEY", keyPair.getPublic().getEncoded());
            saveConfigValue(values, "ap_private_key", newPrivatePem, "password",
                    "ActivityPub 私钥（PKCS#8 PEM，已配置时不回显，留空表示不修改）", 5);
            saveConfigValue(values, "ap_public_key", newPublicPem, "text",
                    "ActivityPub 公钥（X.509 PEM），随 Actor publicKey 下发", 6);
            log.info("ActivityPub 密钥对已自动生成并写入 sys_site_config");
            return new KeyMaterial(newPublicPem, newPrivatePem);
        } catch (Exception e) {
            throw new IllegalStateException("生成 ActivityPub RSA 密钥失败: " + e.getMessage(), e);
        }
    }

    /**
     * 写入配置项：不存在则插入，存在则更新其值（并发安全由调用方同步保证）。
     */
    private void saveConfigValue(Map<String, String> values, String key, String value,
                                 String type, String description, int sort) {
        SysSiteConfig existing = configMapper.selectOne(new LambdaQueryWrapper<SysSiteConfig>()
                .eq(SysSiteConfig::getConfigKey, key)
                .last("LIMIT 1"));
        if (existing == null) {
            SysSiteConfig config = new SysSiteConfig();
            config.setConfigGroup(GROUP);
            config.setConfigKey(key);
            config.setConfigValue(value);
            config.setConfigType(type);
            config.setDescription(description);
            config.setSort(sort);
            configMapper.insert(config);
        } else {
            configMapper.update(null, new LambdaUpdateWrapper<SysSiteConfig>()
                    .eq(SysSiteConfig::getId, existing.getId())
                    .set(SysSiteConfig::getConfigValue, value)
                    .set(SysSiteConfig::getConfigType, type));
        }
        values.put(key, value);
    }

    /**
     * 将 DER 编码的密钥按 Base64 PEM 包装（每 64 字符换行）。
     */
    private String toPem(String type, byte[] encoded) {
        String base64 = Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(encoded);
        return "-----BEGIN " + type + "-----\n" + base64 + "\n-----END " + type + "-----";
    }

    private boolean parseBoolean(String value) {
        return "true".equalsIgnoreCase(value) || "1".equals(value);
    }

    private String text(String value, String fallback) {
        return StringUtils.hasText(value) ? value.trim() : fallback;
    }

    /**
     * 联邦配置快照。
     */
    public record FederationSettings(
            boolean enabled,
            String username,
            String displayName,
            String summary,
            String publicKeyPem,
            String privateKeyPem) {
    }

    /**
     * RSA 密钥 PEM 对。
     */
    public record KeyMaterial(String publicKeyPem, String privateKeyPem) {
    }
}
