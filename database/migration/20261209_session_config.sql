-- 会话安全配置：登录有效期与无操作超时，可在管理后台「安全配置」中修改

SET NAMES utf8mb4;

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`) VALUES
    ('security', 'session_token_timeout_days', '7', 'number', '登录有效期（天，1-3650，修改后新登录生效）', 1),
    ('security', 'session_active_timeout_minutes', '0', 'number', '无操作自动退出（分钟，0 表示不启用；填 30 即 30 分钟无操作退出）', 2)
ON DUPLICATE KEY UPDATE
    `description` = VALUES(`description`),
    `config_type` = VALUES(`config_type`),
    `sort` = VALUES(`sort`);
