-- ============================================================
-- 管理端（后台）菜单：与前台导航 sys_nav_menu 完全独立
-- 在现有库上执行一次；新建库直接使用 schema.sql / init-data.sql
-- ============================================================

SET NAMES utf8mb4;

USE `noframe`;

DROP TABLE IF EXISTS `sys_admin_menu`;
CREATE TABLE `sys_admin_menu` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `parent_id`   BIGINT       DEFAULT NULL COMMENT '父级菜单 ID（顶级为空）',
    `label`       VARCHAR(32)  NOT NULL COMMENT '菜单名称',
    `route_name`  VARCHAR(64)  DEFAULT NULL COMMENT '前端路由 name（分组菜单为空）',
    `icon`        VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '图标标识（Iconify 图标名）',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序值（升序）',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1展示 0隐藏',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_admin_menu_route` (`route_name`),
    KEY `idx_sys_admin_menu_parent_sort` (`parent_id`, `sort`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '管理端菜单表';

INSERT INTO `sys_admin_menu` (`id`, `parent_id`, `label`, `route_name`, `icon`, `sort`, `status`) VALUES
    (1, NULL, '仪表盘', 'dashboard', 'carbon:dashboard', 1, 1),
    (2, NULL, '内容管理', NULL, 'carbon:document', 2, 1),
    (3, NULL, '运营管理', NULL, 'carbon:bullhorn', 3, 1),
    (4, NULL, '用户管理', 'users', 'carbon:user-multiple', 4, 1),
    (5, NULL, '头像审核', 'avatar-reviews', 'carbon:user-avatar', 5, 1),
    (6, NULL, '文件管理', 'files', 'carbon:folder', 6, 1),
    (7, NULL, '系统设置', NULL, 'carbon:settings', 7, 1),
    (8, 2, '文章管理', 'articles', 'carbon:blog', 1, 1),
    (9, 2, '文章审核', 'article-reviews', 'carbon:document-check', 2, 1),
    (10, 2, '分类管理', 'categories', 'carbon:category', 3, 1),
    (11, 2, '标签管理', 'tags', 'carbon:tag', 4, 1),
    (12, 2, '作品管理', 'projects', 'carbon:portfolio', 5, 1),
    (13, 2, '实验室管理', 'labs', 'carbon:chemistry', 6, 1),
    (14, 2, '笔记管理', 'notes', 'carbon:notebook', 7, 1),
    (15, 3, 'Banner 管理', 'banners', 'carbon:image', 1, 1),
    (16, 3, '评论管理', 'comments', 'carbon:chat', 2, 1),
    (17, 3, '通知管理', 'notices', 'carbon:notification', 3, 1),
    (18, 7, '前台导航', 'nav-menus', 'carbon:menu', 1, 1),
    (19, 7, '后台菜单', 'admin-menus', 'carbon:grid', 2, 1),
    (20, 7, '站点配置', 'site-config', 'carbon:settings-adjust', 3, 1),
    (21, 7, '系统日志', 'logs', 'carbon:list', 4, 1);
