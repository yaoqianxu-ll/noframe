-- Newsletter 周报与 PWA Web Push 订阅。

CREATE TABLE IF NOT EXISTS `newsletter_subscriber` (
    `id`                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`           BIGINT       DEFAULT NULL COMMENT '关联用户 ID（可选）',
    `email`             VARCHAR(128) NOT NULL COMMENT '订阅邮箱',
    `status`            TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1 订阅中 0 已退订',
    `unsubscribe_token` VARCHAR(64)  NOT NULL COMMENT '退订令牌',
    `subscribe_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '最近订阅时间',
    `unsubscribe_time`  DATETIME     DEFAULT NULL COMMENT '退订时间',
    `create_time`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_newsletter_subscriber_email` (`email`),
    UNIQUE KEY `uk_newsletter_subscriber_token` (`unsubscribe_token`),
    KEY `idx_newsletter_subscriber_user` (`user_id`),
    KEY `idx_newsletter_subscriber_status` (`status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'Newsletter 订阅者';

CREATE TABLE IF NOT EXISTS `newsletter_send_log` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `trigger_type`    VARCHAR(16)  NOT NULL DEFAULT 'SCHEDULED' COMMENT '触发方式：SCHEDULED / MANUAL',
    `subject`         VARCHAR(200) NOT NULL DEFAULT '' COMMENT '邮件主题',
    `article_count`   INT          NOT NULL DEFAULT 0 COMMENT '文章数量',
    `recipient_count` INT          NOT NULL DEFAULT 0 COMMENT '收件人数',
    `success_count`   INT          NOT NULL DEFAULT 0 COMMENT '成功数',
    `fail_count`      INT          NOT NULL DEFAULT 0 COMMENT '失败数',
    `status`          VARCHAR(16)  NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING / RUNNING / SUCCESS / PARTIAL / FAILED / SKIPPED',
    `message`         VARCHAR(500) NOT NULL DEFAULT '' COMMENT '执行说明',
    `start_time`      DATETIME     DEFAULT NULL COMMENT '开始时间',
    `finish_time`     DATETIME     DEFAULT NULL COMMENT '结束时间',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_newsletter_send_log_trigger` (`trigger_type`, `create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'Newsletter 发送记录';

CREATE TABLE IF NOT EXISTS `sys_web_push_subscription` (
    `id`                BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`           BIGINT        DEFAULT NULL COMMENT '关联用户 ID（可选）',
    `endpoint`          VARCHAR(1024) NOT NULL COMMENT 'Push 服务端点',
    `endpoint_hash`     CHAR(64)      NOT NULL COMMENT '端点 SHA-256（用于唯一索引）',
    `p256dh`            VARCHAR(255)  NOT NULL COMMENT '浏览器 p256dh 公钥',
    `auth`              VARCHAR(255)  NOT NULL COMMENT '浏览器 auth secret',
    `user_agent`        VARCHAR(500)  NOT NULL DEFAULT '' COMMENT '订阅时 User-Agent',
    `status`            TINYINT       NOT NULL DEFAULT 1 COMMENT '状态：1 有效 0 失效',
    `last_success_time` DATETIME      DEFAULT NULL COMMENT '最近推送成功时间',
    `create_time`       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_web_push_endpoint_hash` (`endpoint_hash`),
    KEY `idx_web_push_user` (`user_id`),
    KEY `idx_web_push_status` (`status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'Web Push 浏览器订阅';

-- ============================================================
-- 系统配置：Newsletter 周报
-- ============================================================
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'newsletter', 'newsletter_enabled', 'true', 'boolean', '是否启用 Newsletter 周报（前台显示订阅入口，并按计划发送）', 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'newsletter_enabled');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'newsletter', 'newsletter_weekday', '1', 'number', '周报发送日：1=周一 … 7=周日', 2
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'newsletter_weekday');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'newsletter', 'newsletter_hour', '9', 'number', '周报发送小时（0-23）', 3
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'newsletter_hour');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'newsletter', 'newsletter_minute', '0', 'number', '周报发送分钟（0-59）', 4
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'newsletter_minute');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'newsletter', 'newsletter_subject', 'NOFRAME 本周精选', 'text', '周报邮件主题', 5
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'newsletter_subject');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'newsletter', 'newsletter_max_articles', '8', 'number', '每期最多推送的文章数', 6
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'newsletter_max_articles');

-- ============================================================
-- 系统配置：PWA Web Push
-- ============================================================
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'push', 'web_push_enabled', 'false', 'boolean', '是否启用 PWA Web Push 新文章推送', 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'web_push_enabled');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'push', 'web_push_vapid_public_key', '', 'text', 'VAPID 公钥（可点击下方按钮一键生成）', 2
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'web_push_vapid_public_key');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'push', 'web_push_vapid_private_key', '', 'password', 'VAPID 私钥（已配置时不回显，留空表示不修改）', 3
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'web_push_vapid_private_key');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'push', 'web_push_subject', 'mailto:hello@noframe.local', 'text', 'VAPID 联系地址（mailto: 或 https://）', 4
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'web_push_subject');

-- 管理端菜单：Newsletter 订阅
INSERT INTO `sys_admin_menu` (`parent_id`, `label`, `route_name`, `icon`, `sort`, `status`)
SELECT p.id, 'Newsletter 订阅', 'newsletter', 'carbon:email', 4, 1
FROM `sys_admin_menu` p
WHERE p.label = '运营管理' AND p.route_name IS NULL
  AND NOT EXISTS (SELECT 1 FROM `sys_admin_menu` WHERE `route_name` = 'newsletter')
LIMIT 1;
