package com.noframe.subscription.listener;

import com.noframe.article.entity.BlogArticle;
import com.noframe.article.event.ArticlePublishedEvent;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.article.mapper.BlogArticleTagMapper;
import com.noframe.notification.service.NotificationService;
import com.noframe.series.entity.BlogSeries;
import com.noframe.series.mapper.BlogSeriesMapper;
import com.noframe.subscription.entity.BlogSubscription;
import com.noframe.subscription.service.SubscriptionService;
import com.noframe.tag.entity.BlogTag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 文章首次发布后，向订阅了该文章所属专栏 / 标签的用户发送站内通知。
 *
 * <p>通知异常只记录日志，绝不影响文章发布主流程。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SubscriptionNotificationListener {

    private static final String NOTIFY_TYPE = "SUBSCRIPTION";
    private static final String BIZ_TYPE = "ARTICLE";

    private final BlogArticleMapper articleMapper;
    private final BlogArticleTagMapper articleTagMapper;
    private final BlogSeriesMapper seriesMapper;
    private final SubscriptionService subscriptionService;
    private final NotificationService notificationService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onArticlePublished(ArticlePublishedEvent event) {
        if (event == null || event.articleId() == null) {
            return;
        }
        try {
            notifySubscribers(event);
        } catch (Exception e) {
            log.warn("订阅更新通知发送失败: articleId={}, error={}", event.articleId(), e.getMessage());
        }
    }

    private void notifySubscribers(ArticlePublishedEvent event) {
        BlogArticle article = articleMapper.selectById(event.articleId());
        if (article == null) {
            return;
        }
        String slug = firstText(event.slug(), article.getSlug());
        if (!StringUtils.hasText(slug)) {
            return;
        }
        String articleTitle = firstText(event.title(), article.getTitle(), "未命名文章");
        String link = "/journal/" + slug;
        Long authorId = article.getAuthorId();

        // 1) 专栏订阅者
        String seriesTitle = null;
        Set<Long> seriesUserIds = new LinkedHashSet<>();
        Long seriesId = article.getSeriesId();
        if (seriesId != null) {
            BlogSeries series = seriesMapper.selectById(seriesId);
            if (series != null) {
                seriesTitle = series.getTitle();
                for (BlogSubscription subscription : subscriptionService.listByTargets(
                        SubscriptionService.TARGET_SERIES, List.of(seriesId))) {
                    Long userId = subscription.getUserId();
                    if (userId == null || Objects.equals(userId, authorId)) {
                        continue;
                    }
                    seriesUserIds.add(userId);
                }
            }
        }

        // 2) 标签订阅者：已命中专栏的用户跳过，保证同一用户只收到一条（优先专栏文案）
        Map<Long, String> tagNameByUser = new LinkedHashMap<>();
        List<BlogTag> tags = articleTagMapper.selectTagsByArticleId(article.getId());
        if (!tags.isEmpty()) {
            Map<Long, String> tagNames = new HashMap<>();
            for (BlogTag tag : tags) {
                tagNames.put(tag.getId(), tag.getName());
            }
            for (BlogSubscription subscription : subscriptionService.listByTargets(
                    SubscriptionService.TARGET_TAG, tagNames.keySet())) {
                Long userId = subscription.getUserId();
                if (userId == null || Objects.equals(userId, authorId) || seriesUserIds.contains(userId)) {
                    continue;
                }
                tagNameByUser.putIfAbsent(userId, tagNames.get(subscription.getTargetId()));
            }
        }

        if (!seriesUserIds.isEmpty()) {
            String content = "你订阅的专栏《" + firstText(seriesTitle, "专栏")
                    + "》发布了新文章《" + articleTitle + "》";
            notificationService.createBatch(seriesUserIds, NOTIFY_TYPE, "订阅的专栏更新", content,
                    BIZ_TYPE, article.getId(), link);
        }

        if (!tagNameByUser.isEmpty()) {
            // 同一用户订阅多个命中标签时取第一个标签文案，仍然只发一条
            Map<String, List<Long>> usersByTagName = new LinkedHashMap<>();
            tagNameByUser.forEach((userId, tagName) -> usersByTagName
                    .computeIfAbsent(firstText(tagName, "标签"), key -> new ArrayList<>())
                    .add(userId));
            usersByTagName.forEach((tagName, userIds) -> {
                String content = "你订阅的标签 #" + tagName + " 有新文章《" + articleTitle + "》";
                notificationService.createBatch(userIds, NOTIFY_TYPE, "订阅的标签更新", content,
                        BIZ_TYPE, article.getId(), link);
            });
        }
    }

    private String firstText(String... candidates) {
        for (String candidate : candidates) {
            if (StringUtils.hasText(candidate)) {
                return candidate;
            }
        }
        return "";
    }
}
