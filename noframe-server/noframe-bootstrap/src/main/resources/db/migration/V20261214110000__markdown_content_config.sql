-- Markdown 与图片增强配置（公开配置，前台读取后生效）。

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'content', 'markdown_katex_enabled', 'true', 'boolean', '文章与编辑器启用 KaTeX 数学公式渲染', 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'markdown_katex_enabled');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'content', 'markdown_mermaid_enabled', 'true', 'boolean', '文章与编辑器启用 Mermaid 图表渲染', 2
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'markdown_mermaid_enabled');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'content', 'markdown_code_copy_enabled', 'true', 'boolean', '代码块显示复制按钮', 3
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'markdown_code_copy_enabled');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'content', 'markdown_line_highlight_enabled', 'true', 'boolean', '代码块显示行号与行高亮', 4
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'markdown_line_highlight_enabled');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'content', 'image_webp_enabled', 'true', 'boolean', '上传图片前自动压缩并转为 WebP（GIF / SVG 除外）', 5
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'image_webp_enabled');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'content', 'image_webp_quality', '82', 'number', 'WebP 压缩质量（1-100，数值越高体积越大）', 6
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'image_webp_quality');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'content', 'image_webp_max_width', '1920', 'number', '压缩后最大宽度（像素，0 表示不限制）', 7
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'image_webp_max_width');
