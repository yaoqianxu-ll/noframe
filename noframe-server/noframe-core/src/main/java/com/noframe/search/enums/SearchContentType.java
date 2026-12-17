package com.noframe.search.enums;

import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import org.springframework.util.StringUtils;

import java.util.Locale;

/**
 * 全站检索内容类型。
 */
public enum SearchContentType {

    ARTICLE,
    NOTE,
    PROJECT;

    /**
     * 解析前端传入的类型；空值与 ALL 表示不限类型。
     */
    public static SearchContentType parse(String raw) {
        if (!StringUtils.hasText(raw) || "ALL".equalsIgnoreCase(raw.trim())) {
            return null;
        }
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "搜索类型不正确");
        }
    }

    public String documentId(Long bizId) {
        return name().toLowerCase(Locale.ROOT) + "_" + bizId;
    }
}
