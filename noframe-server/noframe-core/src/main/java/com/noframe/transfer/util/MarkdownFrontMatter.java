package com.noframe.transfer.util;

import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Markdown YAML frontmatter 读写。
 *
 * <p>只支持内容导出 / 导入需要的三种形式：`key: value`、行内列表 `key: [a, b]`
 * 与块列表 `key:` 后跟 `- item`。不引入 YAML 库，避免反序列化任意标签带来的风险。</p>
 */
public final class MarkdownFrontMatter {

    /** frontmatter 分隔线 */
    private static final String DELIMITER = "---";

    /** 最多向下扫描多少行寻找结束分隔线，超过则视为普通正文 */
    private static final int MAX_SCAN_LINES = 200;

    /** 单个字段取值的最大长度 */
    private static final int MAX_VALUE_CHARS = 2000;

    /** 同一个字段最多保留的取值数量 */
    private static final int MAX_VALUES = 50;

    private MarkdownFrontMatter() {
    }

    /**
     * 解析结果：{@code fields} 的键统一为小写，{@code content} 为去掉 frontmatter 后的正文。
     */
    public record Parsed(Map<String, List<String>> fields, String content) {

        /**
         * 取字段的第一个非空取值，不存在时返回空字符串。
         */
        public String first(String key) {
            List<String> values = values(key);
            return values.isEmpty() ? "" : values.get(0);
        }

        /**
         * 取字段的全部取值。
         */
        public List<String> values(String key) {
            if (key == null) {
                return List.of();
            }
            List<String> values = fields.get(key.toLowerCase(Locale.ROOT));
            return values == null ? List.of() : List.copyOf(values);
        }
    }

    /**
     * 解析 Markdown：没有完整的 frontmatter 时整篇作为正文返回。
     */
    public static Parsed parse(String markdown) {
        if (!StringUtils.hasText(markdown)) {
            return new Parsed(Map.of(), "");
        }
        String text = markdown;
        if (text.charAt(0) == '\uFEFF') {
            text = text.substring(1);
        }
        text = text.replace("\r\n", "\n").replace('\r', '\n');
        String[] lines = text.split("\n", -1);
        if (lines.length < 2 || !DELIMITER.equals(lines[0].trim())) {
            return new Parsed(Map.of(), stripLeadingBlankLines(text));
        }
        int closing = -1;
        int limit = Math.min(lines.length, MAX_SCAN_LINES + 1);
        for (int index = 1; index < limit; index++) {
            if (DELIMITER.equals(lines[index].trim())) {
                closing = index;
                break;
            }
        }
        if (closing < 0) {
            // 缺少结束分隔线，按普通正文处理，避免吞掉正文内容
            return new Parsed(Map.of(), stripLeadingBlankLines(text));
        }
        Map<String, List<String>> fields = parseFields(lines, closing);
        String body = String.join("\n", Arrays.copyOfRange(lines, closing + 1, lines.length));
        return new Parsed(fields, stripLeadingBlankLines(body));
    }

    /**
     * 组装带 frontmatter 的 Markdown。
     *
     * @param lines   已经渲染好的 frontmatter 行（例如 {@code title: "..."}）
     * @param content 正文，原样写入
     */
    public static String write(List<String> lines, String content) {
        StringBuilder builder = new StringBuilder();
        builder.append(DELIMITER).append('\n');
        if (lines != null) {
            for (String line : lines) {
                if (line != null) {
                    builder.append(line).append('\n');
                }
            }
        }
        builder.append(DELIMITER).append("\n\n");
        if (StringUtils.hasText(content)) {
            builder.append(content.replace("\r\n", "\n").replace('\r', '\n'));
        }
        return builder.toString();
    }

    /**
     * YAML 标量：一律使用双引号，避免冒号、井号、换行等字符破坏结构。
     */
    public static String scalar(String value) {
        String text = value == null ? "" : value.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ').trim();
        if (text.length() > MAX_VALUE_CHARS) {
            text = text.substring(0, MAX_VALUE_CHARS);
        }
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private static Map<String, List<String>> parseFields(String[] lines, int closing) {
        Map<String, List<String>> fields = new LinkedHashMap<>();
        String currentKey = null;
        for (int index = 1; index < closing; index++) {
            String trimmed = lines[index].trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            if (trimmed.startsWith("- ") || "-".equals(trimmed) || trimmed.startsWith("-\t")) {
                if (currentKey != null) {
                    append(fields, currentKey, unquote(trimmed.substring(1).trim()));
                }
                continue;
            }
            int separator = trimmed.indexOf(':');
            if (separator <= 0) {
                // 不支持嵌套结构，直接忽略
                continue;
            }
            String key = trimmed.substring(0, separator).trim().toLowerCase(Locale.ROOT);
            if (key.isEmpty()) {
                currentKey = null;
                continue;
            }
            currentKey = key;
            fields.computeIfAbsent(key, item -> new ArrayList<>());
            String value = trimmed.substring(separator + 1).trim();
            if (value.isEmpty()) {
                // 取值在后续的块列表中
                continue;
            }
            if (value.startsWith("[") && value.endsWith("]")) {
                String inner = value.substring(1, value.length() - 1).trim();
                if (!inner.isEmpty()) {
                    for (String part : inner.split(",")) {
                        append(fields, key, unquote(part.trim()));
                    }
                }
                continue;
            }
            append(fields, key, unquote(value));
        }
        return fields;
    }

    private static void append(Map<String, List<String>> fields, String key, String value) {
        if (!StringUtils.hasText(value)) {
            return;
        }
        String normalized = value.length() > MAX_VALUE_CHARS ? value.substring(0, MAX_VALUE_CHARS) : value;
        List<String> values = fields.computeIfAbsent(key, item -> new ArrayList<>());
        if (values.size() < MAX_VALUES) {
            values.add(normalized);
        }
    }

    private static String unquote(String value) {
        String text = value == null ? "" : value.trim();
        if (text.length() >= 2) {
            char first = text.charAt(0);
            char last = text.charAt(text.length() - 1);
            if (first == '"' && last == '"') {
                return unescapeDoubleQuoted(text.substring(1, text.length() - 1)).trim();
            }
            if (first == '\'' && last == '\'') {
                return text.substring(1, text.length() - 1).replace("''", "'").trim();
            }
        }
        return text;
    }

    private static String unescapeDoubleQuoted(String inner) {
        StringBuilder builder = new StringBuilder(inner.length());
        for (int index = 0; index < inner.length(); index++) {
            char current = inner.charAt(index);
            if (current == '\\' && index + 1 < inner.length()) {
                char next = inner.charAt(index + 1);
                if (next == '"' || next == '\\') {
                    builder.append(next);
                    index++;
                    continue;
                }
            }
            builder.append(current);
        }
        return builder.toString();
    }

    private static String stripLeadingBlankLines(String text) {
        String value = text;
        while (value.startsWith("\n")) {
            value = value.substring(1);
        }
        return value;
    }
}
