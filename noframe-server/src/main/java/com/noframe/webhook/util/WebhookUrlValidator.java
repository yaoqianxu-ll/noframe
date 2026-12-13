package com.noframe.webhook.util;

import com.noframe.common.exception.BusinessException;
import com.noframe.webhook.enums.WebhookType;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;

/**
 * Webhook 地址校验。
 *
 * <p>只允许飞书 / 钉钉官方机器人域名，避免用户把服务端请求指向内网地址（SSRF）。</p>
 */
public final class WebhookUrlValidator {

    private static final int MAX_URL_LENGTH = 1000;
    private static final int HTTPS_PORT = 443;
    private static final String FEISHU_PATH = "/open-apis/bot/v2/hook/";
    private static final Set<String> FEISHU_HOSTS = Set.of("open.feishu.cn", "open.larksuite.com");
    private static final String DINGTALK_HOST = "oapi.dingtalk.com";
    private static final String DINGTALK_PATH = "/robot/send";

    private WebhookUrlValidator() {
    }

    /**
     * 校验并返回规范化后的地址。
     */
    public static String validate(WebhookType type, String rawUrl) {
        if (type == null) {
            throw new BusinessException("请选择机器人类型");
        }
        String url = rawUrl == null ? "" : rawUrl.trim();
        if (!StringUtils.hasText(url)) {
            throw new BusinessException("请填写 Webhook 地址");
        }
        if (url.length() > MAX_URL_LENGTH) {
            throw new BusinessException("Webhook 地址过长");
        }
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException e) {
            throw new BusinessException("Webhook 地址格式不正确");
        }
        if (!"https".equalsIgnoreCase(uri.getScheme())) {
            throw new BusinessException("Webhook 地址必须使用 HTTPS");
        }
        if (uri.getUserInfo() != null || uri.getFragment() != null) {
            throw new BusinessException("Webhook 地址不合法");
        }
        if (uri.getPort() != -1 && uri.getPort() != HTTPS_PORT) {
            throw new BusinessException("Webhook 地址端口不合法");
        }
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
        String path = uri.getPath() == null ? "" : uri.getPath();
        if (type == WebhookType.FEISHU) {
            if (!FEISHU_HOSTS.contains(host) || !path.startsWith(FEISHU_PATH)
                    || path.length() <= FEISHU_PATH.length()) {
                throw new BusinessException("请填写飞书自定义机器人 Webhook 地址");
            }
        } else {
            if (!DINGTALK_HOST.equals(host) || !DINGTALK_PATH.equals(path)) {
                throw new BusinessException("请填写钉钉自定义机器人 Webhook 地址");
            }
            if (!StringUtils.hasText(queryParam(uri.getQuery(), "access_token"))) {
                throw new BusinessException("钉钉 Webhook 缺少 access_token");
            }
        }
        return uri.toString();
    }

    private static String queryParam(String query, String name) {
        if (!StringUtils.hasText(query)) {
            return null;
        }
        for (String pair : query.split("&")) {
            int index = pair.indexOf('=');
            String key = index < 0 ? pair : pair.substring(0, index);
            if (name.equals(key)) {
                return index < 0 ? "" : pair.substring(index + 1);
            }
        }
        return null;
    }
}
