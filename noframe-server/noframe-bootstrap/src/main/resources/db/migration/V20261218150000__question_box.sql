-- 匿名提问箱：访客可匿名（或登录）向站长提问，站长回答并审核通过后前台公开展示。
CREATE TABLE IF NOT EXISTS `blog_question` (
    `id`               BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`          BIGINT        DEFAULT NULL COMMENT '提问用户 ID（匿名可空）',
    `nickname`         VARCHAR(50)   DEFAULT NULL COMMENT '提问昵称',
    `content`          VARCHAR(500)  NOT NULL COMMENT '提问内容',
    `status`           TINYINT       NOT NULL DEFAULT 0 COMMENT '状态：0待回答 1已通过 2已拒绝',
    `answer_content`   VARCHAR(1000) DEFAULT NULL COMMENT '站长回答内容',
    `answer_admin_id`  BIGINT        DEFAULT NULL COMMENT '回答管理员 ID',
    `answer_time`      DATETIME      DEFAULT NULL COMMENT '回答时间',
    `create_time`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_blog_question_status_id` (`status`, `id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '匿名提问箱表';

-- 前台导航新增「提问箱」入口（幂等）。
INSERT INTO `sys_nav_menu` (`label`, `path`, `icon`, `group_name`, `sort`, `status`)
SELECT '提问箱', '/questions', 'carbon:help', 'explore', 12, 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_nav_menu` WHERE `path` = '/questions');

-- 后台「运营管理」下新增「提问箱」审核入口（幂等，兼容自定义菜单排序）。
INSERT INTO `sys_admin_menu` (`parent_id`, `label`, `route_name`, `icon`, `sort`, `status`)
SELECT parent.`id`, '提问箱', 'questions', 'carbon:help', 6, 1
FROM `sys_admin_menu` parent
WHERE parent.`label` = '运营管理'
  AND parent.`parent_id` IS NULL
  AND NOT EXISTS (
      SELECT 1 FROM `sys_admin_menu` existing WHERE existing.`route_name` = 'questions'
  )
ORDER BY parent.`id`
LIMIT 1;
