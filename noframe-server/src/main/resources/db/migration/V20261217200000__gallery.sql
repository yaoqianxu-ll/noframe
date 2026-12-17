-- 相册：相册与照片表。
CREATE TABLE IF NOT EXISTS `blog_album` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `title`       VARCHAR(128) NOT NULL COMMENT '相册名称',
    `slug`        VARCHAR(128) NOT NULL COMMENT 'URL Slug',
    `description` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '相册简介',
    `cover`       VARCHAR(500) NOT NULL DEFAULT '' COMMENT '封面图',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序值（升序）',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1展示 0隐藏',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_album_slug` (`slug`),
    KEY `idx_blog_album_status_sort` (`status`, `sort`, `id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '相册表';

CREATE TABLE IF NOT EXISTS `blog_photo` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `album_id`    BIGINT       NOT NULL COMMENT '所属相册 ID',
    `url`         VARCHAR(500) NOT NULL COMMENT '照片地址',
    `caption`     VARCHAR(255) NOT NULL DEFAULT '' COMMENT '照片说明',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序值（升序）',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_blog_photo_album_sort` (`album_id`, `sort`, `id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '相册照片表';

-- 前台导航新增「相册」入口（幂等）。
INSERT INTO `sys_nav_menu` (`label`, `path`, `icon`, `sort`, `status`)
SELECT '相册', '/gallery', 'carbon:image', 9, 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_nav_menu` WHERE `path` = '/gallery');

-- 后台「内容管理」下新增「相册管理」入口（幂等）。
INSERT INTO `sys_admin_menu` (`parent_id`, `label`, `route_name`, `icon`, `sort`, `status`)
SELECT parent.`id`, '相册管理', 'albums', 'carbon:image', 9, 1
FROM `sys_admin_menu` parent
WHERE parent.`label` = '内容管理'
  AND parent.`parent_id` IS NULL
  AND NOT EXISTS (
      SELECT 1 FROM `sys_admin_menu` existing WHERE existing.`route_name` = 'albums'
  )
ORDER BY parent.`id`
LIMIT 1;
