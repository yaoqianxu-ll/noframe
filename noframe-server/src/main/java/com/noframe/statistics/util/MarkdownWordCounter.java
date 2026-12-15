package com.noframe.statistics.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Markdown 字词统计：中文按字符、英文/数字按单词，代码块与行内代码不计入。
 */
public final class MarkdownWordCounter {

    private static final Pattern FENCED_CODE = Pattern.compile("(?s)```.*?```|~~~.*?~~~");
    private static final Pattern INLINE_CODE = Pattern.compile("`[^`\\n]*`");
    private static final Pattern IMAGE = Pattern.compile("!\\[[^\\]]*]\\([^)]*\\)");
    private static final Pattern LINK = Pattern.compile("\\[([^\\]]*)]\\([^)]*\\)");
    private static final Pattern HTML = Pattern.compile("<[^>]+>");
    private static final Pattern CJK = Pattern.compile("[\\u3400-\\u4DBF\\u4E00-\\u9FFF\\uF900-\\uFAFF]");
    private static final Pattern LATIN_WORD = Pattern.compile("[A-Za-z0-9]+(?:['’-][A-Za-z0-9]+)*");

    private MarkdownWordCounter() {
    }

    public static int count(String markdown) {
        if (markdown == null || markdown.isBlank()) {
            return 0;
        }
        String text = FENCED_CODE.matcher(markdown).replaceAll(" ");
        text = INLINE_CODE.matcher(text).replaceAll(" ");
        text = IMAGE.matcher(text).replaceAll(" ");
        text = LINK.matcher(text).replaceAll("$1");
        text = HTML.matcher(text).replaceAll(" ");

        int cjk = 0;
        Matcher cjkMatcher = CJK.matcher(text);
        while (cjkMatcher.find()) {
            cjk++;
        }

        int latin = 0;
        Matcher latinMatcher = LATIN_WORD.matcher(text);
        while (latinMatcher.find()) {
            latin++;
        }
        return cjk + latin;
    }
}
