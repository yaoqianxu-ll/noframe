package com.noframe.webhook.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.webhook.entity.UserWebhook;
import com.noframe.webhook.enums.WebhookType;
import com.noframe.webhook.util.WebhookUrlValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 飞书 / 钉钉群机器人 Webhook 发送器。
 *
 * <p>不跟随重定向，不记录完整 Webhook 地址，避免密钥泄露。</p>
 */
@Service
@RequiredArgsConstructor
public class WebhookSender {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(8);
    private static final int MAX_MESSAGE_LENGTH = 4000;

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    private final ObjectMapper objectMapper;

    /**
     * 发送一条消息。失败时抛出 BusinessException，消息内容可用于展示给用户。
     */
    public void send(UserWebhook webhook, String title, String content, String link) {
        WebhookType type = parseType(webhook.getType());
        String url = WebhookUrlValidator.validate(type, webhook.getWebhookUrl());
        Map<String, Object> payload = buildPayload(type, title, content, link);
        if (StringUtils.hasText(webhook.getSecret())) {
            if (type == WebhookType.FEISHU) {
                signFeishu(payload, webhook.getSecret().trim());
            } else {
                url = signDingTalk(url, webhook.getSecret().trim());
            }
        }
        try {
            String body = objectMapper.writeValueAsString(payload);
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(REQUEST_TIMEOUT)
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = HTTP_CLIENT.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            checkResponse(type, response);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException("Webhook 推送被中断");
        } catch (IOException e) {
            // 不拼接异常详情，避免 Webhook 地址中的 access_token 进入日志
            throw new BusinessException("Webhook 推送失败，请检查地址或网络");
        }
    }

    private WebhookType parseType(String value) {
        try {
            return WebhookType.valueOf(value);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new BusinessException("不支持的机器人类型");
        }
    }

    private Map<String, Object> buildPayload(WebhookType type, String title, String content, String link) {
        String safeTitle = truncate(title, 64);
        String safeContent = truncate(content, MAX_MESSAGE_LENGTH);
        String safeLink = link == null ? "" : link;
        Map<String, Object> payload = new LinkedHashMap<>();
        if (type == WebhookType.FEISHU) {
            Map<String, Object> text = new LinkedHashMap<>();
            text.put("text", safeTitle + "\n" + safeContent + (safeLink.isEmpty() ? "" : "\n" + safeLink));
            payload.put("msg_type", "text");
            payload.put("content", text);
        } else {
            Map<String, Object> markdown = new LinkedHashMap<>();
            markdown.put("title", safeTitle);
            markdown.put("text", "### " + safeTitle + "\n\n" + safeContent
                    + (safeLink.isEmpty() ? "" : "\n\n[阅读全文](" + safeLink + ")"));
            payload.put("msgtype", "markdown");
            payload.put("markdown", markdown);
        }
        return payload;
    }

    /**
     * 飞书加签：以 timestamp + "\n" + secret 为 key，对空字符串做 HmacSHA256。
     */
    private void signFeishu(Map<String, Object> payload, String secret) {
        long timestamp = System.currentTimeMillis() / 1000;
        String stringToSign = timestamp + "\n" + secret;
        payload.put("timestamp", String.valueOf(timestamp));
        payload.put("sign", hmacBase64(stringToSign, ""));
    }

    /**
     * 钉钉加签：以 secret 为 key，对 timestamp + "\n" + secret 做 HmacSHA256，并追加到 URL。
     */
    private String signDingTalk(String url, String secret) {
        long timestamp = System.currentTimeMillis();
        String sign = hmacBase64(secret, timestamp + "\n" + secret);
        String separator = url.contains("?") ? "&" : "?";
        return url + separator + "timestamp=" + timestamp
                + "&sign=" + URLEncoder.encode(sign, StandardCharsets.UTF_8);
    }

    private String hmacBase64(String key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getEncoder().encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new BusinessException("Webhook 签名失败");
        }
    }

    private void checkResponse(WebhookType type, HttpResponse<String> response) {
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new BusinessException("Webhook 返回 HTTP " + response.statusCode());
        }
        JsonNode body;
        try {
            body = objectMapper.readTree(response.body());
        } catch (IOException e) {
            throw new BusinessException("Webhook 返回无法解析的响应");
        }
        if (body == null || body.isNull() || body.isMissingNode()) {
            throw new BusinessException("Webhook 返回空响应");
        }
        JsonNode codeNode;
        JsonNode messageNode;
        if (type == WebhookType.FEISHU) {
            codeNode = body.has("code") ? body.get("code") : body.path("StatusCode");
            messageNode = body.has("msg") ? body.get("msg") : body.path("StatusMessage");
        } else {
            codeNode = body.path("errcode");
            messageNode = body.path("errmsg");
        }
        if (codeNode == null || codeNode.asInt(-1) != 0) {
            String message = messageNode == null ? "" : messageNode.asText("");
            throw new BusinessException("Webhook 推送失败：" + truncate(message, 200));
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
