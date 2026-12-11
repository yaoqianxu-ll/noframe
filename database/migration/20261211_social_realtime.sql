-- ============================================================
-- NOFRAME 社交与实时能力迁移（在已有库上执行一次）
-- 内容：
--   1. 用户文章审核字段
--   2. 文章协作成员 / 邀请码
--   3. 好友关系
--   4. 聊天室 / 成员 / 消息
--   5. 通知与公告
-- 执行：mysql -h127.0.0.1 -uroot -p noframe < database/migration/20261211_social_realtime.sql
-- ============================================================

USE `noframe`;
SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 1. 文章审核
-- ------------------------------------------------------------
ALTER TABLE `blog_article`
    ADD COLUMN `review_status` TINYINT NOT NULL DEFAULT 2 COMMENT '审核状态：0未提交 1待审核 2已通过 3已拒绝' AFTER `status`,
    ADD COLUMN `review_remark` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '审核意见' AFTER `review_status`,
    ADD COLUMN `reviewer_id` BIGINT DEFAULT NULL COMMENT '审核人 ID' AFTER `review_remark`,
    ADD COLUMN `review_time` DATETIME DEFAULT NULL COMMENT '审核时间' AFTER `reviewer_id`;

CREATE INDEX `idx_blog_article_review_status` ON `blog_article` (`review_status`, `status`);

-- 历史文章默认视为已通过审核
UPDATE `blog_article` SET `review_status` = 2 WHERE `review_status` IS NULL;

-- ------------------------------------------------------------
-- 2. 文章协作
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `blog_article_collaborator`;
CREATE TABLE `blog_article_collaborator` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `article_id`  BIGINT      NOT NULL COMMENT '文章 ID',
    `user_id`     BIGINT      NOT NULL COMMENT '协作者用户 ID',
    `role`        VARCHAR(16) NOT NULL DEFAULT 'EDITOR' COMMENT '角色：OWNER 所有者 / EDITOR 协作者',
    `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_article_collaborator` (`article_id`, `user_id`),
    KEY `idx_article_collaborator_user` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章协作者表';

