package com.noframe.common.util;

import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

/**
 * URL Slug 工具。
 */
public final class SlugUtils {

    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private SlugUtils() {
    }

    public static String resolve(String slug, String prefix) {
        if (StringUtils.hasText(slug)) {
            return slug.trim().toLowerCase(Locale.ROOT);
        }
        return prefix + "-" + LocalDateTime.now().format(TIMESTAMP_FORMAT)
                + "-" + UUID.randomUUID().toString().substring(0, 6);
    }
}
