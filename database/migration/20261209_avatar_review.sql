-- 头像审核
SET NAMES utf8mb4;

ALTER TABLE sys_user
    ADD COLUMN pending_avatar VARCHAR(500) NOT NULL DEFAULT '' COMMENT '待审核头像地址' AFTER avatar,
    ADD COLUMN avatar_review_status TINYINT NOT NULL DEFAULT 0 COMMENT '头像审核状态：0无 1待审核 2已拒绝' AFTER pending_avatar,
    ADD COLUMN avatar_submit_time DATETIME DEFAULT NULL COMMENT '头像提交审核时间' AFTER avatar_review_status;
