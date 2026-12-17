-- 备份还原演练记录。
-- 使用 IF NOT EXISTS 兼容已从 database/schema.sql 初始化的数据库，迁移可重复执行。
CREATE TABLE IF NOT EXISTS `sys_backup_drill` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `backup_name`  VARCHAR(128) NOT NULL COMMENT '被演练的备份文件名',
    `status`       VARCHAR(16)  NOT NULL COMMENT '结果：SUCCESS / FAILED',
    `message`      VARCHAR(500) NOT NULL DEFAULT '' COMMENT '结果说明',
    `table_count`  INT          NOT NULL DEFAULT 0 COMMENT '恢复后的表数量',
    `total_rows`   BIGINT       NOT NULL DEFAULT 0 COMMENT '核心表行数合计',
    `duration_ms`  BIGINT       NOT NULL DEFAULT 0 COMMENT '演练耗时（毫秒）',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_sys_backup_drill_create_time` (`create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '备份还原演练记录';
