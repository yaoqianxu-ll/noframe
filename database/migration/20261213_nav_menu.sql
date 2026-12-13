-- ============================================================
-- 前台导航菜单：支持管理端增删改、排序与图标配置
-- 在现有库上执行一次；新建库直接使用 schema.sql / init-data.sql
-- ============================================================

SET NAMES utf8mb4;

USE `noframe`;

DROP TABLE IF EXISTS `sys_nav_menu`;
CREATE TABLE `sys_nav_menu` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `label`       VARCHAR(32)  NOT NULL COMMENT '菜单名称',
    `path`        VARCHAR(255) NOT NULL COMMENT '跳转地址：站内以 / 开头，外链以 http(s):// 或 mailto: 开头',
    `icon`        VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '图标标识（内置图标键）',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序值（升序）',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1展示 0隐藏',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_sys_nav_menu_status_sort` (`status`, `sort`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '前台导航菜单表';

INSERT INTO `sys_nav_menu` (`label`, `path`, `icon`, `sort`, `status`) VALUES
    ('Journal', '/journal', 'book-open', 1, 1),
    ('Works', '/works', 'briefcase', 2, 1),
    ('Lab', '/lab', 'flask', 3, 1),
    ('Notes', '/notes', 'notebook', 4, 1),
    ('Studio', '/studio', 'sparkles', 5, 1),
    ('About', '/about', 'user', 6, 1);
