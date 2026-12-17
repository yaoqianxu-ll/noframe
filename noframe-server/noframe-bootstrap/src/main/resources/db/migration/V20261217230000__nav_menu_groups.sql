-- 前台导航分组：主站导航只保留内容主轴，次级入口收进「探索」下拉。
-- group_name: main 主站 / explore 探索

ALTER TABLE `sys_nav_menu`
    ADD COLUMN `group_name` VARCHAR(16) NOT NULL DEFAULT 'main' COMMENT '导航分组：main 主站 / explore 探索' AFTER `icon`;

UPDATE `sys_nav_menu` SET `group_name` = 'main'
WHERE `path` IN ('/journal', '/works', '/lab', '/notes', '/studio', '/about');

UPDATE `sys_nav_menu` SET `group_name` = 'explore'
WHERE `path` IN ('/series', '/gallery', '/guestbook', '/links', '/archive');

-- 归档从页脚 Sitemap 提升为正式导航项（探索分组）
INSERT INTO `sys_nav_menu` (`label`, `path`, `icon`, `group_name`, `sort`, `status`)
SELECT '归档', '/archive', 'carbon:archive', 'explore', 11, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_nav_menu` WHERE `path` = '/archive');

-- 主站与探索分组内的顺序
UPDATE `sys_nav_menu` SET `sort` = 1 WHERE `path` = '/journal';
UPDATE `sys_nav_menu` SET `sort` = 2 WHERE `path` = '/works';
UPDATE `sys_nav_menu` SET `sort` = 3 WHERE `path` = '/lab';
UPDATE `sys_nav_menu` SET `sort` = 4 WHERE `path` = '/notes';
UPDATE `sys_nav_menu` SET `sort` = 5 WHERE `path` = '/studio';
UPDATE `sys_nav_menu` SET `sort` = 6 WHERE `path` = '/about';
UPDATE `sys_nav_menu` SET `sort` = 7 WHERE `path` = '/series';
UPDATE `sys_nav_menu` SET `sort` = 8 WHERE `path` = '/gallery';
UPDATE `sys_nav_menu` SET `sort` = 9 WHERE `path` = '/guestbook';
UPDATE `sys_nav_menu` SET `sort` = 10 WHERE `path` = '/links';
UPDATE `sys_nav_menu` SET `sort` = 11 WHERE `path` = '/archive';
