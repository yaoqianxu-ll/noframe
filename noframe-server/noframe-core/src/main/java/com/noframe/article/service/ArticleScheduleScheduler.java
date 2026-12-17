package com.noframe.article.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 预约发布调度器：定期扫描到达预约时间的文章并发布。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ArticleScheduleScheduler {

    private final ArticleService articleService;

    @Scheduled(fixedDelayString = "${noframe.article.schedule-check-ms:30000}")
    public void publishDueArticles() {
        try {
            int count = articleService.publishDueArticles();
            if (count > 0) {
                log.info("已自动发布 {} 篇预约文章", count);
            }
        } catch (RuntimeException e) {
            log.warn("扫描预约文章失败: {}", e.getMessage());
        }
    }
}
