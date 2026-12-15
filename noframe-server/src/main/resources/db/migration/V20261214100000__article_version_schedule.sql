-- 文章版本历史与预约发布。

ALTER TABLE `blog_article`
    ADD COLUMN `scheduled_publish_time` DATETIME DEFAULT NULL COMMENT '预约发布时间' AFTER `publish_location`;

CREATE TABLE IF NOT EXISTS `blog_article_version` (
    `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `article_id`       BIGINT       NOT NULL COMMENT '文章 ID',
    `version_no`       INT          NOT NULL COMMENT '版本号（从 1 递增）',
    `title`            VARCHAR(200) NOT NULL COMMENT '标题',
    `subtitle`         VARCHAR(255) NOT NULL DEFAULT '' COMMENT '副标题',
    `slug`             VARCHAR(200) NOT NULL DEFAULT '' COMMENT 'URL Slug',
    `cover`            VARCHAR(500) NOT NULL DEFAULT '' COMMENT '封面图',
    `summary`          VARCHAR(500) NOT NULL DEFAULT '' COMMENT '摘要',
    `content`          LONGTEXT     COMMENT 'Markdown 正文',
    `category_id`      BIGINT       DEFAULT NULL COMMENT '分类 ID',
    `tag_ids`          VARCHAR(1000) NOT NULL DEFAULT '' COMMENT '标签 ID 列表（英文逗号分隔）',
    `is_top`           TINYINT      NOT NULL DEFAULT 0 COMMENT '是否置顶',
    `is_recommend`     TINYINT      NOT NULL DEFAULT 0 COMMENT '是否推荐',
    `seo_title`        VARCHAR(200) NOT NULL DEFAULT '' COMMENT 'SEO 标题',
    `seo_description`  VARCHAR(500) NOT NULL DEFAULT '' COMMENT 'SEO 描述',
    `seo_keywords`     VARCHAR(255) NOT NULL DEFAULT '' COMMENT 'SEO 关键词',
    `status`           TINYINT      NOT NULL DEFAULT 0 COMMENT '保存时文章状态',
    `review_status`    TINYINT      NOT NULL DEFAULT 0 COMMENT '保存时审核状态',
    `editor_id`        BIGINT       DEFAULT NULL COMMENT '编辑人 ID',
    `change_summary`   VARCHAR(255) NOT NULL DEFAULT '' COMMENT '版本说明',
    `create_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_article_version_no` (`article_id`, `version_no`),
    KEY `idx_blog_article_version_article` (`article_id`, `create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章版本历史表';
