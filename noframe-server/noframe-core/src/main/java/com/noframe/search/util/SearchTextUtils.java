package com.noframe.search.util;

import com.noframe.search.constant.SearchHighlight;
import org.springframework.util.StringUtils;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 检索文本处理：Markdown 清洗、片段截取与高亮。
 */
public final class SearchTextUtils {

    private static final Pattern HTML_TAG = Pattern.compile("<[^>]+>");
    private static final Pattern IMAGE = Pattern.compile("!\\[[^]]*]\\([^)]*\\)");
    private static final Pattern LINK = Pattern.compile("\\[([^]]*)]\\([^)]*\\)");
    private static final Pattern CODE_FENCE = Pattern.compile("```[a-zA-Z0-9*+-]*");
    private static final Pattern MARKDOWN_MARK = Pattern.compile("[#>*`_~|]");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private SearchTextUtils() {
    }

    /**
     * 去掉 Markdown / HTML 标记，保留可检索的纯文本。
     */
    public static String plainText(String raw) {
        if (!StringUtils.hasText(raw)) {
            return "";
        }
        String text = CODE_FENCE.matcher(raw).replaceAll(" ");
        text = IMAGE.matcher(text).replaceAll(" ");
        text = LINK.matcher(text).replaceAll("$1");
        text = HTML_TAG.matcher(text).replaceAll(" ");
        text = MARKDOWN_MARK.matcher(text).replaceAll(" ");
        return WHITESPACE.matcher(text).replaceAll(" ").trim();
    }

    /**
     * 以关键词为中心截取一段纯文本，用于无 ES 时的兜底摘要。
     */
    public static String snippet(String raw, String keyword, int maxLength) {
        String text = plainText(raw);
        if (!StringUtils.hasText(text) || maxLength <= 0) {
            return text;
        }
        if (text.length() <= maxLength) {
            return text;
        }
        int index = StringUtils.hasText(keyword)
                ? text.toLowerCase(Locale.ROOT).indexOf(keyword.toLowerCase(Locale.ROOT))
                : -1;
        int start = index < 0 ? 0 : Math.max(0, index - maxLength / 3);
        int end = Math.min(text.length(), start + maxLength);
        if (end - start < maxLength) {
            start = Math.max(0, end - maxLength);
        }
        String result = text.substring(start, end).trim();
        if (start > 0) {
            result = "…" + result;
        }
        if (end < text.length()) {
            result = result + "…";
        }
        return result;
    }

    /**
     * 为关键词添加高亮标记；不区分大小写，保留原文大小写。
     */
    public static String highlight(String text, String keyword) {
        if (!StringUtils.hasText(text) || !StringUtils.hasText(keyword)) {
            return text;
        }
        String lowerText = text.toLowerCase(Locale.ROOT);
        String lowerKeyword = keyword.toLowerCase(Locale.ROOT);
        StringBuilder result = new StringBuilder(text.length() + 16);
        int from = 0;
        int index;
        while ((index = lowerText.indexOf(lowerKeyword, from)) >= 0) {
            result.append(text, from, index)
                    .append(SearchHighlight.PRE_TAG)
                    .append(text, index, index + keyword.length())
                    .append(SearchHighlight.POST_TAG);
            from = index + keyword.length();
        }
        result.append(text.substring(from));
        return result.toString();
    }
}
