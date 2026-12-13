package com.noframe.webhook.listener;

import com.noframe.article.event.ArticlePublishedEvent;
import com.noframe.webhook.mq.ArticlePushEvent;
import com.noframe.webhook.mq.ArticlePushEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.util.StringUtils;

import java.time.format.DateTimeFormatter;

/**
 * 将文章发布事件转换为 MQ 推送消息。
 */
@Component
@RequiredArgsConstructor
public class ArticlePublishedListener {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ArticlePushEventPublisher publisher;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onArticlePublished(ArticlePublishedEvent event) {
        if (event == null || event.articleId() == null || !StringUtils.hasText(event.slug())) {
            return;
        }
        publisher.publish(new ArticlePushEvent(
                event.articleId(),
                event.title(),
                event.slug(),
                event.summary(),
                event.publishTime() == null ? "" : event.publishTime().format(TIME_FORMAT)));
    }
}
