package com.noframe.push.listener;

import com.noframe.article.event.ArticlePublishedEvent;
import com.noframe.push.service.WebPushService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 文章发布后异步推送 Web Push 通知。
 */
@Component
@RequiredArgsConstructor
public class WebPushArticleListener {

    private final WebPushService webPushService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onArticlePublished(ArticlePublishedEvent event) {
        webPushService.sendNewArticle(event);
    }
}
