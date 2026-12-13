-- ============================================================
-- NOFRAME 文章推送 Webhook
-- 内容：用户可配置飞书 / 钉钉群机器人 Webhook，新文章发布后经 RabbitMQ 推送
-- 在现有库上执行一次；新建库直接使用 schema.sql / init-data.sql
-- 执行：mysql -h127.0.0.1 -uroot -p noframe < database/migration/20261213_article_webhook_push.sql
-- ============================================================

USE `noframe`;
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `sys_user_webhook` (
    `id`               BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`          BIGINT        NOT NULL COMMENT '用户 ID',
    `type`             VARCHAR(16)   NOT NULL COMMENT '机器人类型：FEISHU/DINGTALK',
    `webhook_url`      VARCHAR(1000) NOT NULL COMMENT 'Webhook 地址',
    `secret`           VARCHAR(255)  NOT NULL DEFAULT '' COMMENT '签名密钥',
    `enabled`          TINYINT       NOT NULL DEFAULT 1 COMMENT '是否启用：1是 0否',
    `last_push_time`   DATETIME      DEFAULT NULL COMMENT '最近推送时间',
    `last_push_status` TINYINT       DEFAULT NULL COMMENT '最近推送结果：1成功 0失败',
    `create_time`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_user_webhook_user` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户文章推送 Webhook 配置';
