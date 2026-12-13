-- ============================================================
-- 系统设置新增「数据备份」菜单
-- 在现有库上执行一次；新建库直接使用 schema.sql / init-data.sql
-- ============================================================
SET NAMES utf8mb4;
USE `noframe`;

INSERT INTO `sys_admin_menu` (`parent_id`, `label`, `route_name`, `icon`, `sort`, `status`)
SELECT 7, '数据备份', 'backup', 'carbon:data-base', 5, 1
WHERE NOT EXISTS (
    SELECT 1 FROM (SELECT `route_name` FROM `sys_admin_menu`) AS existing
    WHERE existing.`route_name` = 'backup'
);

-- 修复早期未指定连接字符集时写入的乱码
UPDATE `sys_admin_menu`
SET `label` = '数据备份', `icon` = 'carbon:data-base'
WHERE `route_name` = 'backup';
