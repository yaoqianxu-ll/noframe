package com.noframe.common.util;

import java.util.regex.Pattern;

/**
 * Markdown 摘要工具。
 *
 * 去掉常见 Markdown 标记后截取纯文本摘要，可用于列表卡片、SEO 描述与检索兜底。
 */
public final class MarkdownExcerptUtils {

    /** 默认摘要长度（按 Unicode 码点计） */
    private static final int DEFAULT_LENGTH = 120;

    private static final String ELLIPSIS = "…";

    private static final Pattern CODE_BLOCK = Pattern.compile("(?s)```.*?```");
    private static final Pattern HTML_TAG = Pattern.compile("<[^>]+>");
    private static final Pattern IMAGE = Pattern.compile("!\\[[^\\]]*]\\([^)]*\\)");
    private static final Pattern LINK = Pattern.compile("\\[([^\\]]+)]\\([^)]*\\)");
    private static final Pattern REFERENCE_LINK = Pattern.compile("\\[([^\\]]+)]\\[[^\\]]*]");
    private static final Pattern HORIZONTAL_RULE = Pattern.compile("(?m)^\\s{0,3}(?:-{3,}|\\*{3,}|_{3,})\\s*$");
    private static final Pattern TABLE_DIVIDER = Pattern.compile("(?m)^[\\s|:-]*-[\\s|:-]*$");
    private static final Pattern BLOCK_MARKER = Pattern.compile("(?m)^\\s{0,3}(?:#{1,6}\\s+|>+\\s*|[-+*]\\s+|\\d+\\.\\s+)");
    private static final Pattern EMPHASIS = Pattern.compile("[*_~`]+|==");
    private static final Pattern TABLE_PIPE = Pattern.compile("\\|");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private MarkdownExcerptUtils() {
    }

    /**
     * 提取摘要，默认最多 {@value #DEFAULT_LENGTH} 个字符。
     */
    public static String excerpt(String markdown) {
        return excerpt(markdown, DEFAULT_LENGTH);
    }

    /**
     * 提取摘要。
     *
     * @param markdown  Markdown 原文，可为空
     * @param maxLength 最大长度（按 Unicode 码点计），小于等于 0 时返回空串
     * @return 纯文本摘要；发生截断时末尾追加省略号
     */
    public static String excerpt(String markdown, int maxLength) {
        if (markdown == null || markdown.isBlank() || maxLength <= 0) {
            return "";
        }
        String plain = toPlainText(markdown);
        if (plain.codePointCount(0, plain.length()) <= maxLength) {
            return plain;
        }
        int end = plain.offsetByCodePoints(0, maxLength);
        return plain.substring(0, end) + ELLIPSIS;
    }

    /**
     * 去掉 Markdown 标记，保留可读正文并合并空白。
     */
    public static String toPlainText(String markdown) {
        if (markdown == null || markdown.isBlank()) {
            return "";
        }
        String text = markdown.replace("\r\n", "\n").replace('\r', '\n');
        text = CODE_BLOCK.matcher(text).replaceAll(" ");
        text = IMAGE.matcher(text).replaceAll(" ");
        text = LINK.matcher(text).replaceAll("$1");
        text = REFERENCE_LINK.matcher(text).replaceAll("$1");
        text = HTML_TAG.matcher(text).replaceAll(" ");
        text = HORIZONTAL_RULE.matcher(text).replaceAll(" ");
        text = TABLE_DIVIDER.matcher(text).replaceAll(" ");
        text = BLOCK_MARKER.matcher(text).replaceAll("");
        text = EMPHASIS.matcher(text).replaceAll("");
        text = TABLE_PIPE.matcher(text).replaceAll(" ");
        return WHITESPACE.matcher(text).replaceAll(" ").trim();
    }
}
