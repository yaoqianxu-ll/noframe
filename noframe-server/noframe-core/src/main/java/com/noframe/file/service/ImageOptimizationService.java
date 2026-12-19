package com.noframe.file.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.file.service.StorageConfigService.OssSettings;
import com.noframe.site.entity.SysSiteConfig;
import com.noframe.site.mapper.SysSiteConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 图片优化配置服务。
 *
 * <p>为前台生成响应式 {@code srcset} 提供配置：命中 OSS 公开域名的图片可通过
 * {@code x-oss-process} 实时裁剪并转 webp，其余图片原样返回。</p>
 */
@Service
@RequiredArgsConstructor
public class ImageOptimizationService {

    private static final String IMAGE_GROUP = "image";
    private static final String PROCESS_PARAM = "x-oss-process";
    /** 默认生成的响应式宽度档位 */
    private static final List<Integer> DEFAULT_WIDTHS = List.of(480, 800, 1200);
    private static final String OUTPUT_FORMAT = "webp";

    private final SysSiteConfigMapper configMapper;
    private final StorageConfigService storageConfigService;

    /**
     * 读取图片优化公开配置（enabled / hosts / widths / format）。
     */
    public ImageConfigVO publicConfig() {
        Map<String, String> values = new LinkedHashMap<>();
        configMapper.selectList(new LambdaQueryWrapper<SysSiteConfig>()
                        .eq(SysSiteConfig::getConfigGroup, IMAGE_GROUP))
                .forEach(config -> values.put(config.getConfigKey(),
                        config.getConfigValue() == null ? "" : config.getConfigValue()));

        // 默认关闭：图片优化会生成带 x-oss-process 的 webp 缩略图，可能牺牲原图画质，
        // 需要时由管理员在「站点配置 → 图片优化」中显式开启。
        boolean enabled = parseBoolean(values.get("image_optimization_enabled"), false);
        List<Integer> widths = parseWidths(values.get("image_optimization_widths"));
        return new ImageConfigVO(enabled, resolveHosts(storageConfigService.settings()), widths, OUTPUT_FORMAT);
    }

    /**
     * 生成缩略图地址：当图片命中 OSS 公开域名时追加 {@code x-oss-process} 裁剪 + webp 参数，
     * 否则原样返回。已存在 {@code x-oss-process} 时不重复追加。
     *
     * @param url   原始图片地址
     * @param width 目标宽度（像素）
     */
    public String thumbnailUrl(String url, int width) {
        if (!StringUtils.hasText(url) || width <= 0) {
            return url;
        }
        // 已携带 OSS 图片处理参数，避免重复追加导致格式错误
        if (url.contains(PROCESS_PARAM)) {
            return url;
        }
        String host = extractHost(url);
        if (host == null || !resolveHosts(storageConfigService.settings()).contains(host)) {
            return url;
        }
        // 已有 query 用 &，否则用 ? 拼接处理参数
        String separator = url.contains("?") ? "&" : "?";
        return url + separator + PROCESS_PARAM + "=image/resize,w_" + width + "/format," + OUTPUT_FORMAT;
    }

    /**
     * 计算 OSS 公开域名 hosts：优先 publicBaseUrl 的 host，否则回退到
     * {@code https://<bucket>.<endpoint>} 派生的 host；统一小写并去重。非 OSS active 时返回空列表。
     */
    private List<String> resolveHosts(OssSettings oss) {
        if (oss == null || !oss.active()) {
            return List.of();
        }
        Set<String> hosts = new LinkedHashSet<>();
        // 优先使用自定义公开域名
        String publicHost = extractHost(oss.publicBaseUrl());
        if (publicHost != null) {
            hosts.add(publicHost);
        } else if (StringUtils.hasText(oss.endpoint()) && StringUtils.hasText(oss.bucket())) {
            // 未配置 publicBaseUrl 时，用 bucket + endpoint 派生默认访问域名
            String cleanEndpoint = oss.endpoint().trim()
                    .replaceFirst("^https?://", "")
                    .replaceAll("/+$", "");
            String derivedHost = extractHost("https://" + oss.bucket() + "." + cleanEndpoint);
            if (derivedHost != null) {
                hosts.add(derivedHost);
            }
        }
        return new ArrayList<>(hosts);
    }

    /**
     * 从地址中提取 host 并小写；解析失败或无 host 时返回 null。
     */
    private String extractHost(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String trimmed = value.trim();
        try {
            String candidate = trimmed.contains("://") ? trimmed : "https://" + trimmed;
            String host = URI.create(candidate).getHost();
            return StringUtils.hasText(host) ? host.toLowerCase(Locale.ROOT) : null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 解析宽度配置，格式如 {@code 480,800,1200}；为空或解析失败时回退默认档位。
     */
    private List<Integer> parseWidths(String value) {
        if (!StringUtils.hasText(value)) {
            return DEFAULT_WIDTHS;
        }
        List<Integer> widths = new ArrayList<>();
        for (String token : value.split(",")) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            try {
                int width = Integer.parseInt(trimmed);
                if (width > 0 && !widths.contains(width)) {
                    widths.add(width);
                }
            } catch (NumberFormatException e) {
                // 任一档位解析失败即整体回退默认值
                return DEFAULT_WIDTHS;
            }
        }
        return widths.isEmpty() ? DEFAULT_WIDTHS : widths;
    }

    private boolean parseBoolean(String value, boolean defaultValue) {
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        return "true".equalsIgnoreCase(value) || "1".equals(value);
    }

    /**
     * 图片优化公开配置。
     *
     * @param enabled 是否启用图片优化
     * @param hosts   OSS 公开域名（小写）
     * @param widths  响应式宽度档位
     * @param format  输出格式，固定 webp
     */
    public record ImageConfigVO(boolean enabled, List<String> hosts, List<Integer> widths, String format) {
    }
}
