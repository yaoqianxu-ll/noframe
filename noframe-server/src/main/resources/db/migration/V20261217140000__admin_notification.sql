-- 管理端审核通知：文章 / 头像 / 评论待审核与用户注册通知。
CREATE TABLE IF NOT EXISTS `sys_admin_notification` (
    `id`          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT        NOT NULL COMMENT '接收管理员 ID',
    `type`        VARCHAR(32)   NOT NULL COMMENT '类型：ARTICLE_REVIEW/AVATAR_REVIEW/COMMENT_REVIEW/USER_REGISTER',
    `title`       VARCHAR(200)  NOT NULL COMMENT '标题',
    `content`     VARCHAR(1000) NOT NULL DEFAULT '' COMMENT '内容',
    `biz_type`    VARCHAR(32)   NOT NULL DEFAULT '' COMMENT '业务类型：ARTICLE/AVATAR/COMMENT/USER',
    `biz_id`      BIGINT        DEFAULT NULL COMMENT '业务 ID',
    `link`        VARCHAR(500)  NOT NULL DEFAULT '' COMMENT '点击跳转的管理端路由',
    `read_status` TINYINT       NOT NULL DEFAULT 0 COMMENT '是否已读：1是 0否',
    `read_time`   DATETIME      DEFAULT NULL COMMENT '阅读时间',
    `create_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_sys_admin_notification_user` (`user_id`, `read_status`, `id`),
    KEY `idx_sys_admin_notification_biz` (`biz_type`, `biz_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '管理端审核通知表';
