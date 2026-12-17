package com.noframe.auth.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmailTemplateRendererTest {

    private static final String SITE = "https://noframe.example.com";
    private static final String ADMIN = "https://admin.noframe.example.com";

    @Test
    void shouldRenderVerificationEmail() {
        var content = EmailTemplateRenderer.verificationCode("REGISTER", "123456", 10, SITE);
        assertTrue(content.subject().contains("注册验证码"));
        assertTrue(content.text().contains("123456"));
        assertTrue(content.html().contains("123456"));
        assertTrue(content.html().contains("完成邮箱验证"));
        assertTrue(content.html().contains("#5f7a00"));
        assertFalse(content.html().contains("{{"));
        assertFalse(content.text().contains("{{"));
    }

    @Test
    void shouldEscapeDynamicValues() {
        var content = EmailTemplateRenderer.verificationCode(
                "LOGIN", "654321", 10, "https://example.com/?a=1&b=2");
        assertTrue(content.html().contains("https://example.com/?a=1&amp;b=2"));
    }

    @Test
    void shouldRenderTestEmail() {
        var content = EmailTemplateRenderer.test(SITE);
        assertTrue(content.subject().contains("邮件配置测试"));
        assertTrue(content.html().contains("邮件配置已生效"));
        assertFalse(content.html().contains("{{"));
    }

    @Test
    void shouldFallbackForUnknownScene() {
        var content = EmailTemplateRenderer.verificationCode("UNKNOWN", "000000", 5, "");
        assertTrue(content.html().contains("身份验证"));
        assertTrue(content.text().contains("000000"));
    }

    @Test
    void shouldRenderNewsletterDigest() {
        var content = EmailTemplateRenderer.newsletter(
                "本周精选",
                SITE,
                java.util.List.of(new EmailTemplateRenderer.DigestArticle(
                        "文章 A", "摘要 B", "https://noframe.example.com/journal/post-a", "2026-12-14 09:00")),
                "https://noframe.example.com/newsletter/unsubscribe?token=abc");
        assertTrue(content.subject().contains("本周精选"));
        assertTrue(content.text().contains("文章 A"));
        assertTrue(content.text().contains("/journal/post-a"));
        assertTrue(content.html().contains("文章 A"));
        assertTrue(content.html().contains("摘要 B"));
        assertTrue(content.html().contains("退订"));
        assertFalse(content.html().contains("{{"));
    }

    @Test
    void shouldRenderAdminReviewNotice() {
        var content = EmailTemplateRenderer.adminReviewNotice(
                "文章待审核", "用户「测试」提交了文章《标题》，等待审核", "/content/reviews", SITE, ADMIN);
        assertNotNull(content.html());
        assertTrue(content.html().contains("打开管理后台"));
        assertTrue(content.html().contains(ADMIN + "/content/reviews"));
        assertFalse(content.html().contains("{{"));
    }

    @Test
    void shouldRenderReviewResultNoticeForBothStates() {
        var passed = EmailTemplateRenderer.reviewResultNotice(
                "评论", "小明", "一篇文章", "这是一条评论", true, "", SITE, "/journal/demo#comments");
        assertTrue(passed.html().contains("已通过审核"));

        var rejected = EmailTemplateRenderer.reviewResultNotice(
                "留言", "小明", "留言板", "这是一条留言", false, "内容不符合规范", SITE, "/guestbook");
        assertTrue(rejected.html().contains("未通过审核"));
        assertTrue(rejected.html().contains("内容不符合规范"));
    }

    @Test
    void shouldRenderGuestbookReplyNotice() {
        var content = EmailTemplateRenderer.guestbookReplyNotice(
                "小明", "你的留言", "感谢留言，欢迎常来", SITE, "/guestbook");
        assertTrue(content.html().contains("站长回复"));
        assertTrue(content.text().contains("感谢留言"));
        assertFalse(content.html().contains("{{"));
    }
}
