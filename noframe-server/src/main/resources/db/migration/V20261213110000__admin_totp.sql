-- 管理端 TOTP 两步验证字段。
-- MySQL 8 不支持 ADD COLUMN IF NOT EXISTS，使用 information_schema 判断以兼容两类数据库：
-- 1) 已从 database/schema.sql 初始化（字段已存在，跳过）；
-- 2) 旧版本升级（自动补列）。

SET @has_totp_secret := (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'totp_secret'
);
SET @sql := IF(@has_totp_secret = 0,
    'ALTER TABLE `sys_user` ADD COLUMN `totp_secret` VARCHAR(64) NULL AFTER `last_login_time`',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_totp_enabled := (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'totp_enabled'
);
SET @sql := IF(@has_totp_enabled = 0,
    'ALTER TABLE `sys_user` ADD COLUMN `totp_enabled` TINYINT NOT NULL DEFAULT 0 AFTER `totp_secret`',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_totp_recovery := (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'totp_recovery_codes'
);
SET @sql := IF(@has_totp_recovery = 0,
    'ALTER TABLE `sys_user` ADD COLUMN `totp_recovery_codes` TEXT NULL AFTER `totp_enabled`',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
