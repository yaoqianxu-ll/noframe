package com.noframe.backup.service;

import com.noframe.config.NoframeProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 定期还原演练：默认每周日 4:00 把最新备份恢复到临时库并校验。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BackupDrillScheduler {

    private final BackupService backupService;
    private final NoframeProperties properties;

    @Scheduled(cron = "${noframe.backup.verify-cron:0 0 4 * * SUN}")
    public void weeklyDrill() {
        if (!properties.getBackup().isVerifyEnabled()) {
            return;
        }
        try {
            backupService.drillLatest();
        } catch (RuntimeException e) {
            // 失败详情已写入演练记录与指标，这里只保留一行告警日志
            log.warn("自动还原演练未通过: {}", e.getMessage());
        }
    }
}
