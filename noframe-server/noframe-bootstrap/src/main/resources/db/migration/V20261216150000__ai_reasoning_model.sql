-- AI 深度思考模型：开启「深度思考」时使用，未配置时复用普通 Chat 模型。

INSERT IGNORE INTO `sys_site_config`
    (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
VALUES
    ('ai', 'ai_reasoning_model', '', 'text', '深度思考模型（如 deepseek-reasoner），留空则复用普通 Chat 模型', 81);
