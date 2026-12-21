-- ============================================================
-- NOFRAME 个人数字实验室 - 数据库初始化脚本
-- MySQL 8.0+ / utf8mb4 / utf8mb4_0900_ai_ci
-- 规范：所有表统一使用 create_time、update_time
-- ============================================================

CREATE DATABASE IF NOT EXISTS `noframe`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE `noframe`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ------------------------------------------------------------
-- 用户与权限
-- ------------------------------------------------------------

DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username`        VARCHAR(64)  DEFAULT NULL COMMENT '登录用户名（全站，注册必填）',
    `email`           VARCHAR(128) NOT NULL COMMENT '邮箱',
    `password`        VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码',
    `nickname`        VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '昵称',
    `avatar`          VARCHAR(500) NOT NULL DEFAULT '' COMMENT '当前展示头像地址',
    `pending_avatar`  VARCHAR(500) NOT NULL DEFAULT '' COMMENT '待审核头像地址',
    `avatar_review_status` TINYINT  NOT NULL DEFAULT 0 COMMENT '头像审核状态：0无 1待审核 2已拒绝',
    `avatar_submit_time`   DATETIME DEFAULT NULL COMMENT '头像提交审核时间',
    `bio`             VARCHAR(500) NOT NULL DEFAULT '' COMMENT '个人简介',
    `status`          TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
    `last_login_time` DATETIME     DEFAULT NULL COMMENT '最后登录时间',
    `totp_secret`     VARCHAR(64)  DEFAULT NULL COMMENT '管理端 TOTP 密钥（Base32）',
    `totp_enabled`    TINYINT      NOT NULL DEFAULT 0 COMMENT '两步验证：1启用 0关闭',
    `totp_recovery_codes` TEXT     DEFAULT NULL COMMENT '一次性恢复码 BCrypt 哈希，换行分隔',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_user_email` (`email`),
    UNIQUE KEY `uk_sys_user_username` (`username`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户表';

DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `code`        VARCHAR(32) NOT NULL COMMENT '角色编码',
    `name`        VARCHAR(64) NOT NULL COMMENT '角色名称',
    `description` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '角色描述',
    `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_role_code` (`code`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色表';

DROP TABLE IF EXISTS `sys_permission`;
CREATE TABLE `sys_permission` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `code`        VARCHAR(64) NOT NULL COMMENT '权限编码',
    `name`        VARCHAR(64) NOT NULL COMMENT '权限名称',
    `description` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '权限描述',
    `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_permission_code` (`code`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '权限表';

DROP TABLE IF EXISTS `sys_user_role`;
CREATE TABLE `sys_user_role` (
    `id`          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT   NOT NULL COMMENT '用户 ID',
    `role_id`     BIGINT   NOT NULL COMMENT '角色 ID',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_user_role` (`user_id`, `role_id`),
    KEY `idx_sys_user_role_role_id` (`role_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户角色关联表';

DROP TABLE IF EXISTS `sys_role_permission`;
CREATE TABLE `sys_role_permission` (
    `id`            BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    `role_id`       BIGINT   NOT NULL COMMENT '角色 ID',
    `permission_id` BIGINT   NOT NULL COMMENT '权限 ID',
    `create_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_role_permission` (`role_id`, `permission_id`),
    KEY `idx_sys_role_permission_permission_id` (`permission_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色权限关联表';

DROP TABLE IF EXISTS `sys_login_log`;
CREATE TABLE `sys_login_log` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT       DEFAULT NULL COMMENT '用户 ID',
    `email`       VARCHAR(128) NOT NULL DEFAULT '' COMMENT '登录邮箱',
    `ip`          VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '登录 IP',
    `user_agent`  VARCHAR(500) NOT NULL DEFAULT '' COMMENT 'User-Agent',
    `device_type` VARCHAR(32)  NOT NULL DEFAULT '' COMMENT '设备类型',
    `os_name`     VARCHAR(32)  NOT NULL DEFAULT '' COMMENT '操作系统',
    `os_version`  VARCHAR(32)  NOT NULL DEFAULT '' COMMENT '系统版本',
    `browser_name` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '浏览器及版本',
    `login_type`  VARCHAR(32)  NOT NULL DEFAULT 'PASSWORD' COMMENT '登录方式：PASSWORD/CODE',
    `success`     TINYINT      NOT NULL DEFAULT 1 COMMENT '是否成功：1是 0否',
    `message`     VARCHAR(255) NOT NULL DEFAULT '' COMMENT '结果说明',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_sys_login_log_user_id` (`user_id`),
    KEY `idx_sys_login_log_email` (`email`),
    KEY `idx_sys_login_log_create_time` (`create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '登录日志表';

DROP TABLE IF EXISTS `sys_login_device`;
CREATE TABLE `sys_login_device` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`      BIGINT       NOT NULL COMMENT '用户 ID',
    `token_hash`   CHAR(64)     NOT NULL COMMENT '会话 Token 的 SHA-256',
    `login_type`   VARCHAR(32)  NOT NULL DEFAULT '' COMMENT '登录方式',
    `ip`           VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '登录 IP',
    `user_agent`   VARCHAR(500) NOT NULL DEFAULT '' COMMENT 'User-Agent',
    `device_type`  VARCHAR(32)  NOT NULL DEFAULT '' COMMENT '设备类型',
    `os_name`      VARCHAR(32)  NOT NULL DEFAULT '' COMMENT '操作系统',
    `os_version`   VARCHAR(32)  NOT NULL DEFAULT '' COMMENT '系统版本',
    `browser_name` VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '浏览器及版本',
    `login_time`   DATETIME     NOT NULL COMMENT '登录时间',
    `expires_time` DATETIME     DEFAULT NULL COMMENT '登录时的过期时间快照',
    `status`       TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1在线 0已退出/过期',
    `logout_time`  DATETIME     DEFAULT NULL COMMENT '退出时间',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_login_device_token` (`token_hash`),
    KEY `idx_sys_login_device_user` (`user_id`, `login_time`),
    KEY `idx_sys_login_device_identity` (`user_id`, `device_type`, `os_name`, `browser_name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '登录设备表';

DROP TABLE IF EXISTS `sys_operation_log`;
CREATE TABLE `sys_operation_log` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT       DEFAULT NULL COMMENT '操作人 ID',
    `username`    VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '操作人名称',
    `operation`   VARCHAR(128) NOT NULL DEFAULT '' COMMENT '操作描述',
    `method`      VARCHAR(16)  NOT NULL DEFAULT '' COMMENT '请求方法',
    `path`        VARCHAR(255) NOT NULL DEFAULT '' COMMENT '请求路径',
    `ip`          VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '操作 IP',
    `params`      TEXT COMMENT '请求参数摘要',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_sys_operation_log_user_id` (`user_id`),
    KEY `idx_sys_operation_log_create_time` (`create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '操作日志表';

-- ------------------------------------------------------------
-- 邮件认证
-- ------------------------------------------------------------

DROP TABLE IF EXISTS `sys_email_code`;
CREATE TABLE `sys_email_code` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `email`        VARCHAR(128) NOT NULL COMMENT '邮箱',
    `code_hash`    VARCHAR(128) NOT NULL COMMENT '验证码哈希（SHA-256）',
    `scene`        VARCHAR(32)  NOT NULL COMMENT '场景：REGISTER/LOGIN/RESET',
    `expires_time` DATETIME     NOT NULL COMMENT '过期时间',
    `used`         TINYINT      NOT NULL DEFAULT 0 COMMENT '是否已使用：1是 0否',
    `ip`           VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '请求 IP',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_sys_email_code_email_scene` (`email`, `scene`),
    KEY `idx_sys_email_code_expires_time` (`expires_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '邮箱验证码记录表';

-- ------------------------------------------------------------
-- 站点管理
-- ------------------------------------------------------------

DROP TABLE IF EXISTS `sys_site_config`;
CREATE TABLE `sys_site_config` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `config_group` VARCHAR(32)  NOT NULL COMMENT '配置分组：basic/copyright/filing/seo/map/other/storage/mail/security/alert',
    `config_key`   VARCHAR(64)  NOT NULL COMMENT '配置键',
    `config_value` TEXT COMMENT '配置值',
    `config_type`  VARCHAR(16)  NOT NULL DEFAULT 'text' COMMENT '值类型：text/textarea/image/boolean/number/json',
    `description`  VARCHAR(255) NOT NULL DEFAULT '' COMMENT '配置说明',
    `sort`         INT          NOT NULL DEFAULT 0 COMMENT '排序',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_site_config_key` (`config_key`),
    KEY `idx_sys_site_config_group` (`config_group`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '站点配置表';

DROP TABLE IF EXISTS `sys_banner`;
CREATE TABLE `sys_banner` (
    `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `title`            VARCHAR(128) NOT NULL COMMENT '标题',
    `subtitle`         VARCHAR(255) NOT NULL DEFAULT '' COMMENT '副标题',
    `image_url`        VARCHAR(500) NOT NULL DEFAULT '' COMMENT 'PC 图片地址',
    `mobile_image_url` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '移动端图片地址',
    `link_url`         VARCHAR(500) NOT NULL DEFAULT '' COMMENT '跳转地址',
    `link_target`      VARCHAR(16)  NOT NULL DEFAULT '_self' COMMENT '打开方式：_self/_blank',
    `position`         VARCHAR(32)  NOT NULL DEFAULT 'home' COMMENT '展示位置',
    `start_time`       DATETIME     DEFAULT NULL COMMENT '开始展示时间',
    `end_time`         DATETIME     DEFAULT NULL COMMENT '结束展示时间',
    `sort`             INT          NOT NULL DEFAULT 0 COMMENT '排序值（升序）',
    `status`           TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：1启用 0禁用',
    `click_count`      BIGINT       NOT NULL DEFAULT 0 COMMENT '点击次数',
    `create_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_sys_banner_position_status` (`position`, `status`, `sort`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'Banner 表';

DROP TABLE IF EXISTS `sys_nav_menu`;
CREATE TABLE `sys_nav_menu` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `label`       VARCHAR(32)  NOT NULL COMMENT '菜单名称',
    `path`        VARCHAR(255) NOT NULL COMMENT '跳转地址：站内以 / 开头，外链以 http(s):// 或 mailto: 开头',
    `icon`        VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '图标标识（Iconify 图标名，如 carbon:book）',
    `group_name`  VARCHAR(16)  NOT NULL DEFAULT 'main' COMMENT '导航分组：main 主站 / explore 探索',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序值（升序）',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1展示 0隐藏',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_sys_nav_menu_status_sort` (`status`, `sort`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '前台导航菜单表';

DROP TABLE IF EXISTS `sys_admin_menu`;
CREATE TABLE `sys_admin_menu` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `parent_id`   BIGINT       DEFAULT NULL COMMENT '父级菜单 ID（顶级为空）',
    `label`       VARCHAR(32)  NOT NULL COMMENT '菜单名称',
    `route_name`  VARCHAR(64)  DEFAULT NULL COMMENT '前端路由 name（分组菜单为空）',
    `icon`        VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '图标标识（Iconify 图标名）',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序值（升序）',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1展示 0隐藏',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_admin_menu_route` (`route_name`),
    KEY `idx_sys_admin_menu_parent_sort` (`parent_id`, `sort`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '管理端菜单表';

-- ------------------------------------------------------------
-- 定时任务
-- ------------------------------------------------------------

DROP TABLE IF EXISTS `sys_scheduled_task`;
CREATE TABLE `sys_scheduled_task` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`            VARCHAR(64)  NOT NULL COMMENT '任务名称',
    `task_type`       VARCHAR(32)  NOT NULL DEFAULT 'BACKUP' COMMENT '任务类型：BACKUP 数据库备份',
    `cron_expression` VARCHAR(64)  NOT NULL COMMENT '执行计划（Spring 6 位 Cron）',
    `retention_days`  INT          NOT NULL DEFAULT 7 COMMENT '备份保留天数',
    `status`          TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
    `last_run_time`   DATETIME     DEFAULT NULL COMMENT '上次执行时间',
    `last_status`     VARCHAR(16)  DEFAULT NULL COMMENT '上次执行结果：SUCCESS / FAILED',
    `last_message`    VARCHAR(500) DEFAULT NULL COMMENT '上次执行信息',
    `next_run_time`   DATETIME     DEFAULT NULL COMMENT '下次执行时间',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_sys_scheduled_task_status_next` (`status`, `next_run_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '定时任务表';

-- ------------------------------------------------------------
-- 文件管理
-- ------------------------------------------------------------

DROP TABLE IF EXISTS `sys_file`;
CREATE TABLE `sys_file` (
    `id`             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `file_name`      VARCHAR(255) NOT NULL COMMENT '原始文件名',
    `file_type`      VARCHAR(100) NOT NULL DEFAULT '' COMMENT 'MIME 类型',
    `file_size`      BIGINT       NOT NULL DEFAULT 0 COMMENT '文件大小（字节）',
    `object_key`     VARCHAR(500) NOT NULL COMMENT 'OSS Object Key',
    `url`            VARCHAR(500) NOT NULL COMMENT '固定公开访问 URL',
    `category`       VARCHAR(32)  NOT NULL DEFAULT 'attachments' COMMENT '文件分类',
    `upload_user_id` BIGINT       DEFAULT NULL COMMENT '上传用户 ID',
    `business`       VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '所属业务',
    `create_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_file_object_key` (`object_key`),
    KEY `idx_sys_file_category` (`category`),
    KEY `idx_sys_file_business` (`business`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文件记录表';

-- ------------------------------------------------------------
-- 博客内容
-- ------------------------------------------------------------

DROP TABLE IF EXISTS `blog_category`;
CREATE TABLE `blog_category` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`        VARCHAR(64)  NOT NULL COMMENT '分类名称',
    `slug`        VARCHAR(128) NOT NULL COMMENT 'URL 别名',
    `description` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '分类描述',
    `type`        VARCHAR(16)  NOT NULL DEFAULT 'ARTICLE' COMMENT '类型：ARTICLE/NOTE',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序值',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_category_slug` (`slug`),
    KEY `idx_blog_category_type` (`type`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '内容分类表';

DROP TABLE IF EXISTS `blog_tag`;
CREATE TABLE `blog_tag` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`        VARCHAR(64)  NOT NULL COMMENT '标签名称',
    `slug`        VARCHAR(128) NOT NULL COMMENT 'URL 别名',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_tag_slug` (`slug`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '标签表';

DROP TABLE IF EXISTS `blog_article`;
CREATE TABLE `blog_article` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `title`           VARCHAR(200) NOT NULL COMMENT '标题',
    `subtitle`        VARCHAR(255) NOT NULL DEFAULT '' COMMENT '副标题',
    `slug`            VARCHAR(200) NOT NULL COMMENT 'URL Slug',
    `cover`           VARCHAR(500) NOT NULL DEFAULT '' COMMENT '封面图',
    `summary`         VARCHAR(500) NOT NULL DEFAULT '' COMMENT '摘要',
    `content`         LONGTEXT COMMENT 'Markdown 正文',
    `category_id`     BIGINT       DEFAULT NULL COMMENT '分类 ID',
    `series_id`       BIGINT       DEFAULT NULL COMMENT '所属专栏 ID',
    `series_sort`     INT          NOT NULL DEFAULT 0 COMMENT '专栏内排序（升序）',
    `author_id`       BIGINT       DEFAULT NULL COMMENT '作者 ID',
    `status`          TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0草稿 1已发布 2已下线',
    `review_status`   TINYINT      NOT NULL DEFAULT 2 COMMENT '审核状态：0未提交 1待审核 2已通过 3已拒绝',
    `review_remark`   VARCHAR(500) NOT NULL DEFAULT '' COMMENT '审核意见',
    `reviewer_id`     BIGINT       DEFAULT NULL COMMENT '审核人 ID',
    `review_time`     DATETIME     DEFAULT NULL COMMENT '审核时间',
    `is_top`          TINYINT      NOT NULL DEFAULT 0 COMMENT '是否置顶',
    `is_recommend`    TINYINT      NOT NULL DEFAULT 0 COMMENT '是否推荐',
    `view_count`      BIGINT       NOT NULL DEFAULT 0 COMMENT '阅读量',
    `like_count`      BIGINT       NOT NULL DEFAULT 0 COMMENT '点赞数',
    `favorite_count`  BIGINT       NOT NULL DEFAULT 0 COMMENT '收藏数',
    `comment_count`   BIGINT       NOT NULL DEFAULT 0 COMMENT '评论数',
    `seo_title`       VARCHAR(200) NOT NULL DEFAULT '' COMMENT 'SEO 标题',
    `seo_description` VARCHAR(500) NOT NULL DEFAULT '' COMMENT 'SEO 描述',
    `seo_keywords`    VARCHAR(255) NOT NULL DEFAULT '' COMMENT 'SEO 关键词',
    `publish_time`    DATETIME     DEFAULT NULL COMMENT '发布时间',
    `publish_location` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '发布 IP 属地（省份）',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_article_slug` (`slug`),
    KEY `idx_blog_article_status_publish_time` (`status`, `publish_time`),
    KEY `idx_blog_article_category_id` (`category_id`),
    KEY `idx_blog_article_series` (`series_id`, `series_sort`),
    KEY `idx_blog_article_author_id` (`author_id`),
    KEY `idx_blog_article_review_status` (`review_status`, `status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章表';

DROP TABLE IF EXISTS `blog_article_tag`;
CREATE TABLE `blog_article_tag` (
    `id`          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    `article_id`  BIGINT   NOT NULL COMMENT '文章 ID',
    `tag_id`      BIGINT   NOT NULL COMMENT '标签 ID',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_article_tag` (`article_id`, `tag_id`),
    KEY `idx_blog_article_tag_tag_id` (`tag_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章标签关联表';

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

DROP TABLE IF EXISTS `blog_comment`;
CREATE TABLE `blog_comment` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `article_id`  BIGINT       NOT NULL COMMENT '文章 ID',
    `user_id`     BIGINT       NOT NULL COMMENT '评论用户 ID',
    `parent_id`   BIGINT       NOT NULL DEFAULT 0 COMMENT '父评论 ID（0 为根评论）',
    `root_id`     BIGINT       NOT NULL DEFAULT 0 COMMENT '根评论 ID',
    `content`     VARCHAR(2000) NOT NULL COMMENT '评论内容',
    `status`      TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0待审核 1已通过 2已拒绝',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_blog_comment_article_status` (`article_id`, `status`),
    KEY `idx_blog_comment_user_id` (`user_id`),
    KEY `idx_blog_comment_root_id` (`root_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '评论表';

DROP TABLE IF EXISTS `blog_guestbook`;
CREATE TABLE `blog_guestbook` (
    `id`             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`        BIGINT        NOT NULL COMMENT '留言用户 ID',
    `content`        VARCHAR(1000) NOT NULL COMMENT '留言内容',
    `status`         TINYINT       NOT NULL DEFAULT 0 COMMENT '状态：0待审核 1已通过 2已拒绝',
    `reply_content`  VARCHAR(1000) DEFAULT NULL COMMENT '站长回复内容',
    `reply_admin_id` BIGINT        DEFAULT NULL COMMENT '回复管理员 ID',
    `reply_time`     DATETIME      DEFAULT NULL COMMENT '回复时间',
    `create_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_blog_guestbook_status_id` (`status`, `id`),
    KEY `idx_blog_guestbook_user_id` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '留言板表';

DROP TABLE IF EXISTS `blog_friend_link`;
CREATE TABLE `blog_friend_link` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`         VARCHAR(64)  NOT NULL COMMENT '站点名称',
    `url`          VARCHAR(500) NOT NULL COMMENT '站点地址',
    `avatar`       VARCHAR(500) NOT NULL DEFAULT '' COMMENT '头像 / Logo 地址',
    `description`  VARCHAR(255) NOT NULL DEFAULT '' COMMENT '站点简介',
    `applicant_id` BIGINT       NOT NULL COMMENT '申请人用户 ID',
    `status`       TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0待审核 1已通过 2已拒绝',
    `sort`         INT          NOT NULL DEFAULT 0 COMMENT '排序值（升序）',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_blog_friend_link_status_sort` (`status`, `sort`, `id`),
    KEY `idx_blog_friend_link_user` (`applicant_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '友情链接表';

DROP TABLE IF EXISTS `blog_series`;
CREATE TABLE `blog_series` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `title`       VARCHAR(128) NOT NULL COMMENT '专栏名称',
    `slug`        VARCHAR(128) NOT NULL COMMENT 'URL Slug',
    `description` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '专栏简介',
    `cover`       VARCHAR(500) NOT NULL DEFAULT '' COMMENT '封面图',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序值（升序）',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1展示 0隐藏',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_series_slug` (`slug`),
    KEY `idx_blog_series_status_sort` (`status`, `sort`, `id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章专栏表';

DROP TABLE IF EXISTS `blog_album`;
CREATE TABLE `blog_album` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `title`       VARCHAR(128) NOT NULL COMMENT '相册名称',
    `slug`        VARCHAR(128) NOT NULL COMMENT 'URL Slug',
    `description` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '相册简介',
    `cover`       VARCHAR(500) NOT NULL DEFAULT '' COMMENT '封面图',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序值（升序）',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1展示 0隐藏',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_album_slug` (`slug`),
    KEY `idx_blog_album_status_sort` (`status`, `sort`, `id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '相册表';

DROP TABLE IF EXISTS `blog_photo`;
CREATE TABLE `blog_photo` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `album_id`    BIGINT       NOT NULL COMMENT '所属相册 ID',
    `url`         VARCHAR(500) NOT NULL COMMENT '照片地址',
    `caption`     VARCHAR(255) NOT NULL DEFAULT '' COMMENT '照片说明',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序值（升序）',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_blog_photo_album_sort` (`album_id`, `sort`, `id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '相册照片表';

DROP TABLE IF EXISTS `blog_like`;
CREATE TABLE `blog_like` (
    `id`          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT   NOT NULL COMMENT '用户 ID',
    `article_id`  BIGINT   NOT NULL COMMENT '文章 ID',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_like_user_article` (`user_id`, `article_id`),
    KEY `idx_blog_like_article_id` (`article_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章点赞表';

DROP TABLE IF EXISTS `blog_favorite`;
CREATE TABLE `blog_favorite` (
    `id`          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT   NOT NULL COMMENT '用户 ID',
    `article_id`  BIGINT   NOT NULL COMMENT '文章 ID',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_favorite_user_article` (`user_id`, `article_id`),
    KEY `idx_blog_favorite_article_id` (`article_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章收藏表';

-- ------------------------------------------------------------
-- 个人作品
-- ------------------------------------------------------------

DROP TABLE IF EXISTS `blog_project`;
CREATE TABLE `blog_project` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `title`       VARCHAR(200) NOT NULL COMMENT '项目名称',
    `slug`        VARCHAR(200) NOT NULL COMMENT 'URL Slug',
    `summary`     VARCHAR(500) NOT NULL DEFAULT '' COMMENT '项目简介',
    `cover`       VARCHAR(500) NOT NULL DEFAULT '' COMMENT '项目封面',
    `content`     LONGTEXT COMMENT '项目介绍（Markdown）',
    `tech_stack`  VARCHAR(255) NOT NULL DEFAULT '' COMMENT '技术栈（逗号分隔）',
    `github_url`  VARCHAR(500) NOT NULL DEFAULT '' COMMENT 'GitHub 地址',
    `demo_url`    VARCHAR(500) NOT NULL DEFAULT '' COMMENT '演示地址',
    `status`      TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0草稿 1已发布',
    `is_featured` TINYINT      NOT NULL DEFAULT 0 COMMENT '是否精选',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序值',
    `view_count`  BIGINT       NOT NULL DEFAULT 0 COMMENT '浏览量',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_project_slug` (`slug`),
    KEY `idx_blog_project_status_sort` (`status`, `sort`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '作品表';

DROP TABLE IF EXISTS `blog_project_tag`;
CREATE TABLE `blog_project_tag` (
    `id`          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    `project_id`  BIGINT   NOT NULL COMMENT '作品 ID',
    `tag_id`      BIGINT   NOT NULL COMMENT '标签 ID',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_project_tag` (`project_id`, `tag_id`),
    KEY `idx_blog_project_tag_tag_id` (`tag_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '作品标签关联表';

-- ------------------------------------------------------------
-- 实验室
-- ------------------------------------------------------------

DROP TABLE IF EXISTS `blog_lab`;
CREATE TABLE `blog_lab` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `title`       VARCHAR(200) NOT NULL COMMENT '实验名称',
    `slug`        VARCHAR(200) NOT NULL COMMENT 'URL Slug',
    `summary`     VARCHAR(500) NOT NULL DEFAULT '' COMMENT '实验简介',
    `cover`       VARCHAR(500) NOT NULL DEFAULT '' COMMENT '预览图',
    `content`     LONGTEXT COMMENT '技术说明（Markdown）',
    `category`    VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '实验分类',
    `tech_stack`  VARCHAR(255) NOT NULL DEFAULT '' COMMENT '技术栈（逗号分隔）',
    `demo_url`    VARCHAR(500) NOT NULL DEFAULT '' COMMENT '在线演示地址',
    `runtime`     VARCHAR(20)  NOT NULL DEFAULT 'EXTERNAL' COMMENT '运行方式：EXTERNAL / HTML / WASM',
    `demo_config` LONGTEXT COMMENT '可玩化配置 JSON：代码、依赖、参数、超时等',
    `status`      TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0草稿 1已发布',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序值',
    `view_count`  BIGINT       NOT NULL DEFAULT 0 COMMENT '浏览量',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_lab_slug` (`slug`),
    KEY `idx_blog_lab_status_sort` (`status`, `sort`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '实验室表';

-- ------------------------------------------------------------
-- 知识笔记
-- ------------------------------------------------------------

DROP TABLE IF EXISTS `blog_note`;
CREATE TABLE `blog_note` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `title`           VARCHAR(200) NOT NULL COMMENT '标题',
    `slug`            VARCHAR(200) NOT NULL COMMENT 'URL Slug',
    `summary`         VARCHAR(500) NOT NULL DEFAULT '' COMMENT '摘要',
    `content`         LONGTEXT COMMENT 'Markdown 正文',
    `category_id`     BIGINT       DEFAULT NULL COMMENT '笔记分类 ID',
    `status`          TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0草稿 1已发布',
    `view_count`      BIGINT       NOT NULL DEFAULT 0 COMMENT '浏览量',
    `seo_title`       VARCHAR(200) NOT NULL DEFAULT '' COMMENT 'SEO 标题',
    `seo_description` VARCHAR(500) NOT NULL DEFAULT '' COMMENT 'SEO 描述',
    `seo_keywords`    VARCHAR(255) NOT NULL DEFAULT '' COMMENT 'SEO 关键词',
    `publish_time`    DATETIME     DEFAULT NULL COMMENT '发布时间',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_note_slug` (`slug`),
    KEY `idx_blog_note_status_publish_time` (`status`, `publish_time`),
    KEY `idx_blog_note_category_id` (`category_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '笔记表';

DROP TABLE IF EXISTS `blog_note_tag`;
CREATE TABLE `blog_note_tag` (
    `id`          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    `note_id`     BIGINT   NOT NULL COMMENT '笔记 ID',
    `tag_id`      BIGINT   NOT NULL COMMENT '标签 ID',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_note_tag` (`note_id`, `tag_id`),
    KEY `idx_blog_note_tag_tag_id` (`tag_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '笔记标签关联表';

DROP TABLE IF EXISTS `blog_note_link`;
CREATE TABLE `blog_note_link` (
    `id`             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `source_note_id` BIGINT       NOT NULL COMMENT '来源笔记 ID',
    `target_note_id` BIGINT       DEFAULT NULL COMMENT '目标笔记 ID（未解析时为空）',
    `raw_target`     VARCHAR(200) NOT NULL COMMENT '原始链接目标',
    `heading`        VARCHAR(200) NOT NULL DEFAULT '' COMMENT '目标小节标题',
    `alias`          VARCHAR(200) NOT NULL DEFAULT '' COMMENT '显示文本',
    `context`        VARCHAR(500) NOT NULL DEFAULT '' COMMENT '正文上下文摘要',
    `create_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_blog_note_link_source` (`source_note_id`),
    KEY `idx_blog_note_link_target` (`target_note_id`),
    KEY `idx_blog_note_link_raw` (`raw_target`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '笔记链接关系表';

-- ------------------------------------------------------------
-- 社交与实时消息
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

DROP TABLE IF EXISTS `chat_room`;
CREATE TABLE `chat_room` (
    `id`                  BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`                VARCHAR(100) NOT NULL DEFAULT '' COMMENT '聊天室名称',
    `avatar`              VARCHAR(500) NOT NULL DEFAULT '' COMMENT '聊天室头像',
    `type`                VARCHAR(16)  NOT NULL DEFAULT 'GROUP' COMMENT '类型：GROUP 群聊 / PRIVATE 私聊',
    `owner_id`            BIGINT       DEFAULT NULL COMMENT '群主 ID（私聊为空）',
    `private_key`         VARCHAR(64)  DEFAULT NULL COMMENT '私聊唯一键（较小的用户ID:较大的用户ID）',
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
    KEY `idx_chat_room_owner` (`owner_id`),
    UNIQUE KEY `uk_chat_room_private_key` (`private_key`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '聊天室表';

DROP TABLE IF EXISTS `chat_room_member`;
CREATE TABLE `chat_room_member` (
    `id`                   BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `room_id`              BIGINT      NOT NULL COMMENT '聊天室 ID',
    `user_id`              BIGINT      NOT NULL COMMENT '用户 ID',
    `role`                 VARCHAR(16) NOT NULL DEFAULT 'MEMBER' COMMENT '角色：OWNER 群主 / ADMIN 管理员 / MEMBER 成员',
    `last_read_message_id` BIGINT      NOT NULL DEFAULT 0 COMMENT '最后已读消息 ID',
    `join_time`            DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    `status`               TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1在群 0已退群',
    `create_time`          DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`          DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_chat_room_member` (`room_id`, `user_id`),
    KEY `idx_chat_room_member_user` (`user_id`, `status`),
    KEY `idx_chat_room_member_room` (`room_id`, `status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '聊天室成员表';

DROP TABLE IF EXISTS `chat_message`;
CREATE TABLE `chat_message` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `room_id`       BIGINT        NOT NULL COMMENT '聊天室 ID',
    `sender_id`     BIGINT        NOT NULL COMMENT '发送人 ID',
    `msg_type`      VARCHAR(16)   NOT NULL DEFAULT 'TEXT' COMMENT '类型：TEXT/IMAGE/ARTICLE/PROFILE_CARD/VOICE/VIDEO/LOCATION/SYSTEM',
    `content`       TEXT COMMENT '文本内容',
    `article_id`    BIGINT        DEFAULT NULL COMMENT '分享的文章 ID',
    `client_msg_id` VARCHAR(64)   DEFAULT NULL COMMENT '客户端消息 ID（幂等）',
    `extra`         VARCHAR(1000) NOT NULL DEFAULT '' COMMENT '扩展数据 JSON',
    `create_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_chat_message_client` (`client_msg_id`),
    KEY `idx_chat_message_room` (`room_id`, `id`),
    KEY `idx_chat_message_sender` (`sender_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '聊天消息表';

-- ------------------------------------------------------------
-- 通知与公告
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

DROP TABLE IF EXISTS `sys_admin_notification`;
CREATE TABLE `sys_admin_notification` (
    `id`          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT        NOT NULL COMMENT '接收管理员 ID',
    `type`        VARCHAR(32)   NOT NULL COMMENT '类型：ARTICLE_REVIEW/AVATAR_REVIEW/COMMENT_REVIEW/USER_REGISTER',
    `title`       VARCHAR(200)  NOT NULL COMMENT '标题',
    `content`     VARCHAR(1000) NOT NULL DEFAULT '' COMMENT '内容',
    `biz_type`    VARCHAR(32)   NOT NULL DEFAULT '' COMMENT '业务类型：ARTICLE/AVATAR/COMMENT/USER',
    `biz_id`      BIGINT        DEFAULT NULL COMMENT '业务 ID',
    `link`        VARCHAR(500)  NOT NULL DEFAULT '' COMMENT '点击跳转的管理端路由',
    `read_status` TINYINT       NOT NULL DEFAULT 0 COMMENT '是否已读：1是 0否',
    `read_time`   DATETIME      DEFAULT NULL COMMENT '阅读时间',
    `create_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_sys_admin_notification_user` (`user_id`, `read_status`, `id`),
    KEY `idx_sys_admin_notification_biz` (`biz_type`, `biz_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '管理端审核通知表';

-- ------------------------------------------------------------
-- 文章推送 Webhook
-- ------------------------------------------------------------

DROP TABLE IF EXISTS `sys_user_webhook`;
CREATE TABLE `sys_user_webhook` (
    `id`               BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`          BIGINT        NOT NULL COMMENT '用户 ID',
    `type`             VARCHAR(16)   NOT NULL COMMENT '机器人类型：FEISHU/DINGTALK',
    `webhook_url`      VARCHAR(1000) NOT NULL COMMENT 'Webhook 地址',
    `secret`           VARCHAR(255)  NOT NULL DEFAULT '' COMMENT '签名密钥',
    `enabled`          TINYINT       NOT NULL DEFAULT 1 COMMENT '是否启用：1是 0否',
    `last_push_time`   DATETIME      DEFAULT NULL COMMENT '最近推送时间',
    `last_push_status` TINYINT       DEFAULT NULL COMMENT '最近推送结果：1成功 0失败',
    `create_time`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_user_webhook_user` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户文章推送 Webhook 配置';

-- ------------------------------------------------------------
-- 访问统计
-- ------------------------------------------------------------

DROP TABLE IF EXISTS `blog_visit_log`;
CREATE TABLE `blog_visit_log` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `path`        VARCHAR(255) NOT NULL DEFAULT '' COMMENT '访问路径',
    `page_type`   VARCHAR(32)  NOT NULL DEFAULT 'page' COMMENT '页面类型：home/article/project/lab/note/other',
    `article_id`  BIGINT       DEFAULT NULL COMMENT '关联文章 ID',
    `user_id`     BIGINT       DEFAULT NULL COMMENT '登录用户 ID',
    `ip`          VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '访问 IP',
    `user_agent`  VARCHAR(500) NOT NULL DEFAULT '' COMMENT 'User-Agent',
    `referer`     VARCHAR(500) NOT NULL DEFAULT '' COMMENT '来源页面',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_blog_visit_log_create_time` (`create_time`),
    KEY `idx_blog_visit_log_page_type` (`page_type`),
    KEY `idx_blog_visit_log_article_id` (`article_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '访问日志表';

-- ------------------------------------------------------------
-- 备份还原演练
-- ------------------------------------------------------------

DROP TABLE IF EXISTS `sys_backup_drill`;
CREATE TABLE `sys_backup_drill` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `backup_name`  VARCHAR(128) NOT NULL COMMENT '被演练的备份文件名',
    `status`       VARCHAR(16)  NOT NULL COMMENT '结果：SUCCESS / FAILED',
    `message`      VARCHAR(500) NOT NULL DEFAULT '' COMMENT '结果说明',
    `table_count`  INT          NOT NULL DEFAULT 0 COMMENT '恢复后的表数量',
    `total_rows`   BIGINT       NOT NULL DEFAULT 0 COMMENT '核心表行数合计',
    `duration_ms`  BIGINT       NOT NULL DEFAULT 0 COMMENT '演练耗时（毫秒）',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_sys_backup_drill_create_time` (`create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '备份还原演练记录';

-- ------------------------------------------------------------
-- AI 数字分身、会话与长期记忆
-- ------------------------------------------------------------

DROP TABLE IF EXISTS `ai_conversation`;
CREATE TABLE `ai_conversation` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`         BIGINT       NOT NULL COMMENT '所属用户',
    `title`           VARCHAR(200) NOT NULL DEFAULT '新对话' COMMENT '会话标题',
    `summary`         VARCHAR(500) NOT NULL DEFAULT '' COMMENT '会话摘要',
    `message_count`   INT          NOT NULL DEFAULT 0 COMMENT '已持久化消息数',
    `last_message_at` DATETIME     DEFAULT NULL COMMENT '最后消息时间',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_ai_conversation_user_last` (`user_id`, `last_message_at`),
    KEY `idx_ai_conversation_user_update` (`user_id`, `update_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI 对话会话';

DROP TABLE IF EXISTS `ai_message`;
CREATE TABLE `ai_message` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `conversation_id` BIGINT       NOT NULL COMMENT '所属会话',
    `user_id`         BIGINT       NOT NULL COMMENT '所属用户',
    `role`            VARCHAR(16)  NOT NULL COMMENT '角色：USER / ASSISTANT',
    `content`         LONGTEXT     NOT NULL COMMENT '消息内容',
    `sources_json`    TEXT         DEFAULT NULL COMMENT '引用溯源 JSON',
    `model`           VARCHAR(128) NOT NULL DEFAULT '' COMMENT '回答模型',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_ai_message_conversation` (`conversation_id`, `id`),
    KEY `idx_ai_message_user` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI 对话消息';

DROP TABLE IF EXISTS `ai_memory`;
CREATE TABLE `ai_memory` (
    `id`                     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`                BIGINT       NOT NULL COMMENT '所属用户',
    `category`               VARCHAR(32)  NOT NULL DEFAULT 'PREFERENCE' COMMENT '类型：PREFERENCE / AGREEMENT / FACT',
    `content`                VARCHAR(500) NOT NULL COMMENT '记忆内容',
    `source_conversation_id` BIGINT       DEFAULT NULL COMMENT '来源会话',
    `enabled`                TINYINT      NOT NULL DEFAULT 1 COMMENT '是否参与对话：1是 0否',
    `last_used_at`           DATETIME     DEFAULT NULL COMMENT '最近注入上下文时间',
    `create_time`            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_ai_memory_user_enabled` (`user_id`, `enabled`),
    KEY `idx_ai_memory_user_source` (`user_id`, `source_conversation_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI 长期记忆';

-- ------------------------------------------------------------
-- AI Agent：写作 / 整理运行、执行步骤与写操作审计
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `ai_agent_run`;
CREATE TABLE `ai_agent_run` (
    `id`           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`      BIGINT        NOT NULL COMMENT '发起用户',
    `agent_type`   VARCHAR(20)   NOT NULL COMMENT '类型：WRITING / ORGANIZING',
    `action`       VARCHAR(40)   NOT NULL COMMENT '动作：WRITE_ARTICLE / ORGANIZE_ARTICLE / ORGANIZE_NOTE / MERGE_NOTES',
    `target_type`  VARCHAR(20)   DEFAULT NULL COMMENT '目标类型：ARTICLE / NOTE',
    `target_ids`   VARCHAR(500)  DEFAULT NULL COMMENT '目标内容 ID，逗号分隔',
    `goal`         VARCHAR(2000) NOT NULL COMMENT '用户目标',
    `source_mode`  VARCHAR(20)   NOT NULL DEFAULT 'SITE' COMMENT '创作来源：SITE / FREE',
    `model`        VARCHAR(120)  DEFAULT NULL COMMENT '使用的 Chat 模型',
    `status`       VARCHAR(20)   NOT NULL DEFAULT 'RUNNING' COMMENT 'RUNNING / APPLYING / PREVIEW / CONFIRMED / CANCELLED / FAILED',
    `summary`      VARCHAR(500)  DEFAULT NULL COMMENT '变更说明',
    `preview_json` LONGTEXT      DEFAULT NULL COMMENT '预览与待落库数据 JSON',
    `base_hash`    VARCHAR(64)   DEFAULT NULL COMMENT '目标内容基线哈希，用于确认前冲突检测',
    `result_json`  LONGTEXT      DEFAULT NULL COMMENT '落库结果 JSON',
    `error`        VARCHAR(1000) DEFAULT NULL COMMENT '失败原因',
    `confirm_time` DATETIME      DEFAULT NULL COMMENT '确认落库时间',
    `create_time`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_ai_agent_run_user_create` (`user_id`, `create_time`),
    KEY `idx_ai_agent_run_user_status` (`user_id`, `status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI Agent 运行记录';

DROP TABLE IF EXISTS `ai_agent_step`;
CREATE TABLE `ai_agent_step` (
    `id`             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `run_id`         BIGINT        NOT NULL COMMENT '所属运行',
    `seq`            INT           NOT NULL COMMENT '执行序号',
    `step_type`      VARCHAR(20)   NOT NULL COMMENT '类型：TOOL / MESSAGE / PREVIEW / APPLY / ERROR',
    `tool_name`      VARCHAR(80)   DEFAULT NULL COMMENT '工具名称',
    `arguments_json` TEXT          DEFAULT NULL COMMENT '工具参数 JSON',
    `result_json`    TEXT          DEFAULT NULL COMMENT '工具结果 JSON（已截断）',
    `status`         VARCHAR(20)   NOT NULL DEFAULT 'OK' COMMENT 'OK / FAILED',
    `message`        VARCHAR(500)  DEFAULT NULL COMMENT '步骤说明',
    `create_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_ai_agent_step_run_seq` (`run_id`, `seq`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI Agent 执行步骤';

DROP TABLE IF EXISTS `ai_agent_audit`;
CREATE TABLE `ai_agent_audit` (
    `id`          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `run_id`      BIGINT        NOT NULL COMMENT '所属运行',
    `user_id`     BIGINT        NOT NULL COMMENT '操作用户',
    `action`      VARCHAR(40)   NOT NULL COMMENT '落库动作',
    `target_type` VARCHAR(20)   DEFAULT NULL COMMENT '目标类型',
    `target_id`   BIGINT        DEFAULT NULL COMMENT '目标内容 ID',
    `before_json` LONGTEXT      DEFAULT NULL COMMENT '变更前内容 JSON',
    `after_json`  LONGTEXT      DEFAULT NULL COMMENT '变更后内容 JSON',
    `success`     TINYINT       NOT NULL DEFAULT 1 COMMENT '是否成功：1是 0否',
    `error`       VARCHAR(1000) DEFAULT NULL COMMENT '失败原因',
    `client_ip`   VARCHAR(64)   DEFAULT NULL COMMENT '客户端 IP',
    `create_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_ai_agent_audit_run` (`run_id`),
    KEY `idx_ai_agent_audit_user_create` (`user_id`, `create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI Agent 写操作审计';

DROP TABLE IF EXISTS `blog_question`;
CREATE TABLE `blog_question` (
    `id`               BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`          BIGINT        DEFAULT NULL COMMENT '提问用户 ID（匿名可空）',
    `nickname`         VARCHAR(50)   DEFAULT NULL COMMENT '提问昵称',
    `content`          VARCHAR(500)  NOT NULL COMMENT '提问内容',
    `status`           TINYINT       NOT NULL DEFAULT 0 COMMENT '状态：0待回答 1已通过 2已拒绝',
    `answer_content`   VARCHAR(1000) DEFAULT NULL COMMENT '站长回答内容',
    `answer_admin_id`  BIGINT        DEFAULT NULL COMMENT '回答管理员 ID',
    `answer_time`      DATETIME      DEFAULT NULL COMMENT '回答时间',
    `create_time`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_blog_question_status_id` (`status`, `id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '匿名提问箱表';

DROP TABLE IF EXISTS `blog_snippet`;
CREATE TABLE `blog_snippet` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `title`       VARCHAR(120) NOT NULL COMMENT '标题',
    `description` VARCHAR(500) DEFAULT NULL COMMENT '描述',
    `language`    VARCHAR(32)  NOT NULL DEFAULT 'text' COMMENT '代码语言',
    `code`        MEDIUMTEXT   NOT NULL COMMENT '代码内容',
    `tags`        VARCHAR(200) DEFAULT NULL COMMENT '标签（逗号分隔）',
    `is_public`   TINYINT      NOT NULL DEFAULT 1 COMMENT '是否公开：1公开 0隐藏',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_blog_snippet_language` (`language`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '代码片段表';

DROP TABLE IF EXISTS `blog_article_annotation`;
CREATE TABLE `blog_article_annotation` (
    `id`           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `article_id`   BIGINT        NOT NULL COMMENT '文章 ID',
    `user_id`      BIGINT        NOT NULL COMMENT '用户 ID（批注仅本人可见）',
    `quote`        VARCHAR(500)  NOT NULL COMMENT '选中的原文片段',
    `start_offset` INT           NOT NULL COMMENT '选区起点（正文 textContent 字符偏移，含）',
    `end_offset`   INT           NOT NULL COMMENT '选区终点（正文 textContent 字符偏移，不含）',
    `note`         VARCHAR(1000) DEFAULT NULL COMMENT '批注内容，为空表示纯划线',
    `create_time`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_blog_article_annotation_user_article` (`user_id`, `article_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章划线批注表';

DROP TABLE IF EXISTS `blog_subscription`;
CREATE TABLE `blog_subscription` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT      NOT NULL COMMENT '订阅用户 ID',
    `target_type` VARCHAR(16) NOT NULL COMMENT '订阅目标类型：SERIES 专栏 / TAG 标签',
    `target_id`   BIGINT      NOT NULL COMMENT '订阅目标 ID（专栏 ID 或标签 ID）',
    `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_subscription` (`user_id`, `target_type`, `target_id`),
    KEY `idx_blog_subscription_target` (`target_type`, `target_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '专栏/标签订阅表';

DROP TABLE IF EXISTS `blog_webmention`;
CREATE TABLE `blog_webmention` (
    `id`              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `article_id`      BIGINT        NOT NULL COMMENT '被提及的文章 ID',
    `source_url`      VARCHAR(1000) NOT NULL COMMENT '提及来源页面地址（外部站点 URL）',
    `target_url`      VARCHAR(1000) NOT NULL COMMENT '被提及的目标地址（本站文章 URL）',
    `status`          TINYINT       NOT NULL DEFAULT 0 COMMENT '状态：0待验证 1已验证展示 2已拒绝',
    `mention_type`    VARCHAR(20)   NOT NULL DEFAULT 'mention' COMMENT '提及类型：mention / reply / like / repost',
    `author_name`     VARCHAR(120)  DEFAULT NULL COMMENT '来源作者名（h-card p-name，解析失败回退到页面域名）',
    `author_url`      VARCHAR(500)  DEFAULT NULL COMMENT '来源作者地址（h-card u-url，解析失败回退到页面域名）',
    `content_excerpt` VARCHAR(1000) DEFAULT NULL COMMENT '来源内容摘要（e-content / p-summary / title）',
    `verified_at`     DATETIME      DEFAULT NULL COMMENT '验证通过时间',
    `create_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_blog_webmention_article_status` (`article_id`, `status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'Webmention 提及表';

DROP TABLE IF EXISTS `blog_inspiration`;
CREATE TABLE `blog_inspiration` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`       BIGINT        NOT NULL COMMENT '所属用户 ID',
    `type`          VARCHAR(16)   NOT NULL DEFAULT 'TEXT' COMMENT '类型：TEXT 文本 / LINK 链接 / IMAGE 图片',
    `content`       VARCHAR(2000) NOT NULL DEFAULT '' COMMENT '文本内容（≤2000）',
    `url`           VARCHAR(1000) DEFAULT NULL COMMENT '链接（可空）',
    `image_url`     VARCHAR(1000) DEFAULT NULL COMMENT '图片地址（可空）',
    `source`        VARCHAR(32)   NOT NULL DEFAULT 'WEB' COMMENT '来源：WEB / SHARE / TELEGRAM',
    `status`        TINYINT       NOT NULL DEFAULT 0 COMMENT '状态：0 收件箱 / 1 已整理 / 2 已归档',
    `outline`       TEXT          DEFAULT NULL COMMENT 'AI 生成的写作提纲（Markdown，可空）',
    `outline_title` VARCHAR(200)  DEFAULT NULL COMMENT 'AI 拟定的文章标题（可空）',
    `article_id`    BIGINT        DEFAULT NULL COMMENT '转为文章后的文章 ID（可空）',
    `create_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_blog_inspiration_user_status` (`user_id`, `status`),
    KEY `idx_blog_inspiration_user_create` (`user_id`, `create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '灵感收集箱表';

DROP TABLE IF EXISTS `sys_daily_digest`;
CREATE TABLE `sys_daily_digest` (
    `id`                   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `digest_date`          DATE         NOT NULL COMMENT '日报日期（唯一）',
    `visit_count`          BIGINT       NOT NULL DEFAULT 0 COMMENT '当日访问量',
    `unique_visitor_count` BIGINT       NOT NULL DEFAULT 0 COMMENT '当日独立访客数（按 IP 去重）',
    `top_articles`         TEXT         COMMENT '热门文章 JSON：[{id,title,viewCount}]',
    `pending_articles`     INT          NOT NULL DEFAULT 0 COMMENT '待审核文章数',
    `pending_comments`     INT          NOT NULL DEFAULT 0 COMMENT '待审核评论数',
    `pending_guestbook`    INT          NOT NULL DEFAULT 0 COMMENT '待审核留言数',
    `pending_questions`    INT          NOT NULL DEFAULT 0 COMMENT '待审核提问数',
    `pending_webmentions`  INT          NOT NULL DEFAULT 0 COMMENT '待验证 Webmention 数',
    `error_count`          INT          NOT NULL DEFAULT 0 COMMENT '近 24 小时异常数（失败登录 + 失败/异常操作日志）',
    `content_html`         MEDIUMTEXT   COMMENT '渲染后的日报正文 HTML',
    `summary`              VARCHAR(500) NOT NULL DEFAULT '' COMMENT '纯文本摘要',
    `sent_email`           TINYINT      NOT NULL DEFAULT 0 COMMENT '邮件是否发送成功：1是 0否',
    `create_time`          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_daily_digest_date` (`digest_date`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '站长日报表';

DROP TABLE IF EXISTS `blog_ap_follower`;
CREATE TABLE `blog_ap_follower` (
    `id`                   BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `actor_id`             VARCHAR(1000) NOT NULL COMMENT '关注者 actor 地址（唯一）',
    `inbox_url`            VARCHAR(1000) DEFAULT NULL COMMENT '关注者收件箱地址',
    `shared_inbox_url`     VARCHAR(1000) DEFAULT NULL COMMENT '关注者所属实例的共享收件箱（优先投递）',
    `username`             VARCHAR(255)  DEFAULT NULL COMMENT '从 actor 地址解析出的用户名',
    `domain`               VARCHAR(255)  DEFAULT NULL COMMENT '从 actor 地址解析出的实例域名',
    `status`               TINYINT       NOT NULL DEFAULT 0 COMMENT '状态：0待确认 1关注中 2已拒绝',
    `follow_activity_json` TEXT          DEFAULT NULL COMMENT '原始 Follow 活动 JSON',
    `create_time`          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_blog_ap_follower_actor_id` (`actor_id`(768)),
    KEY `idx_blog_ap_follower_status` (`status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'ActivityPub 关注者表';

SET FOREIGN_KEY_CHECKS = 1;
