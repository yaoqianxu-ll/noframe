-- 留言板：访客留言与站长回复（复用评论的审核状态语义与限流）。
CREATE TABLE IF NOT EXISTS `blog_guestbook` (
    `id`             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`        BIGINT        NOT NULL COMMENT '留言用户 ID',
    `content`        VARCHAR(1000) NOT NULL COMMENT '留言内容',
    `status`         TINYINT       NOT NULL DEFAULT 0 COMMENT '状态：0待审核 1已通过 2已拒绝',
    `reply_content`  VARCHAR(1000) DEFAULT NULL COMMENT '站长回复内容',
    `reply_admin_id` BIGINT        DEFAULT NULL COMMENT '回复管理员 ID',
    `reply_time`     DATETIME      DEFAULT NULL COMMENT '回复时间',
    `create_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_blog_guestbook_status_id` (`status`, `id`),
    KEY `idx_blog_guestbook_user_id` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '留言板表';

-- 前台导航新增「留言板」入口（幂等）。
INSERT INTO `sys_nav_menu` (`label`, `path`, `icon`, `sort`, `status`)
SELECT '留言板', '/guestbook', 'carbon:message-queue', 7, 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_nav_menu` WHERE `path` = '/guestbook');

-- 后台「运营管理」下新增「留言板」审核入口（幂等，兼容自定义菜单排序）。
INSERT INTO `sys_admin_menu` (`parent_id`, `label`, `route_name`, `icon`, `sort`, `status`)
SELECT parent.`id`, '留言板', 'guestbook', 'carbon:forum', 4, 1
FROM `sys_admin_menu` parent
WHERE parent.`label` = '运营管理'
  AND parent.`parent_id` IS NULL
  AND NOT EXISTS (
      SELECT 1 FROM `sys_admin_menu` existing WHERE existing.`route_name` = 'guestbook'
  )
ORDER BY parent.`id`
LIMIT 1;
