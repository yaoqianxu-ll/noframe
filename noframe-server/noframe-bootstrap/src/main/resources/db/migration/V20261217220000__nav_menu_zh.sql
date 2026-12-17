-- 前台主导航文案中文化（幂等）。
UPDATE `sys_nav_menu` SET `label` = '文章' WHERE `path` = '/journal';
UPDATE `sys_nav_menu` SET `label` = '作品' WHERE `path` = '/works';
UPDATE `sys_nav_menu` SET `label` = '实验室' WHERE `path` = '/lab';
UPDATE `sys_nav_menu` SET `label` = '笔记' WHERE `path` = '/notes';
UPDATE `sys_nav_menu` SET `label` = '创作中心' WHERE `path` = '/studio';
UPDATE `sys_nav_menu` SET `label` = '关于' WHERE `path` = '/about';
