-- 第三方登录：GitHub / Gitee OAuth。

CREATE TABLE IF NOT EXISTS `sys_user_oauth` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`         BIGINT       NOT NULL COMMENT '用户 ID',
    `provider`        VARCHAR(16)  NOT NULL COMMENT '平台：GITHUB / GITEE',
    `open_id`         VARCHAR(128) NOT NULL COMMENT '平台用户唯一标识',
    `login_name`      VARCHAR(100) NOT NULL DEFAULT '' COMMENT '平台登录名',
    `nickname`        VARCHAR(100) NOT NULL DEFAULT '' COMMENT '平台昵称',
    `avatar`          VARCHAR(500) NOT NULL DEFAULT '' COMMENT '平台头像',
    `email`           VARCHAR(128) NOT NULL DEFAULT '' COMMENT '平台邮箱',
    `last_login_time` DATETIME     DEFAULT NULL COMMENT '最近通过该平台登录时间',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_oauth_provider_open` (`provider`, `open_id`),
    KEY `idx_user_oauth_user` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '第三方登录绑定表';

-- ============================================================
-- 系统配置：第三方登录（OAuth）
-- ============================================================
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'oauth', 'oauth_enabled', 'true', 'boolean', '是否启用第三方登录（GitHub / Gitee）', 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'oauth_enabled');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'oauth', 'oauth_github_enabled', 'true', 'boolean', '是否启用 GitHub 登录', 2
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'oauth_github_enabled');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'oauth', 'oauth_github_client_id', '', 'text', 'GitHub OAuth App Client ID', 3
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'oauth_github_client_id');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'oauth', 'oauth_github_client_secret', '', 'password', 'GitHub OAuth App Client Secret（已配置时不回显，留空表示不修改）', 4
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'oauth_github_client_secret');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'oauth', 'oauth_gitee_enabled', 'true', 'boolean', '是否启用 Gitee 登录', 5
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'oauth_gitee_enabled');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'oauth', 'oauth_gitee_client_id', '', 'text', 'Gitee OAuth 应用 Client ID', 6
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'oauth_gitee_client_id');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'oauth', 'oauth_gitee_client_secret', '', 'password', 'Gitee OAuth 应用 Client Secret（已配置时不回显，留空表示不修改）', 7
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'oauth_gitee_client_secret');
