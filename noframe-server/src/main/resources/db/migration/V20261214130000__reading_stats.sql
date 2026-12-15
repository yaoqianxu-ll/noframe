-- 文章阅读数据：完读率、阅读时长与阅读记录。

ALTER TABLE `blog_article`
    ADD COLUMN `read_count` BIGINT NOT NULL DEFAULT 0 COMMENT '阅读统计次数' AFTER `comment_count`,
    ADD COLUMN `total_read_seconds` BIGINT NOT NULL DEFAULT 0 COMMENT '累计阅读时长（秒）' AFTER `read_count`,
    ADD COLUMN `complete_read_count` BIGINT NOT NULL DEFAULT 0 COMMENT '完读次数（进度 >= 90%）' AFTER `total_read_seconds`;

CREATE TABLE IF NOT EXISTS `blog_article_read_log` (
    `id`               BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `article_id`       BIGINT      NOT NULL COMMENT '文章 ID',
    `user_id`          BIGINT      DEFAULT NULL COMMENT '登录用户 ID（可选）',
    `session_id`       VARCHAR(64) NOT NULL COMMENT '阅读会话 ID（每次打开页面生成）',
    `duration_seconds` INT         NOT NULL DEFAULT 0 COMMENT '阅读时长（秒）',
    `progress`         INT         NOT NULL DEFAULT 0 COMMENT '最大阅读进度（0-100）',
    `completed`        TINYINT     NOT NULL DEFAULT 0 COMMENT '是否完读：1 是 0 否',
    `create_time`      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_article_read_session` (`article_id`, `session_id`),
    KEY `idx_article_read_user` (`user_id`),
    KEY `idx_article_read_create_time` (`create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章阅读记录';
