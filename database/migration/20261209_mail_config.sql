-- 邮件配置项（SMTP）
-- 已初始化过的新库可忽略；旧库执行本脚本后可在管理后台「站点配置 → 邮件配置」填写。
SET NAMES utf8mb4;

USE noframe;

INSERT INTO sys_site_config (config_group, config_key, config_value, config_type, description, sort) VALUES
    ('mail', 'mail_enabled', 'false', 'boolean', '是否启用邮件发送', 1),
    ('mail', 'mail_host', '', 'text', 'SMTP 服务器地址，例如 smtp.qq.com', 2),
    ('mail', 'mail_port', '465', 'text', 'SMTP 端口（465 通常为 SSL，587 通常为 STARTTLS）', 3),
    ('mail', 'mail_username', '', 'text', 'SMTP 登录账号 / 授权码账号', 4),
    ('mail', 'mail_password', '', 'password', 'SMTP 密码或授权码（已配置时不会回显，留空表示不修改）', 5),
    ('mail', 'mail_from', '', 'text', '发件人邮箱（支持 显示名 <邮箱> 格式）', 6),
    ('mail', 'mail_ssl', 'true', 'boolean', '是否使用 SSL（关闭则使用 STARTTLS）', 7)
ON DUPLICATE KEY UPDATE
    config_group = VALUES(config_group),
    description = VALUES(description),
    sort = VALUES(sort);
