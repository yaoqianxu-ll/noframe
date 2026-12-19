package com.noframe.comment.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 评论 @昵称 解析测试。
 */
class CommentMentionParserTest {

    @Test
    void shouldParsePlainMentions() {
        assertEquals(List.of("张三", "li_si-01"),
                CommentMentionParser.extractMentions("谢谢 @张三，辛苦啦 @li_si-01"));
        assertEquals(List.of("张三"),
                CommentMentionParser.extractMentions("@张三 你好"));
    }

    @Test
    void shouldParseQuotedMentionWithSpaces() {
        assertEquals(List.of("NOFRAME 管理员"),
                CommentMentionParser.extractMentions("你好 @\"NOFRAME 管理员\"，看下这个"));
    }

    @Test
    void shouldParseMixedQuotedAndPlainInOrder() {
        assertEquals(List.of("NOFRAME 管理员", "张三"),
                CommentMentionParser.extractMentions("你好 @\"NOFRAME 管理员\" 和 @张三"));
        assertEquals(List.of("张三", "NOFRAME 管理员", "李四"),
                CommentMentionParser.extractMentions("@张三 和 @\"NOFRAME 管理员\" @李四"));
    }

    @Test
    void shouldIgnoreEmailAddress() {
        assertTrue(CommentMentionParser.extractMentions("联系 a@b.com 或 team@example.org").isEmpty());
        assertTrue(CommentMentionParser.extractMentions("support@noframe.dev 不是提醒").isEmpty());
    }

    @Test
    void shouldDeduplicateMentions() {
        assertEquals(List.of("张三"),
                CommentMentionParser.extractMentions("@张三 你好 @张三 @\"张三\""));
        assertEquals(List.of("NOFRAME 管理员"),
                CommentMentionParser.extractMentions("@\"NOFRAME 管理员\" 再 @\"NOFRAME 管理员\""));
    }

    @Test
    void shouldIgnoreEmptyOrTooLongQuotedMention() {
        assertTrue(CommentMentionParser.extractMentions("@\"\" 空引号不算").isEmpty());
        assertTrue(CommentMentionParser.extractMentions("@\"   \" 只有空白也不算").isEmpty());
        assertTrue(CommentMentionParser.extractMentions("@\"" + "a".repeat(65) + "\" 超长忽略").isEmpty());
        assertEquals(List.of("a".repeat(64)),
                CommentMentionParser.extractMentions("@\"" + "a".repeat(64) + "\" 边界长度"));
    }

    @Test
    void shouldIgnoreSingleQuotedMention() {
        assertTrue(CommentMentionParser.extractMentions("你好 @'张三'").isEmpty());
    }

    @Test
    void shouldIgnoreOverlongPlainMention() {
        assertTrue(CommentMentionParser.extractMentions("@" + "a".repeat(33)).isEmpty());
    }

    @Test
    void shouldKeepAtSignInsideQuotedMention() {
        assertEquals(List.of("a @b"), CommentMentionParser.extractMentions("你好 @\"a @b\" 结束"));
    }

    @Test
    void shouldHandleNullOrBlankContent() {
        assertTrue(CommentMentionParser.extractMentions(null).isEmpty());
        assertTrue(CommentMentionParser.extractMentions("").isEmpty());
        assertTrue(CommentMentionParser.extractMentions("没有提及的评论").isEmpty());
        assertTrue(CommentMentionParser.extractMentions("   ").isEmpty());
    }
}
