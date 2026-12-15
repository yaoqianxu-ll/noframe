-- Now 页面：管理后台可编辑的 Markdown 内容与更新时间。

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'now', 'now_content',
       '## 正在做\n\n- 维护 NOFRAME 个人数字实验室\n- 写笔记、做实验、记录想法\n\n> 这是此刻的状态，而不是一份长期不变的简介。',
       'textarea', 'Now 页面内容（Markdown）', 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'now_content');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'now', 'now_updated_at', '', 'text', 'Now 页面更新时间（例如 2026-12-15，留空则不展示）', 2
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'now_updated_at');
