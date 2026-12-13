-- 登录日志补充设备信息，并新增登录设备表

SET NAMES utf8mb4;

ALTER TABLE `sys_login_log`
    ADD COLUMN `device_type` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '设备类型' AFTER `user_agent`,
    ADD COLUMN `os_name` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '操作系统' AFTER `device_type`,
    ADD COLUMN `os_version` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '系统版本' AFTER `os_name`,
    ADD COLUMN `browser_name` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '浏览器及版本' AFTER `os_version`;

CREATE TABLE IF NOT EXISTS `sys_login_device` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`      BIGINT       NOT NULL COMMENT '用户 ID',
    `token_hash`   CHAR(64)     NOT NULL COMMENT '会话 Token 的 SHA-256',
    `login_type`   VARCHAR(32)  NOT NULL DEFAULT '' COMMENT '登录方式',
    `ip`           VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '登录 IP',
    `user_agent`   VARCHAR(500) NOT NULL DEFAULT '' COMMENT 'User-Agent',
    `device_type`  VARCHAR(32)  NOT NULL DEFAULT '' COMMENT '设备类型',
    `os_name`      VARCHAR(32)  NOT NULL DEFAULT '' COMMENT '操作系统',
    `os_version`   VARCHAR(32)  NOT NULL DEFAULT '' COMMENT '系统版本',
    `browser_name` VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '浏览器及版本',
    `login_time`   DATETIME     NOT NULL COMMENT '登录时间',
    `expires_time` DATETIME     DEFAULT NULL COMMENT '登录时的过期时间快照',
    `status`       TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1在线 0已退出/过期',
    `logout_time`  DATETIME     DEFAULT NULL COMMENT '退出时间',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_login_device_token` (`token_hash`),
    KEY `idx_sys_login_device_user` (`user_id`, `login_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '登录设备表';
