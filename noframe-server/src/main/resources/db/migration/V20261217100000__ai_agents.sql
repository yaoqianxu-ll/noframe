-- 第三阶段 P2：写作 Agent 与整理 Agent。
-- Agent 只生成修改预览，作者确认后才写入正式内容；每次落库都写审计记录。
CREATE TABLE `ai_agent_run` (
    `id`           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`      BIGINT        NOT NULL COMMENT '发起用户',
    `agent_type`   VARCHAR(20)   NOT NULL COMMENT '类型：WRITING / ORGANIZING',
    `action`       VARCHAR(40)   NOT NULL COMMENT '动作：WRITE_ARTICLE / ORGANIZE_ARTICLE / ORGANIZE_NOTE / MERGE_NOTES',
    `target_type`  VARCHAR(20)   DEFAULT NULL COMMENT '目标类型：ARTICLE / NOTE',
    `target_ids`   VARCHAR(500)  DEFAULT NULL COMMENT '目标内容 ID，逗号分隔',
    `goal`         VARCHAR(2000) NOT NULL COMMENT '用户目标',
    `model`        VARCHAR(120)  DEFAULT NULL COMMENT '使用的 Chat 模型',
    `status`       VARCHAR(20)   NOT NULL DEFAULT 'RUNNING' COMMENT 'RUNNING / APPLYING / PREVIEW / CONFIRMED / CANCELLED / FAILED',
    `summary`      VARCHAR(500)  DEFAULT NULL COMMENT '变更说明',
    `preview_json` LONGTEXT      DEFAULT NULL COMMENT '预览与待落库数据 JSON',
    `base_hash`    VARCHAR(64)   DEFAULT NULL COMMENT '目标内容基线哈希，用于确认前冲突检测',
    `result_json`  LONGTEXT      DEFAULT NULL COMMENT '落库结果 JSON',
    `error`        VARCHAR(1000) DEFAULT NULL COMMENT '失败原因',
    `confirm_time` DATETIME      DEFAULT NULL COMMENT '确认落库时间',
    `create_time`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_ai_agent_run_user_create` (`user_id`, `create_time`),
    KEY `idx_ai_agent_run_user_status` (`user_id`, `status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI Agent 运行记录';

CREATE TABLE `ai_agent_step` (
    `id`             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `run_id`         BIGINT        NOT NULL COMMENT '所属运行',
    `seq`            INT           NOT NULL COMMENT '执行序号',
    `step_type`      VARCHAR(20)   NOT NULL COMMENT '类型：TOOL / MESSAGE / PREVIEW / APPLY / ERROR',
    `tool_name`      VARCHAR(80)   DEFAULT NULL COMMENT '工具名称',
    `arguments_json` TEXT          DEFAULT NULL COMMENT '工具参数 JSON',
    `result_json`    TEXT          DEFAULT NULL COMMENT '工具结果 JSON（已截断）',
    `status`         VARCHAR(20)   NOT NULL DEFAULT 'OK' COMMENT 'OK / FAILED',
    `message`        VARCHAR(500)  DEFAULT NULL COMMENT '步骤说明',
    `create_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_ai_agent_step_run_seq` (`run_id`, `seq`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI Agent 执行步骤';

CREATE TABLE `ai_agent_audit` (
    `id`          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `run_id`      BIGINT        NOT NULL COMMENT '所属运行',
    `user_id`     BIGINT        NOT NULL COMMENT '操作用户',
    `action`      VARCHAR(40)   NOT NULL COMMENT '落库动作',
    `target_type` VARCHAR(20)   DEFAULT NULL COMMENT '目标类型',
    `target_id`   BIGINT        DEFAULT NULL COMMENT '目标内容 ID',
    `before_json` LONGTEXT      DEFAULT NULL COMMENT '变更前内容 JSON',
    `after_json`  LONGTEXT      DEFAULT NULL COMMENT '变更后内容 JSON',
    `success`     TINYINT       NOT NULL DEFAULT 1 COMMENT '是否成功：1是 0否',
    `error`       VARCHAR(1000) DEFAULT NULL COMMENT '失败原因',
    `client_ip`   VARCHAR(64)   DEFAULT NULL COMMENT '客户端 IP',
    `create_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_ai_agent_audit_run` (`run_id`),
    KEY `idx_ai_agent_audit_user_create` (`user_id`, `create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI Agent 写操作审计';
