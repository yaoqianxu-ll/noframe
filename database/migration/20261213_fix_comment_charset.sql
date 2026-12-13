-- ============================================================
-- 修复历史迁移在非 utf8mb4 连接下写入的表 / 字段注释乱码
-- 在现有库上执行一次；ALTER COMMENT 可重复执行
-- ============================================================
SET NAMES utf8mb4;
USE `noframe`;

ALTER TABLE `sys_login_device` COMMENT = '登录设备表';
ALTER TABLE `sys_nav_menu` COMMENT = '前台导航菜单表';
ALTER TABLE `blog_article` MODIFY COLUMN `publish_location` varchar(32) NOT NULL DEFAULT '' COMMENT '发布 IP 属地（省份）';
ALTER TABLE `chat_room` MODIFY COLUMN `private_key` varchar(64) NULL DEFAULT NULL COMMENT '私聊唯一键（较小的用户ID:较大的用户ID）';
ALTER TABLE `sys_login_device` MODIFY COLUMN `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键';
ALTER TABLE `sys_login_device` MODIFY COLUMN `user_id` bigint NOT NULL COMMENT '用户 ID';
ALTER TABLE `sys_login_device` MODIFY COLUMN `token_hash` char(64) NOT NULL COMMENT '会话 Token 的 SHA-256';
ALTER TABLE `sys_login_device` MODIFY COLUMN `login_type` varchar(32) NOT NULL DEFAULT '' COMMENT '登录方式';
ALTER TABLE `sys_login_device` MODIFY COLUMN `ip` varchar(64) NOT NULL DEFAULT '' COMMENT '登录 IP';
ALTER TABLE `sys_login_device` MODIFY COLUMN `device_type` varchar(32) NOT NULL DEFAULT '' COMMENT '设备类型';
ALTER TABLE `sys_login_device` MODIFY COLUMN `os_name` varchar(32) NOT NULL DEFAULT '' COMMENT '操作系统';
ALTER TABLE `sys_login_device` MODIFY COLUMN `os_version` varchar(32) NOT NULL DEFAULT '' COMMENT '系统版本';
ALTER TABLE `sys_login_device` MODIFY COLUMN `browser_name` varchar(64) NOT NULL DEFAULT '' COMMENT '浏览器及版本';
ALTER TABLE `sys_login_device` MODIFY COLUMN `login_time` datetime NOT NULL COMMENT '登录时间';
ALTER TABLE `sys_login_device` MODIFY COLUMN `expires_time` datetime NULL DEFAULT NULL COMMENT '登录时的过期时间快照';
ALTER TABLE `sys_login_device` MODIFY COLUMN `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1在线 0已退出/过期';
ALTER TABLE `sys_login_device` MODIFY COLUMN `logout_time` datetime NULL DEFAULT NULL COMMENT '退出时间';
ALTER TABLE `sys_login_device` MODIFY COLUMN `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间';
ALTER TABLE `sys_login_device` MODIFY COLUMN `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';
ALTER TABLE `sys_login_log` MODIFY COLUMN `device_type` varchar(32) NOT NULL DEFAULT '' COMMENT '设备类型';
ALTER TABLE `sys_login_log` MODIFY COLUMN `os_name` varchar(32) NOT NULL DEFAULT '' COMMENT '操作系统';
ALTER TABLE `sys_login_log` MODIFY COLUMN `os_version` varchar(32) NOT NULL DEFAULT '' COMMENT '系统版本';
ALTER TABLE `sys_login_log` MODIFY COLUMN `browser_name` varchar(64) NOT NULL DEFAULT '' COMMENT '浏览器及版本';
ALTER TABLE `sys_nav_menu` MODIFY COLUMN `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键';
ALTER TABLE `sys_nav_menu` MODIFY COLUMN `label` varchar(32) NOT NULL COMMENT '菜单名称';
ALTER TABLE `sys_nav_menu` MODIFY COLUMN `path` varchar(255) NOT NULL COMMENT '跳转地址：站内以 / 开头，外链以 http(s):// 或 mailto: 开头';
ALTER TABLE `sys_nav_menu` MODIFY COLUMN `sort` int NOT NULL DEFAULT '0' COMMENT '排序值（升序）';
ALTER TABLE `sys_nav_menu` MODIFY COLUMN `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1展示 0隐藏';
ALTER TABLE `sys_nav_menu` MODIFY COLUMN `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间';
ALTER TABLE `sys_nav_menu` MODIFY COLUMN `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';
