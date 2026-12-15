-- 管理端代理节点控制台配置与菜单。

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'proxy', 'proxy_controller_url', 'http://noframe-proxy:9090', 'text', 'mihomo 外部控制器地址（管理端选择节点、测速与流量统计使用）', 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'proxy_controller_url');
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'proxy', 'proxy_test_url', 'https://www.gstatic.com/generate_204', 'text', '节点测速目标地址', 2
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'proxy_test_url');

INSERT INTO `sys_admin_menu` (`parent_id`, `label`, `route_name`, `icon`, `sort`, `status`)
SELECT p.id, '代理节点', 'proxy', 'carbon:network-4', 6, 1
FROM `sys_admin_menu` p
WHERE p.label = '系统设置' AND p.route_name IS NULL
  AND NOT EXISTS (SELECT 1 FROM `sys_admin_menu` WHERE `route_name` = 'proxy')
LIMIT 1;
