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
}
