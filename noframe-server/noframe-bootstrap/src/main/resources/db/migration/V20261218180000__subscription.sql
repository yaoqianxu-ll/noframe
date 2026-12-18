-- 按专栏 / 标签订阅更新：登录用户订阅某个专栏或某个标签，专栏/标签下有新文章发布时发送站内通知。
CREATE TABLE IF NOT EXISTS `blog_subscription` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT      NOT NULL COMMENT '订阅用户 ID',
    `target_type` VARCHAR(16) NOT NULL COMMENT '订阅目标类型：SERIES 专栏 / TAG 标签',
    `target_id`   BIGINT      NOT NULL COMMENT '订阅目标 ID（专栏 ID 或标签 ID）',
    `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_subscription` (`user_id`, `target_type`, `target_id`),
    KEY `idx_blog_subscription_target` (`target_type`, `target_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '专栏/标签订阅表';
