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
 *     <li>普通提及 {@code @昵称}：昵称字符集为 Unicode 字母（含中文）、数字、下划线、连字符，长度 1-32；
 *         前置边界为字符串开头、空白或标点（避免把邮箱 / 单词内部的 @ 误判为提醒）；
 *         后置边界为昵称后不能再紧跟昵称字符（超过 32 字符的长串整体忽略）；</li>
 *     <li>带引号提及 {@code @"昵称"}：双引号内 1-64 个字符，不允许换行与双引号本身，
 *         用于昵称里含空格或其它符号的场景（首尾空白会被去掉，去空白后为空则忽略）。</li>
 * </ul>
 * 例如 {@code "谢谢 @张三，辛苦啦 @li_si-01"} 会解析出 {@code 张三}、{@code li_si-01}；
 * {@code 你好 @"NOFRAME 管理员" 和 @张三} 会解析出 {@code NOFRAME 管理员}、{@code 张三}。
 */
public final class CommentMentionParser {

    /**
     * 两种写法的合并正则：同一位置只会命中一种写法，因此天然不会把普通提及已匹配的部分重复当带引号提及。
     * group(1) 为带引号提及的双引号内容，group(2) 为普通提及的昵称。
     */
    private static final Pattern MENTION_PATTERN = Pattern.compile(
            "(?<![\\p{L}\\p{N}_-])@(?:\"([^\"\\r\\n]{1,64})\"|([\\p{L}\\p{N}_-]{1,32})(?![\\p{L}\\p{N}_-]))");

    private CommentMentionParser() {
    }

    /**
     * 提取评论中出现的 @昵称（普通写法与带引号写法混排也按文本出现顺序返回），
     * 按出现顺序去重（保留原始大小写，不做额外处理）；空名字忽略。
     */
    public static List<String> extractMentions(String content) {
        if (content == null || content.isEmpty()) {
            return List.of();
        }
        Set<String> mentions = new LinkedHashSet<>();
        Matcher matcher = MENTION_PATTERN.matcher(content);
        while (matcher.find()) {
            String quoted = matcher.group(1);
            String name = quoted != null ? quoted.trim() : matcher.group(2);
            if (name == null || name.isEmpty()) {
                continue;
            }
            mentions.add(name);
        }
        return new ArrayList<>(mentions);
    }
}
