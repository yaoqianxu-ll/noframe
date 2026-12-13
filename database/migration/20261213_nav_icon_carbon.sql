-- ============================================================
-- 前台导航图标统一为 Iconify carbon 名称
-- 旧的裸图标键（lucide 时代）转换为 carbon:xxx，便于后台图标库统一维护
-- 在现有库上执行一次
-- ============================================================

SET NAMES utf8mb4;

USE `noframe`;

ALTER TABLE `sys_nav_menu`
    MODIFY COLUMN `icon` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '图标标识（Iconify 图标名，如 carbon:book）';

UPDATE `sys_nav_menu`
SET `icon` = CASE `icon`
    WHEN 'book-open' THEN 'carbon:book'
    WHEN 'briefcase' THEN 'carbon:portfolio'
    WHEN 'flask' THEN 'carbon:chemistry'
    WHEN 'notebook' THEN 'carbon:notebook'
    WHEN 'sparkles' THEN 'carbon:pen'
    WHEN 'user' THEN 'carbon:user'
    WHEN 'home' THEN 'carbon:home'
    WHEN 'search' THEN 'carbon:search'
    WHEN 'message' THEN 'carbon:chat'
    WHEN 'code' THEN 'carbon:code'
    WHEN 'palette' THEN 'carbon:color-palette'
    WHEN 'file-text' THEN 'carbon:document'
    WHEN 'image' THEN 'carbon:image'
    WHEN 'link' THEN 'carbon:link'
    WHEN 'star' THEN 'carbon:star'
    WHEN 'rss' THEN 'carbon:rss'
    WHEN 'mail' THEN 'carbon:email'
    WHEN 'tag' THEN 'carbon:tag'
    WHEN 'folder' THEN 'carbon:folder'
    WHEN 'compass' THEN 'carbon:explore'
    WHEN 'zap' THEN 'carbon:flash'
    WHEN 'globe' THEN 'carbon:earth'
    WHEN 'graduation' THEN 'carbon:education'
    WHEN 'layers' THEN 'carbon:layers'
    WHEN 'camera' THEN 'carbon:camera'
    WHEN 'music' THEN 'carbon:music'
    WHEN 'play' THEN 'carbon:play'
    ELSE `icon`
END
WHERE `icon` IN (
    'book-open', 'briefcase', 'flask', 'notebook', 'sparkles', 'user', 'home', 'search',
    'message', 'code', 'palette', 'file-text', 'image', 'link', 'star', 'rss', 'mail',
    'tag', 'folder', 'compass', 'zap', 'globe', 'graduation', 'layers', 'camera', 'music', 'play'
);
