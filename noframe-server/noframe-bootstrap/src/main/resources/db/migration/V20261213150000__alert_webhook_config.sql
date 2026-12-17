-- 告警 Webhook 改为可在管理后台「系统配置 → 告警配置」维护。
-- Webhook 地址或密钥留空时仍回退到环境变量 ALERT_WEBHOOK_*。
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'alert', 'alert_webhook_enabled', 'false', 'boolean', '是否启用告警转发', 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'alert_webhook_enabled');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'alert', 'alert_webhook_type', 'DINGTALK', 'text', '机器人类型：FEISHU 或 DINGTALK', 2
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'alert_webhook_type');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'alert', 'alert_webhook_url', '', 'password', '机器人 Webhook 地址（已配置时不会回显，留空表示不修改）', 3
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'alert_webhook_url');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'alert', 'alert_webhook_secret', '', 'password', '机器人加签密钥（可选，已配置时不会回显）', 4
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'alert_webhook_secret');
