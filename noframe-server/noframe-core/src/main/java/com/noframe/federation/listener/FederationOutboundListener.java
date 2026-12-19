package com.noframe.federation.listener;

import com.noframe.article.entity.BlogArticle;
import com.noframe.article.event.ArticlePublishedEvent;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.federation.service.ActivityPubService;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.util.StringUtils;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 出站 ActivityPub：文章发布后（事务提交后）异步向所有关注者投递 Create 活动。
 *
 * <p>与 WebmentionOutboundListener 一致，使用独立 daemon 线程池执行，任何异常只记日志，
 * 不影响文章发布主链路。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FederationOutboundListener {

    private final BlogArticleMapper articleMapper;
    private final ActivityPubService activityPubService;

    private final ExecutorService executor = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "activitypub-outbound");
        thread.setDaemon(true);
        return thread;
    });

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }

    /**
     * 文章发布（事务提交后）触发：仅提交异步任务，立即返回。
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onArticlePublished(ArticlePublishedEvent event) {
        try {
            if (event == null || event.articleId() == null || !StringUtils.hasText(event.slug())) {
                return;
            }
            executor.submit(() -> dispatch(event.articleId(), event.slug()));
        } catch (Exception e) {
            log.warn("ActivityPub 出站任务提交失败: {}", e.getMessage());
        }
    }

    /**
     * 异步任务主体：重新读取文章后投递给所有 active 关注者。
     */
    private void dispatch(Long articleId, String eventSlug) {
        try {
            BlogArticle article = articleMapper.selectById(articleId);
            if (article == null) {
                return;
            }
            if (!StringUtils.hasText(article.getSlug())) {
                article.setSlug(eventSlug);
            }
            activityPubService.deliverCreateToFollowers(article);
        } catch (Exception e) {
            log.warn("ActivityPub 出站投递失败: articleId={}, 原因={}", articleId, e.getMessage());
        }
    }
}
