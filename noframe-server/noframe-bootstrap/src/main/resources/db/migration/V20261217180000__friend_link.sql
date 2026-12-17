-- 友链：访客申请、站长审核与展示（复用评论 / 留言板的审核与限流语义）。
CREATE TABLE IF NOT EXISTS `blog_friend_link` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`         VARCHAR(64)  NOT NULL COMMENT '站点名称',
    `url`          VARCHAR(500) NOT NULL COMMENT '站点地址',
    `avatar`       VARCHAR(500) NOT NULL DEFAULT '' COMMENT '头像 / Logo 地址',
    `description`  VARCHAR(255) NOT NULL DEFAULT '' COMMENT '站点简介',
    `applicant_id` BIGINT       NOT NULL COMMENT '申请人用户 ID',
    `status`       TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0待审核 1已通过 2已拒绝',
    `sort`         INT          NOT NULL DEFAULT 0 COMMENT '排序值（升序）',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_blog_friend_link_status_sort` (`status`, `sort`, `id`),
    KEY `idx_blog_friend_link_user` (`applicant_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '友情链接表';

-- 前台导航新增「友链」入口（幂等）。
INSERT INTO `sys_nav_menu` (`label`, `path`, `icon`, `sort`, `status`)
SELECT '友链', '/links', 'carbon:link', 10, 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_nav_menu` WHERE `path` = '/links');

-- 后台「运营管理」下新增「友链管理」入口（幂等）。
INSERT INTO `sys_admin_menu` (`parent_id`, `label`, `route_name`, `icon`, `sort`, `status`)
SELECT parent.`id`, '友链管理', 'friend-links', 'carbon:link', 5, 1
FROM `sys_admin_menu` parent
WHERE parent.`label` = '运营管理'
  AND parent.`parent_id` IS NULL
  AND NOT EXISTS (
      SELECT 1 FROM `sys_admin_menu` existing WHERE existing.`route_name` = 'friend-links'
  )
ORDER BY parent.`id`
LIMIT 1;
