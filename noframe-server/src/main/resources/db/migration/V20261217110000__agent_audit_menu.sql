-- 后台「系统设置」下增加 Agent 审计入口（幂等，兼容自定义菜单排序）。
INSERT INTO `sys_admin_menu` (`parent_id`, `label`, `route_name`, `icon`, `sort`, `status`)
SELECT parent.`id`, 'Agent 审计', 'agent-audits', 'carbon:bot', 6, 1
FROM `sys_admin_menu` parent
WHERE parent.`label` = '系统设置'
  AND parent.`parent_id` IS NULL
  AND NOT EXISTS (
      SELECT 1 FROM `sys_admin_menu` existing WHERE existing.`route_name` = 'agent-audits'
  )
ORDER BY parent.`id`
LIMIT 1;
