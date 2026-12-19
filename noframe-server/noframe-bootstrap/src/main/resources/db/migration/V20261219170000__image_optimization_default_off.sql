-- 图片优化默认关闭：文章正文与封面使用原图，需要时可在管理后台「站点配置 → 图片优化」开启。
UPDATE `sys_site_config`
SET `config_value` = 'false'
WHERE `config_group` = 'image' AND `config_key` = 'image_optimization_enabled';
