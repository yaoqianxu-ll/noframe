package com.noframe.webhook.mq;

import com.noframe.site.service.SiteUrlProvider;
import com.noframe.webhook.entity.UserWebhook;
import com.noframe.webhook.service.UserWebhookService;
import com.noframe.webhook.service.WebhookSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 将新文章推送到所有启用的用户 Webhook（Rabbit 消费者与本地降级共用）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ArticlePushDispatcher {

    private final UserWebhookService userWebhookService;
    private final WebhookSender webhookSender;
    private final SiteUrlProvider siteUrlProvider;

    public void dispatch(ArticlePushEvent event) {
        if (event == null || !StringUtils.hasText(event.getSlug())) {
            return;
        }
        List<UserWebhook> webhooks = userWebhookService.listEnabled();
        if (webhooks.isEmpty()) {
            return;
        }
        String link = siteUrlProvider.domain() + "/journal/" + event.getSlug();
        StringBuilder content = new StringBuilder();
        if (StringUtils.hasText(event.getTitle())) {
            content.append("《").append(event.getTitle()).append("》");
        }
        if (StringUtils.hasText(event.getSummary())) {
            if (!content.isEmpty()) {
                content.append('\n');
            }
            content.append(event.getSummary());
        }
        if (StringUtils.hasText(event.getPublishTime())) {
            if (!content.isEmpty()) {
                content.append('\n');
            }
            content.append(event.getPublishTime());
        }
        for (UserWebhook webhook : webhooks) {
            try {
                webhookSender.send(webhook, "NOFRAME 新文章", content.toString(), link);
                userWebhookService.markPushResult(webhook.getId(), true);
            } catch (RuntimeException e) {
                log.warn("文章推送失败: webhookId={}, articleId={}, error={}",
                        webhook.getId(), event.getArticleId(), e.getMessage());
                userWebhookService.markPushResult(webhook.getId(), false);
            }
        }
    }
}
