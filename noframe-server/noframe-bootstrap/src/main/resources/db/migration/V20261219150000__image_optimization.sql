-- 图片优化：OSS 缩略图 + 响应式 srcset 配置项。
INSERT IGNORE INTO `sys_site_config`
    (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
VALUES
    ('image', 'image_optimization_enabled', 'true', 'boolean', '启用图片优化（命中 OSS 域名的图片生成 webp 缩略图与响应式 srcset）', 1),
    ('image', 'image_optimization_widths', '480,800,1200', 'text', '响应式图片宽度档位（英文逗号分隔，单位像素）', 2);
