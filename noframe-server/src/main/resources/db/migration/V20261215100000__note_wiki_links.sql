-- 笔记双向链接：记录 [[slug]] / [[标题]] 形式的站内引用关系。

CREATE TABLE IF NOT EXISTS `blog_note_link` (
    `id`             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `source_note_id` BIGINT       NOT NULL COMMENT '来源笔记 ID',
    `target_note_id` BIGINT       DEFAULT NULL COMMENT '目标笔记 ID（未解析时为空）',
    `raw_target`     VARCHAR(200) NOT NULL COMMENT '原始链接目标',
    `heading`        VARCHAR(200) NOT NULL DEFAULT '' COMMENT '目标小节标题',
    `alias`          VARCHAR(200) NOT NULL DEFAULT '' COMMENT '显示文本',
    `context`        VARCHAR(500) NOT NULL DEFAULT '' COMMENT '正文上下文摘要',
    `create_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_blog_note_link_source` (`source_note_id`),
    KEY `idx_blog_note_link_target` (`target_note_id`),
    KEY `idx_blog_note_link_raw` (`raw_target`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '笔记链接关系表';
