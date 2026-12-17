package com.noframe.note.util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 解析笔记 Markdown 中的 wiki 双向链接：[[目标]]、[[目标#小节]]、[[目标|显示文本]]。
 * 代码块与行内代码中的内容会被忽略。
 */
public final class WikiLinkParser {

    private static final Pattern WIKI_LINK = Pattern.compile("\\[\\[([^\\[\\]\\n]+?)]]");
    private static final int MAX_FIELD_LENGTH = 200;
    private static final int MAX_CONTEXT_LENGTH = 300;
    private static final int CONTEXT_RADIUS = 80;

    private WikiLinkParser() {
    }

    public record ParsedLink(String rawTarget, String heading, String alias, String context) {
    }

    public static List<ParsedLink> parse(String markdown) {
        if (markdown == null || markdown.isBlank()) {
            return List.of();
        }
        String masked = maskCodeSpans(markdown);
        List<ParsedLink> links = new ArrayList<>();
        Matcher matcher = WIKI_LINK.matcher(masked);
        while (matcher.find()) {
            String inner = markdown.substring(matcher.start(1), matcher.end(1));
            String body = inner;
            String alias = "";
            int aliasIndex = inner.indexOf('|');
            if (aliasIndex >= 0) {
                body = inner.substring(0, aliasIndex);
                alias = limit(inner.substring(aliasIndex + 1).trim());
            }
            String heading = "";
            int headingIndex = body.indexOf('#');
            if (headingIndex >= 0) {
                heading = limit(body.substring(headingIndex + 1).trim());
                body = body.substring(0, headingIndex);
            }
            String rawTarget = limit(body.trim());
            if (rawTarget.isEmpty()) {
                continue;
            }
            links.add(new ParsedLink(rawTarget, heading, alias,
                    extractContext(markdown, matcher.start(), matcher.end())));
        }
        return links;
    }

    /**
     * 把围栏代码块和行内代码替换为空格（保留换行与字符偏移），避免代码示例被当成链接。
     */
    private static String maskCodeSpans(String markdown) {
        char[] chars = markdown.toCharArray();
        boolean inFence = false;
        String fenceMarker = "";
        int lineStart = 0;
        while (lineStart < chars.length) {
            int lineEnd = markdown.indexOf('\n', lineStart);
            if (lineEnd < 0) {
                lineEnd = chars.length;
            }
            int contentEnd = lineEnd > lineStart && chars[lineEnd - 1] == '\r' ? lineEnd - 1 : lineEnd;
            String line = markdown.substring(lineStart, contentEnd);
            String trimmed = line.stripLeading();
            if (!inFence) {
                if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
                    inFence = true;
                    fenceMarker = trimmed.substring(0, 3);
                    maskRange(chars, lineStart, contentEnd);
                } else {
                    maskInlineCode(chars, lineStart, contentEnd);
                }
            } else {
                maskRange(chars, lineStart, contentEnd);
                if (trimmed.startsWith(fenceMarker)) {
                    inFence = false;
                    fenceMarker = "";
                }
            }
            lineStart = lineEnd + 1;
        }
        return new String(chars);
    }

    private static void maskRange(char[] chars, int start, int end) {
        for (int i = start; i < end; i++) {
            chars[i] = ' ';
        }
    }

    private static void maskInlineCode(char[] chars, int start, int end) {
        String line = new String(chars, start, end - start);
        int i = 0;
        while (i < line.length()) {
            if (line.charAt(i) != '`') {
                i++;
                continue;
            }
            int runStart = i;
            while (i < line.length() && line.charAt(i) == '`') {
                i++;
            }
            int runLength = i - runStart;
            int search = i;
            int closeStart = -1;
            while (search < line.length()) {
                int next = line.indexOf('`', search);
                if (next < 0) {
                    break;
                }
                int closeEnd = next;
                while (closeEnd < line.length() && line.charAt(closeEnd) == '`') {
                    closeEnd++;
                }
                if (closeEnd - next == runLength) {
                    closeStart = next;
                    search = closeEnd;
                    break;
                }
                search = closeEnd;
            }
            if (closeStart < 0) {
                continue;
            }
            for (int k = start + runStart; k < start + search; k++) {
                chars[k] = ' ';
            }
            i = search;
        }
    }

    private static String extractContext(String markdown, int start, int end) {
        int from = Math.max(0, start - CONTEXT_RADIUS);
        int to = Math.min(markdown.length(), end + CONTEXT_RADIUS);
        String snippet = markdown.substring(from, to)
                .replaceAll("\\s+", " ")
                .replaceAll("[`*>#]+", "")
                .trim();
        return limitContext(snippet);
    }

    private static String limit(String value) {
        if (value == null) {
            return "";
        }
        if (value.length() <= MAX_FIELD_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_FIELD_LENGTH);
    }

    private static String limitContext(String value) {
        if (value.length() <= MAX_CONTEXT_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_CONTEXT_LENGTH);
    }
}
