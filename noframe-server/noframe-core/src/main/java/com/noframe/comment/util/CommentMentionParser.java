package com.noframe.comment.util;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 评论文本 @昵称 解析工具。
 *
 * <p>规则：
 * <ul>
 *     <li>昵称字符集：Unicode 字母（含中文）、数字、下划线、连字符；</li>
 *     <li>长度 1-32；</li>
 *     <li>前置边界：字符串开头、空白或标点（避免把邮箱 / 单词内部的 @ 误判为提醒）；</li>
 *     <li>后置边界：昵称后不能再紧跟昵称字符（超过 32 字符的长串整体忽略）。</li>
 * </ul>
 * 例如 {@code "谢谢 @张三，辛苦啦 @li_si-01"} 会解析出 {@code 张三}、{@code li_si-01}。
 */
public final class CommentMentionParser {

    private static final Pattern MENTION_PATTERN = Pattern.compile(
            "(?<![\\p{L}\\p{N}_-])@([\\p{L}\\p{N}_-]{1,32})(?![\\p{L}\\p{N}_-])");

    private CommentMentionParser() {
    }

    /**
     * 提取评论中出现的 @昵称，按出现顺序去重返回（保留原始大小写，不做额外处理）。
     */
    public static List<String> extractMentions(String content) {
        if (content == null || content.isEmpty()) {
            return List.of();
        }
        Set<String> mentions = new LinkedHashSet<>();
        Matcher matcher = MENTION_PATTERN.matcher(content);
        while (matcher.find()) {
            mentions.add(matcher.group(1));
        }
        return new ArrayList<>(mentions);
    }
}
