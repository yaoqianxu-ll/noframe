-- 后台菜单分组收敛：
-- 1) 「内容管理」拆成「内容」与「资源」；
-- 2) 新增「审核中心」，把文章审核、头像审核、评论、留言、友链等审核入口集中；
-- 3) 新增「审核工作台」统一处理页面。

-- 顶级分组：内容 / 资源 / 审核中心
UPDATE `sys_admin_menu`
SET `label` = '内容', `icon` = 'carbon:document', `sort` = 2
WHERE `parent_id` IS NULL AND `route_name` IS NULL AND `label` = '内容管理';

INSERT INTO `sys_admin_menu` (`parent_id`, `label`, `route_name`, `icon`, `sort`, `status`)
SELECT NULL, '资源', NULL, 'carbon:folder', 3, 1
WHERE NOT EXISTS (
    SELECT 1 FROM (SELECT * FROM `sys_admin_menu`) m
    WHERE m.`parent_id` IS NULL AND m.`route_name` IS NULL AND m.`label` = '资源'
);

INSERT INTO `sys_admin_menu` (`parent_id`, `label`, `route_name`, `icon`, `sort`, `status`)
SELECT NULL, '审核中心', NULL, 'carbon:document-check', 4, 1
WHERE NOT EXISTS (
    SELECT 1 FROM (SELECT * FROM `sys_admin_menu`) m
    WHERE m.`parent_id` IS NULL AND m.`route_name` IS NULL AND m.`label` = '审核中心'
);

-- 内容：文章管理 / 专栏管理 / 相册管理
UPDATE `sys_admin_menu` m
JOIN `sys_admin_menu` parent ON parent.`parent_id` IS NULL AND parent.`route_name` IS NULL AND parent.`label` = '内容'
SET m.`parent_id` = parent.`id`, m.`sort` = CASE m.`route_name`
    WHEN 'articles' THEN 1
    WHEN 'series' THEN 2
    WHEN 'albums' THEN 3
    ELSE m.`sort` END
WHERE m.`route_name` IN ('articles', 'series', 'albums');

-- 资源：分类 / 标签 / 作品 / 实验室 / 笔记
UPDATE `sys_admin_menu` m
JOIN `sys_admin_menu` parent ON parent.`parent_id` IS NULL AND parent.`route_name` IS NULL AND parent.`label` = '资源'
SET m.`parent_id` = parent.`id`, m.`sort` = CASE m.`route_name`
    WHEN 'categories' THEN 1
    WHEN 'tags' THEN 2
    WHEN 'projects' THEN 3
    WHEN 'labs' THEN 4
    WHEN 'notes' THEN 5
    ELSE m.`sort` END
WHERE m.`route_name` IN ('categories', 'tags', 'projects', 'labs', 'notes');

-- 审核中心：工作台 / 文章审核 / 头像审核 / 评论 / 留言 / 友链
INSERT INTO `sys_admin_menu` (`parent_id`, `label`, `route_name`, `icon`, `sort`, `status`)
SELECT parent.`id`, '审核工作台', 'review-workbench', 'carbon:review', 1, 1
FROM `sys_admin_menu` parent
WHERE parent.`parent_id` IS NULL AND parent.`route_name` IS NULL AND parent.`label` = '审核中心'
  AND NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_admin_menu`) m WHERE m.`route_name` = 'review-workbench')
LIMIT 1;

UPDATE `sys_admin_menu` m
JOIN `sys_admin_menu` parent ON parent.`parent_id` IS NULL AND parent.`route_name` IS NULL AND parent.`label` = '审核中心'
SET m.`parent_id` = parent.`id`, m.`sort` = CASE m.`route_name`
    WHEN 'review-workbench' THEN 1
    WHEN 'article-reviews' THEN 2
    WHEN 'avatar-reviews' THEN 3
    WHEN 'comments' THEN 4
    WHEN 'guestbook' THEN 5
    WHEN 'friend-links' THEN 6
    ELSE m.`sort` END
WHERE m.`route_name` IN ('review-workbench', 'article-reviews', 'avatar-reviews', 'comments', 'guestbook', 'friend-links');

-- 顶级菜单顺序：仪表盘 / 内容 / 资源 / 审核中心 / 运营管理 / 用户管理 / 文件管理 / 系统设置
UPDATE `sys_admin_menu` SET `sort` = CASE `label`
    WHEN '仪表盘' THEN 1
    WHEN '内容' THEN 2
    WHEN '资源' THEN 3
    WHEN '审核中心' THEN 4
    WHEN '运营管理' THEN 5
    WHEN '用户管理' THEN 6
    WHEN '文件管理' THEN 7
    WHEN '系统设置' THEN 8
    ELSE `sort` END
WHERE `parent_id` IS NULL AND `route_name` IS NULL OR `route_name` IN ('dashboard', 'users', 'files');
