-- 修复后台菜单中不存在的 Carbon 图标名，避免侧边栏/审核页图标空白。
UPDATE `sys_admin_menu`
SET `icon` = 'carbon:document-tasks'
WHERE `icon` = 'carbon:document-check';
