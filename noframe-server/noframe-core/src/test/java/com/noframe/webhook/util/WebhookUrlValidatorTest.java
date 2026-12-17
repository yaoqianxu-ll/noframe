package com.noframe.webhook.util;

import com.noframe.common.exception.BusinessException;
import com.noframe.webhook.enums.WebhookType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Webhook 地址校验测试。
 */
class WebhookUrlValidatorTest {

    @Test
    void shouldAcceptFeishuWebhook() {
        String url = "https://open.feishu.cn/open-apis/bot/v2/hook/abcdef";
        assertEquals(url, WebhookUrlValidator.validate(WebhookType.FEISHU, url));
    }

    @Test
    void shouldAcceptDingTalkWebhook() {
        String url = "https://oapi.dingtalk.com/robot/send?access_token=abcdef";
        assertEquals(url, WebhookUrlValidator.validate(WebhookType.DINGTALK, url));
    }

    @Test
    void shouldRejectHttp() {
        assertThrows(BusinessException.class,
                () -> WebhookUrlValidator.validate(WebhookType.FEISHU,
                        "http://open.feishu.cn/open-apis/bot/v2/hook/abcdef"));
    }

    @Test
    void shouldRejectNonOfficialHost() {
        assertThrows(BusinessException.class,
                () -> WebhookUrlValidator.validate(WebhookType.FEISHU,
                        "https://127.0.0.1/open-apis/bot/v2/hook/abcdef"));
        assertThrows(BusinessException.class,
                () -> WebhookUrlValidator.validate(WebhookType.DINGTALK,
                        "https://evil.example.com/robot/send?access_token=abcdef"));
    }

    @Test
    void shouldRejectDingTalkWithoutToken() {
        assertThrows(BusinessException.class,
                () -> WebhookUrlValidator.validate(WebhookType.DINGTALK,
                        "https://oapi.dingtalk.com/robot/send"));
    }

    @Test
    void shouldRejectWrongPath() {
        assertThrows(BusinessException.class,
                () -> WebhookUrlValidator.validate(WebhookType.FEISHU,
                        "https://open.feishu.cn/open-apis/bot/hook/abcdef"));
    }

    @Test
    void shouldRejectCustomPort() {
        assertDoesNotThrow(() -> WebhookUrlValidator.validate(WebhookType.FEISHU,
                "https://open.feishu.cn:443/open-apis/bot/v2/hook/abcdef"));
        assertThrows(BusinessException.class,
                () -> WebhookUrlValidator.validate(WebhookType.FEISHU,
                        "https://open.feishu.cn:8443/open-apis/bot/v2/hook/abcdef"));
    }
}
