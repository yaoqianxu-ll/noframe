-- ============================================================
-- 私聊房间唯一键：防止并发创建重复私聊
-- 在 20261211_social_realtime.sql 之后执行一次
-- ============================================================

SET NAMES utf8mb4;

USE `noframe`;

ALTER TABLE `chat_room`
    ADD COLUMN `private_key` VARCHAR(64) DEFAULT NULL COMMENT '私聊唯一键（较小的用户ID:较大的用户ID）' AFTER `owner_id`;

-- 回填历史私聊房间（仅处理恰好两名有效成员的房间）
UPDATE `chat_room` r
INNER JOIN (
    SELECT room_id, MIN(user_id) AS min_id, MAX(user_id) AS max_id, COUNT(*) AS member_count
    FROM `chat_room_member`
    WHERE status = 1
    GROUP BY room_id
) m ON m.room_id = r.id AND m.member_count = 2
SET r.private_key = CONCAT(m.min_id, ':', m.max_id)
WHERE r.type = 'PRIVATE' AND r.private_key IS NULL;

ALTER TABLE `chat_room`
    ADD UNIQUE KEY `uk_chat_room_private_key` (`private_key`);
