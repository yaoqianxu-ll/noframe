-- 代码片段库：站长维护的可复用代码片段，前台按语言筛选浏览并一键复制。
CREATE TABLE IF NOT EXISTS `blog_snippet` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `title`       VARCHAR(120) NOT NULL COMMENT '标题',
    `description` VARCHAR(500) DEFAULT NULL COMMENT '描述',
    `language`    VARCHAR(32)  NOT NULL DEFAULT 'text' COMMENT '代码语言',
    `code`        MEDIUMTEXT   NOT NULL COMMENT '代码内容',
    `tags`        VARCHAR(200) DEFAULT NULL COMMENT '标签（逗号分隔）',
    `is_public`   TINYINT      NOT NULL DEFAULT 1 COMMENT '是否公开：1公开 0隐藏',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_blog_snippet_language` (`language`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '代码片段表';

-- 前台导航新增「代码片段」入口（幂等）。
INSERT INTO `sys_nav_menu` (`label`, `path`, `icon`, `group_name`, `sort`, `status`)
SELECT '代码片段', '/snippets', 'carbon:code', 'explore', 13, 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_nav_menu` WHERE `path` = '/snippets');

-- 后台「内容管理」下新增「代码片段」菜单（幂等，兼容自定义菜单排序）。
INSERT INTO `sys_admin_menu` (`parent_id`, `label`, `route_name`, `icon`, `sort`, `status`)
SELECT parent.`id`, '代码片段', 'snippets', 'carbon:code', 10, 1
FROM `sys_admin_menu` parent
WHERE parent.`label` = '内容管理'
  AND parent.`parent_id` IS NULL
  AND NOT EXISTS (
      SELECT 1 FROM `sys_admin_menu` existing WHERE existing.`route_name` = 'snippets'
  )
ORDER BY parent.`id`
LIMIT 1;
