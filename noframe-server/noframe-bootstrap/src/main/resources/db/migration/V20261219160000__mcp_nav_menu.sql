-- 前台导航新增「MCP」入口（探索分组，幂等）。
INSERT INTO `sys_nav_menu` (`label`, `path`, `icon`, `group_name`, `sort`, `status`)
SELECT 'MCP', '/mcp', 'carbon:plug', 'explore', 14, 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_nav_menu` WHERE `path` = '/mcp');
