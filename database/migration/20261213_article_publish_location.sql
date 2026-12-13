-- ============================================================
-- NOFRAME 文章发布 IP 属地
-- 内容：blog_article 新增 publish_location，发布时写入省份，之后不再变化
-- 在现有库上执行一次；新建库直接使用 schema.sql / init-data.sql
-- 执行：mysql -h127.0.0.1 -uroot -p noframe < database/migration/20261213_article_publish_location.sql
-- ============================================================

USE `noframe`;
SET NAMES utf8mb4;

ALTER TABLE `blog_article`
    ADD COLUMN `publish_location` VARCHAR(32) NOT NULL DEFAULT ''
    COMMENT '发布 IP 属地（省份）' AFTER `publish_time`;
