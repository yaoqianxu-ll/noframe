-- 灵感收集箱：一句话、一个链接、一张图随手记录；写作时可让 AI 把一条灵感扩成提纲。
CREATE TABLE IF NOT EXISTS `blog_inspiration` (
    `id`          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT        NOT NULL COMMENT '所属用户 ID',
    `type`        VARCHAR(16)   NOT NULL DEFAULT 'TEXT' COMMENT '类型：TEXT 文本 / LINK 链接 / IMAGE 图片',
    `content`     VARCHAR(2000) NOT NULL DEFAULT '' COMMENT '文本内容（≤2000）',
    `url`         VARCHAR(1000) DEFAULT NULL COMMENT '链接（可空）',
    `image_url`   VARCHAR(1000) DEFAULT NULL COMMENT '图片地址（可空）',
    `source`      VARCHAR(32)   NOT NULL DEFAULT 'WEB' COMMENT '来源：WEB / SHARE / TELEGRAM',
    `status`      TINYINT       NOT NULL DEFAULT 0 COMMENT '状态：0 收件箱 / 1 已整理 / 2 已归档',
    `outline`     TEXT          DEFAULT NULL COMMENT 'AI 生成的写作提纲（Markdown，可空）',
    `outline_title` VARCHAR(200) DEFAULT NULL COMMENT 'AI 拟定的文章标题（可空）',
    `article_id`  BIGINT        DEFAULT NULL COMMENT '转为文章后的文章 ID（可空）',
    `create_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_blog_inspiration_user_status` (`user_id`, `status`),
    KEY `idx_blog_inspiration_user_create` (`user_id`, `create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '灵感收集箱表';

-- Telegram 灵感机器人配置（config_key 全局唯一，INSERT ... SELECT ... WHERE NOT EXISTS 保证幂等）。
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'telegram', 'telegram_enabled', 'false', 'boolean', '是否启用 Telegram 灵感机器人', 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'telegram_enabled');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'telegram', 'telegram_bot_token', '', 'password', 'Telegram Bot Token（已配置时不回显）', 2
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'telegram_bot_token');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'telegram', 'telegram_webhook_secret', '', 'password', 'Telegram Webhook Secret Token', 3
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'telegram_webhook_secret');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'telegram', 'telegram_owner_user_id', '', 'text', '接收灵感的站内用户 ID（留空自动取第一个管理员）', 4
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'telegram_owner_user_id');

-- 前台导航新增「灵感箱」入口（探索分组，幂等）。
INSERT INTO `sys_nav_menu` (`label`, `path`, `icon`, `group_name`, `sort`, `status`)
SELECT '灵感箱', '/inspiration', 'carbon:idea', 'explore', 13, 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_nav_menu` WHERE `path` = '/inspiration');
