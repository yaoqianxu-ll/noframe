package com.noframe.auth.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmailTemplateRendererTest {

    @Test
    void shouldRenderVerificationEmail() {
        var content = EmailTemplateRenderer.verificationCode(
                "REGISTER", "123456", 10, "https://noframe.example.com");
        assertTrue(content.subject().contains("注册验证码"));
        assertTrue(content.text().contains("123456"));
        assertTrue(content.html().contains("123456"));
        assertTrue(content.html().contains("完成注册"));
        assertTrue(content.html().contains("#c8ff2e"));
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
        var content = EmailTemplateRenderer.test("https://noframe.example.com");
        assertTrue(content.subject().contains("邮件配置测试"));
        assertTrue(content.html().contains("SMTP READY"));
        assertTrue(content.html().contains("邮件配置已生效"));
        assertFalse(content.html().contains("{{"));
    }

    @Test
    void shouldFallbackForUnknownScene() {
        var content = EmailTemplateRenderer.verificationCode(
                "UNKNOWN", "000000", 5, "");
        assertTrue(content.html().contains("身份验证"));
        assertTrue(content.text().contains("000000"));
    }

    @Test
    void shouldRenderNewsletterDigest() {
        var content = EmailTemplateRenderer.newsletter(
                "本周精选",
                "https://noframe.example.com",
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
}
