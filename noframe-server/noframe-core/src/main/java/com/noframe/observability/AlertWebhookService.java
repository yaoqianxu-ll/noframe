package com.noframe.observability;

import com.noframe.common.exception.BusinessException;
import com.noframe.config.NoframeProperties;
import com.noframe.site.service.SiteConfigService;
import com.noframe.webhook.entity.UserWebhook;
import com.noframe.webhook.service.WebhookSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;

/**
 * 接收 Alertmanager 告警并转发到飞书 / 钉钉。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlertWebhookService {

    private static final int MAX_ALERTS_PER_MESSAGE = 8;
    private static final int MAX_CONTENT_LENGTH = 3500;

    private final NoframeProperties properties;
    private final WebhookSender webhookSender;
    private final SiteConfigService siteConfigService;

    public void handle(String authorization, AlertmanagerPayload payload) {
        verifyToken(authorization);
        if (payload == null || payload.alerts() == null || payload.alerts().isEmpty()) {
            log.info("收到空告警请求，已忽略");
            return;
        }
        String title = buildTitle(payload);
        String content = truncate(buildContent(payload));
        SiteConfigService.AlertSettings alert = resolveSettings();
        if (!alert.enabled() || !StringUtils.hasText(alert.webhookUrl())) {
            log.info("告警转发未启用：{} | {}", title, content);
            return;
        }
        try {
            send(alert, title, content, payload.externalURL());
        } catch (RuntimeException e) {
            // 转发失败不向 Alertmanager 抛错，避免无效机器人地址导致无限重试
            log.warn("告警转发失败: {}", e.getMessage());
        }
    }

    /**
     * 后台「系统配置 → 告警配置」的测试入口，失败时直接返回原因。
     */
    public void sendTest() {
        SiteConfigService.AlertSettings alert = resolveSettings();
        if (!alert.enabled() || !StringUtils.hasText(alert.webhookUrl())) {
            throw new BusinessException(400, "请先在系统配置中启用告警并填写 Webhook 地址");
        }
        try {
            send(alert, "NOFRAME 告警测试",
                    "这是一条来自 NOFRAME 管理后台的测试告警。收到即表示 Webhook 配置已生效。", null);
        } catch (RuntimeException e) {
            throw new BusinessException(500, "测试告警发送失败：" + e.getMessage());
        }
    }

    private void send(SiteConfigService.AlertSettings alert, String title, String content, String link) {
        UserWebhook webhook = new UserWebhook();
        webhook.setType(alert.type() == null ? "" : alert.type().trim().toUpperCase());
        webhook.setWebhookUrl(alert.webhookUrl().trim());
        webhook.setSecret(alert.secret() == null ? "" : alert.secret().trim());
        webhookSender.send(webhook, title, content, link);
    }

    /**
     * 系统配置优先；Webhook 地址留空时回退到环境变量，兼容已有部署。
     */
    private SiteConfigService.AlertSettings resolveSettings() {
        SiteConfigService.AlertSettings db = siteConfigService.getAlertSettings();
        if (StringUtils.hasText(db.webhookUrl())) {
            return db;
        }
        NoframeProperties.Alert env = properties.getAlert();
        return new SiteConfigService.AlertSettings(env.isEnabled(), env.getType(),
                env.getWebhookUrl(), env.getSecret());
    }

    private void verifyToken(String authorization) {
        String expected = properties.getAlert().getToken();
        if (!StringUtils.hasText(expected)) {
            throw new BusinessException(503, "告警转发令牌未配置");
        }
        String actual = authorization == null ? "" : authorization.trim();
        if (actual.startsWith("Bearer ")) {
            actual = actual.substring("Bearer ".length()).trim();
        }
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8))) {
            throw new BusinessException(401, "告警令牌不正确");
        }
    }

    private String buildTitle(AlertmanagerPayload payload) {
        long firing = payload.alerts().stream()
                .filter(alert -> "firing".equalsIgnoreCase(alert.status()))
                .count();
        if (firing == 0 || "resolved".equalsIgnoreCase(payload.status())) {
            return "NOFRAME 告警恢复";
        }
        return "NOFRAME 告警 · " + firing + " 条触发";
    }

    private String buildContent(AlertmanagerPayload payload) {
        StringBuilder builder = new StringBuilder();
        List<AlertmanagerPayload.Alert> alerts = payload.alerts();
        for (int i = 0; i < Math.min(alerts.size(), MAX_ALERTS_PER_MESSAGE); i++) {
            AlertmanagerPayload.Alert alert = alerts.get(i);
            Map<String, String> labels = alert.labels() == null ? Map.of() : alert.labels();
            Map<String, String> annotations = alert.annotations() == null ? Map.of() : alert.annotations();
            if (i > 0) {
                builder.append("\n\n");
            }
            builder.append("状态: ").append("firing".equalsIgnoreCase(alert.status()) ? "Firing" : "Resolved")
                    .append("\n规则: ").append(value(labels, "alertname"))
                    .append("\n级别: ").append(value(labels, "severity"))
                    .append("\n实例: ").append(value(labels, "instance"));
            if (StringUtils.hasText(annotations.get("summary"))) {
                builder.append("\n摘要: ").append(annotations.get("summary"));
            }
            if (StringUtils.hasText(annotations.get("description"))) {
                builder.append("\n详情: ").append(annotations.get("description"));
            }
        }
        if (alerts.size() > MAX_ALERTS_PER_MESSAGE) {
            builder.append("\n\n其余 ").append(alerts.size() - MAX_ALERTS_PER_MESSAGE).append(" 条告警已省略");
        }
        return builder.toString();
    }

    private String value(Map<String, String> labels, String key) {
        String value = labels.get(key);
        return StringUtils.hasText(value) ? value : "-";
    }

    private String truncate(String content) {
        return content.length() > MAX_CONTENT_LENGTH
                ? content.substring(0, MAX_CONTENT_LENGTH) + "…"
                : content;
    }
}
