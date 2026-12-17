-- 文章专栏 / 系列：专栏表 + 文章关联专栏与专栏内排序。
CREATE TABLE IF NOT EXISTS `blog_series` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `title`       VARCHAR(128) NOT NULL COMMENT '专栏名称',
    `slug`        VARCHAR(128) NOT NULL COMMENT 'URL Slug',
    `description` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '专栏简介',
    `cover`       VARCHAR(500) NOT NULL DEFAULT '' COMMENT '封面图',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序值（升序）',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1展示 0隐藏',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_series_slug` (`slug`),
    KEY `idx_blog_series_status_sort` (`status`, `sort`, `id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章专栏表';

ALTER TABLE `blog_article`
    ADD COLUMN `series_id` BIGINT DEFAULT NULL COMMENT '所属专栏 ID' AFTER `category_id`,
    ADD COLUMN `series_sort` INT NOT NULL DEFAULT 0 COMMENT '专栏内排序（升序）' AFTER `series_id`,
    ADD KEY `idx_blog_article_series` (`series_id`, `series_sort`);

-- 前台导航新增「专栏」入口（幂等）。
INSERT INTO `sys_nav_menu` (`label`, `path`, `icon`, `sort`, `status`)
SELECT '专栏', '/series', 'carbon:catalog', 8, 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_nav_menu` WHERE `path` = '/series');

-- 后台「内容管理」下新增「专栏管理」入口（幂等）。
INSERT INTO `sys_admin_menu` (`parent_id`, `label`, `route_name`, `icon`, `sort`, `status`)
SELECT parent.`id`, '专栏管理', 'series', 'carbon:catalog', 8, 1
FROM `sys_admin_menu` parent
WHERE parent.`label` = '内容管理'
  AND parent.`parent_id` IS NULL
  AND NOT EXISTS (
      SELECT 1 FROM `sys_admin_menu` existing WHERE existing.`route_name` = 'series'
  )
ORDER BY parent.`id`
LIMIT 1;
