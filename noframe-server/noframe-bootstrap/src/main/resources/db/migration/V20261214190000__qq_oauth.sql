-- 第三方登录：新增 QQ 互联 OAuth 配置。

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'oauth', 'oauth_qq_enabled', 'true', 'boolean', '是否启用 QQ 登录', 12
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'oauth_qq_enabled');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'oauth', 'oauth_qq_client_id', '', 'text', 'QQ 互联应用 AppID', 13
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'oauth_qq_client_id');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'oauth', 'oauth_qq_client_secret', '', 'password', 'QQ 互联应用 AppKey（已配置时不回显，留空表示不修改）', 14
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'oauth_qq_client_secret');
