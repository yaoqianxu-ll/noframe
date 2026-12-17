-- 第三方登录：新增 Google OAuth 配置。

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'oauth', 'oauth_google_enabled', 'true', 'boolean', '是否启用 Google 登录', 8
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'oauth_google_enabled');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'oauth', 'oauth_google_client_id', '', 'text', 'Google OAuth 2.0 Client ID', 9
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'oauth_google_client_id');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'oauth', 'oauth_google_client_secret', '', 'password', 'Google OAuth 2.0 Client Secret（已配置时不回显，留空表示不修改）', 10
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'oauth_google_client_secret');
