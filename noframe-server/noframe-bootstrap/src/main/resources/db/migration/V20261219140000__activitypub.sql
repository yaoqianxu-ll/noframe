-- ActivityPub：让 Mastodon 等联邦宇宙实例可以关注本站（Actor / Outbox / Followers / Inbox）。

CREATE TABLE IF NOT EXISTS `blog_ap_follower` (
    `id`                   BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `actor_id`             VARCHAR(1000) NOT NULL COMMENT '关注者 actor 地址（唯一）',
    `inbox_url`            VARCHAR(1000) DEFAULT NULL COMMENT '关注者收件箱地址',
    `shared_inbox_url`     VARCHAR(1000) DEFAULT NULL COMMENT '关注者所属实例的共享收件箱（优先投递）',
    `username`             VARCHAR(255)  DEFAULT NULL COMMENT '从 actor 地址解析出的用户名',
    `domain`               VARCHAR(255)  DEFAULT NULL COMMENT '从 actor 地址解析出的实例域名',
    `status`               TINYINT       NOT NULL DEFAULT 0 COMMENT '状态：0待确认 1关注中 2已拒绝',
    `follow_activity_json` TEXT          DEFAULT NULL COMMENT '原始 Follow 活动 JSON',
    `create_time`          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_ap_follower_actor_id` (`actor_id`(768)),
    KEY `idx_blog_ap_follower_status` (`status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'ActivityPub 关注者表';

-- ============================================================
-- 系统配置：ActivityPub 联邦（group=federation，幂等插入）
-- ============================================================
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'federation', 'ap_enabled', 'false', 'boolean', '是否启用 ActivityPub 联邦（Mastodon 关注）', 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'ap_enabled');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'federation', 'ap_username', 'blog', 'text', 'ActivityPub 账号用户名（@用户名@域名）', 2
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'ap_username');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'federation', 'ap_display_name', 'NOFRAME', 'text', 'Actor 显示名称', 3
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'ap_display_name');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'federation', 'ap_summary', '', 'text', 'Actor 简介（为空时回退到站点描述）', 4
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'ap_summary');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'federation', 'ap_private_key', '', 'password', 'ActivityPub 私钥（PKCS#8 PEM，首次使用时自动生成，已配置时不回显，留空表示不修改）', 5
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'ap_private_key');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'federation', 'ap_public_key', '', 'text', 'ActivityPub 公钥（X.509 PEM，首次使用时自动生成，随 Actor 下发）', 6
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'ap_public_key');
