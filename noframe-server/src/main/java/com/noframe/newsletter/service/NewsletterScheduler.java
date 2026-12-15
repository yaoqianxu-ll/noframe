package com.noframe.newsletter.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Newsletter 周报定时调度器：按管理端配置的星期与时刻触发。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NewsletterScheduler {

    private final NewsletterService newsletterService;

    @Scheduled(fixedDelayString = "${noframe.newsletter.schedule-check-ms:60000}")
    public void tick() {
        try {
            newsletterService.scheduledTick();
        } catch (RuntimeException e) {
            log.warn("Newsletter 定时检查失败: {}", e.getMessage());
        }
    }
}
