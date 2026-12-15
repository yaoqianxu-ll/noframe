-- 国内服务器访问 Google OAuth 接口需要出站代理（可选）。
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'oauth', 'oauth_google_proxy', '', 'text', 'Google OAuth 出站代理（国内服务器必填，如 http://127.0.0.1:7890；支持 http:// 与 socks5://）', 11
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'oauth_google_proxy');