DROP TABLE IF EXISTS `blog_article_invite`;
CREATE TABLE `blog_article_invite` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `article_id`   BIGINT       NOT NULL COMMENT '文章 ID',
    `inviter_id`   BIGINT       NOT NULL COMMENT '邀请人 ID',
    `code`         CHAR(6)      NOT NULL COMMENT '6 位随机邀请码',
    `expires_time` DATETIME     NOT NULL COMMENT '过期时间',
    `max_uses`     INT          NOT NULL DEFAULT 20 COMMENT '最大使用次数',
    `used_count`   INT          NOT NULL DEFAULT 0 COMMENT '已使用次数',
    `status`       TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1有效 0失效',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_article_invite_code` (`code`),
    KEY `idx_article_invite_article` (`article_id`, `status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章协作邀请码表';

-- ------------------------------------------------------------
-- 3. 好友
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `sys_user_friend`;
CREATE TABLE `sys_user_friend` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT      NOT NULL COMMENT '发起人 / 好友持有者',
    `friend_id`   BIGINT      NOT NULL COMMENT '对方用户 ID',
    `status`      TINYINT     NOT NULL DEFAULT 0 COMMENT '状态：0待接受 1已接受 2已拒绝',
    `remark`      VARCHAR(64) NOT NULL DEFAULT '' COMMENT '好友备注',
    `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_friend_pair` (`user_id`, `friend_id`),
    KEY `idx_user_friend_status` (`user_id`, `status`),
    KEY `idx_user_friend_reverse` (`friend_id`, `status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户好友关系表';

-- ------------------------------------------------------------
-- 4. 聊天
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `chat_room`;
CREATE TABLE `chat_room` (
    `id`                  BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`                VARCHAR(100) NOT NULL DEFAULT '' COMMENT '聊天室名称',
    `avatar`              VARCHAR(500) NOT NULL DEFAULT '' COMMENT '聊天室头像',
    `type`                VARCHAR(16)  NOT NULL DEFAULT 'GROUP' COMMENT '类型：GROUP 群聊 / PRIVATE 私聊',
    `owner_id`            BIGINT       DEFAULT NULL COMMENT '群主 ID（私聊为空）',
    `notice`              VARCHAR(500) NOT NULL DEFAULT '' COMMENT '群公告',
    `member_count`        INT          NOT NULL DEFAULT 0 COMMENT '成员数',
    `last_message_id`     BIGINT       DEFAULT NULL COMMENT '最后一条消息 ID',
    `last_message_preview` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '最后一条消息摘要',
    `last_message_time`   DATETIME     DEFAULT NULL COMMENT '最后消息时间',
    `status`              TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1正常 0已解散',
    `create_time`         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_chat_room_last_message` (`last_message_time`),
    KEY `idx_chat_room_owner` (`owner_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '聊天室表';

DROP TABLE IF EXISTS `chat_room_member`;
CREATE TABLE `chat_room_member` (
    `id`                    BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `room_id`               BIGINT      NOT NULL COMMENT '聊天室 ID',
    `user_id`               BIGINT      NOT NULL COMMENT '用户 ID',
    `role`                  VARCHAR(16) NOT NULL DEFAULT 'MEMBER' COMMENT '角色：OWNER 群主 / ADMIN 管理员 / MEMBER 成员',
    `last_read_message_id`  BIGINT      NOT NULL DEFAULT 0 COMMENT '最后已读消息 ID',
    `join_time`             DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    `status`                TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1在群 0已退群',
    `create_time`           DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`           DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_chat_room_member` (`room_id`, `user_id`),
    KEY `idx_chat_room_member_user` (`user_id`, `status`),
    KEY `idx_chat_room_member_room` (`room_id`, `status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '聊天室成员表';

DROP TABLE IF EXISTS `chat_message`;
CREATE TABLE `chat_message` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `room_id`       BIGINT       NOT NULL COMMENT '聊天室 ID',
    `sender_id`     BIGINT       NOT NULL COMMENT '发送人 ID',
    `msg_type`      VARCHAR(16)  NOT NULL DEFAULT 'TEXT' COMMENT '类型：TEXT/IMAGE/ARTICLE/SYSTEM',
    `content`       TEXT COMMENT '文本内容',
    `article_id`    BIGINT       DEFAULT NULL COMMENT '分享的文章 ID',
    `client_msg_id` VARCHAR(64)  DEFAULT NULL COMMENT '客户端消息 ID（幂等）',
    `extra`         VARCHAR(1000) NOT NULL DEFAULT '' COMMENT '扩展数据 JSON',
    `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_chat_message_client` (`client_msg_id`),
    KEY `idx_chat_message_room` (`room_id`, `id`),
    KEY `idx_chat_message_sender` (`sender_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '聊天消息表';

-- ------------------------------------------------------------
-- 5. 通知与公告
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `sys_notice`;
CREATE TABLE `sys_notice` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `title`        VARCHAR(200) NOT NULL COMMENT '标题',
    `content`      TEXT COMMENT '正文（Markdown / 纯文本）',
    `type`         VARCHAR(16)  NOT NULL DEFAULT 'NOTICE' COMMENT '类型：NOTICE 通知 / ANNOUNCEMENT 公告 / ACTIVITY 活动',
    `status`       TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0草稿 1已发布 2已撤回',
    `publisher_id` BIGINT       DEFAULT NULL COMMENT '发布人 ID',
    `publish_time` DATETIME     DEFAULT NULL COMMENT '发布时间',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_sys_notice_status` (`status`, `publish_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '系统通知/公告表';

DROP TABLE IF EXISTS `sys_notification`;
CREATE TABLE `sys_notification` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`       BIGINT        NOT NULL COMMENT '接收用户 ID',
    `type`          VARCHAR(32)   NOT NULL COMMENT '类型：SYSTEM/ANNOUNCEMENT/ARTICLE_REVIEW/ARTICLE_COLLAB/CHAT_INVITE/ARTICLE_SHARE',
    `title`         VARCHAR(200)  NOT NULL COMMENT '标题',
    `content`       VARCHAR(1000) NOT NULL DEFAULT '' COMMENT '内容',
    `biz_type`      VARCHAR(32)   NOT NULL DEFAULT '' COMMENT '业务类型：ARTICLE/CHAT_ROOM/NOTICE',
    `biz_id`        BIGINT        DEFAULT NULL COMMENT '业务 ID',
    `link`          VARCHAR(500)  NOT NULL DEFAULT '' COMMENT '点击跳转地址',
    `read_status`   TINYINT       NOT NULL DEFAULT 0 COMMENT '是否已读：1是 0否',
    `read_time`     DATETIME      DEFAULT NULL COMMENT '阅读时间',
    `action_status` TINYINT       NOT NULL DEFAULT 0 COMMENT '业务动作：0未处理 1已接受 2已拒绝',
    `create_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_sys_notification_user` (`user_id`, `read_status`, `id`),
    KEY `idx_sys_notification_biz` (`biz_type`, `biz_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户通知表';
