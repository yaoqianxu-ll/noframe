-- ============================================================
-- 定时任务表：每日数据库自动备份
-- 在现有库上执行一次；新建库直接使用 schema.sql / init-data.sql
-- ============================================================
SET NAMES utf8mb4;
USE `noframe`;

CREATE TABLE IF NOT EXISTS `sys_scheduled_task` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`            VARCHAR(64)  NOT NULL COMMENT '任务名称',
    `task_type`       VARCHAR(32)  NOT NULL DEFAULT 'BACKUP' COMMENT '任务类型：BACKUP 数据库备份',
    `cron_expression` VARCHAR(64)  NOT NULL COMMENT '执行计划（Spring 6 位 Cron）',
    `retention_days`  INT          NOT NULL DEFAULT 7 COMMENT '备份保留天数',
    `status`          TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
    `last_run_time`   DATETIME     DEFAULT NULL COMMENT '上次执行时间',
    `last_status`     VARCHAR(16)  DEFAULT NULL COMMENT '上次执行结果：SUCCESS / FAILED',
    `last_message`    VARCHAR(500) DEFAULT NULL COMMENT '上次执行信息',
    `next_run_time`   DATETIME     DEFAULT NULL COMMENT '下次执行时间',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_sys_scheduled_task_status_next` (`status`, `next_run_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '定时任务表';

INSERT INTO `sys_scheduled_task` (`name`, `task_type`, `cron_expression`, `retention_days`, `status`)
SELECT '每日数据库备份', 'BACKUP', '0 0 3 * * ?', 7, 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM (SELECT `name` FROM `sys_scheduled_task`) AS existing
    WHERE existing.`name` = '每日数据库备份'
);
