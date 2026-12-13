-- ============================================================
-- NOFRAME 聊天富媒体（语音 / 视频 / 位置）
-- 内容：扩展 chat_message.msg_type 类型；新增百度地图 AK 配置项
-- 在现有库上执行一次；新建库直接使用 schema.sql / init-data.sql
-- 执行：mysql -h127.0.0.1 -uroot -p noframe < database/migration/20261213_chat_rich_media.sql
-- ============================================================

USE `noframe`;
SET NAMES utf8mb4;

ALTER TABLE `chat_message`
    MODIFY COLUMN `msg_type` VARCHAR(16) NOT NULL DEFAULT 'TEXT'
        COMMENT '类型：TEXT/IMAGE/ARTICLE/VOICE/VIDEO/LOCATION/SYSTEM';

INSERT IGNORE INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
VALUES ('map', 'baidu_map_ak', '', 'text',
        '百度地图浏览器端 AK（用于聊天位置消息，需在百度地图开放平台配置 Referer 白名单）', 1);
