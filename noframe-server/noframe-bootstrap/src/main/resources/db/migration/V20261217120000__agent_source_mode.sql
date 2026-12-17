-- 写作 Agent 支持「自由创作 / 结合站内资料」两种来源模式。
ALTER TABLE `ai_agent_run`
    ADD COLUMN `source_mode` VARCHAR(20) NOT NULL DEFAULT 'SITE' COMMENT '创作来源：SITE / FREE' AFTER `goal`;
