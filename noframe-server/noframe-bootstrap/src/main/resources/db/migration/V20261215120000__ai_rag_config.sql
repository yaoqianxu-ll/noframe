-- AI 语义检索与站内 RAG 配置。密钥仅在管理后台填写，前台接口不下发。

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'ai', 'ai_enabled', 'false', 'boolean', '是否启用语义检索与站内 AI 问答', 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'ai_enabled');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'ai', 'ai_base_url', '', 'text', 'OpenAI 兼容 API Base URL，例如 https://api.siliconflow.cn/v1', 2
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'ai_base_url');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'ai', 'ai_api_key', '', 'password', 'Embedding / Chat API Key（已配置时不回显，留空表示不修改；本地 Ollama 可留空）', 3
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'ai_api_key');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'ai', 'ai_embedding_model', '', 'text', 'Embedding 模型，例如 BAAI/bge-m3', 4
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'ai_embedding_model');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'ai', 'ai_embedding_dim', '1024', 'number', 'Embedding 维度，必须与模型一致（例如 bge-m3 为 1024）', 5
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'ai_embedding_dim');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'ai', 'ai_chat_base_url', '', 'text', '可选：Chat 使用独立 Base URL 时填写，留空则复用 AI Base URL', 6
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'ai_chat_base_url');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'ai', 'ai_chat_api_key', '', 'password', '可选：Chat 使用独立 API Key 时填写（已配置时不回显，留空表示不修改）', 7
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'ai_chat_api_key');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'ai', 'ai_chat_model', '', 'text', 'Chat 模型，例如 deepseek-ai/DeepSeek-V3 或 qwen-plus', 8
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'ai_chat_model');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'ai', 'ai_top_k', '5', 'number', 'RAG 检索返回的资料片段数（1-10）', 9
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'ai_top_k');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'ai', 'ai_min_score', '0.25', 'number', '向量相似度下限（0-1，低于该值的片段不参与结果）', 10
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'ai_min_score');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'ai', 'ai_system_prompt', '', 'textarea', 'AI 问答系统提示词，留空使用内置的站内资料约束提示词', 11
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'ai_system_prompt');
