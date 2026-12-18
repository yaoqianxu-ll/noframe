-- 文章划线批注：登录用户在文章正文选中文字后划线并写批注，仅本人可见。
CREATE TABLE IF NOT EXISTS `blog_article_annotation` (
    `id`           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `article_id`   BIGINT        NOT NULL COMMENT '文章 ID',
    `user_id`      BIGINT        NOT NULL COMMENT '用户 ID（批注仅本人可见）',
    `quote`        VARCHAR(500)  NOT NULL COMMENT '选中的原文片段',
    `start_offset` INT           NOT NULL COMMENT '选区起点（正文 textContent 字符偏移，含）',
    `end_offset`   INT           NOT NULL COMMENT '选区终点（正文 textContent 字符偏移，不含）',
    `note`         VARCHAR(1000) DEFAULT NULL COMMENT '批注内容，为空表示纯划线',
    `create_time`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_blog_article_annotation_user_article` (`user_id`, `article_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章划线批注表';
