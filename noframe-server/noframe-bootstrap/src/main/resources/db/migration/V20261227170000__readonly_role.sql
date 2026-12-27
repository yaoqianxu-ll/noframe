-- 只读管理员角色：可以登录管理后台并查看数据，但不能执行任何修改操作。
INSERT INTO `sys_role` (`code`, `name`, `description`)
SELECT 'READONLY', '只读管理员', '仅可查看管理后台，不能修改任何数据'
WHERE NOT EXISTS (SELECT 1 FROM `sys_role` WHERE `code` = 'READONLY');
