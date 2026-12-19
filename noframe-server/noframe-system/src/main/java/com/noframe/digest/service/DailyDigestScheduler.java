package com.noframe.digest.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 站长日报调度器：每分钟检查一次是否到达配置的生成时间。
 *
 * <p>生成开关与时间来自 sys_site_config.digest（后台可随时修改，无需重启）。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DailyDigestScheduler {

    private final DailyDigestService dailyDigestService;

    @Scheduled(cron = "0 * * * * *")
    public void tick() {
        try {
            dailyDigestService.scheduledTick();
        } catch (RuntimeException e) {
            log.warn("站长日报定时生成失败: {}", e.getMessage());
        }
    }
}
