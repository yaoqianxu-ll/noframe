package com.noframe.article.event;

import java.time.LocalDateTime;

/**
 * 文章首次发布事件（事务提交后由推送监听器消费）。
 */
public record ArticlePublishedEvent(
        Long articleId,
        String title,
        String slug,
        String summary,
        LocalDateTime publishTime) {
}
