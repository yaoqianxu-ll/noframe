-- 站长日报：每日访问量、热门文章、待审内容与异常数汇总，支持邮件与站内通知。
CREATE TABLE IF NOT EXISTS `sys_daily_digest` (
    `id`                   BIGINT    NOT NULL AUTO_INCREMENT COMMENT '主键',
    `digest_date`          DATE      NOT NULL COMMENT '日报日期（唯一）',
    `visit_count`          BIGINT    NOT NULL DEFAULT 0 COMMENT '当日访问量',
    `unique_visitor_count` BIGINT    NOT NULL DEFAULT 0 COMMENT '当日独立访客数（按 IP 去重）',
    `top_articles`         TEXT      COMMENT '热门文章 JSON：[{id,title,viewCount}]',
    `pending_articles`     INT       NOT NULL DEFAULT 0 COMMENT '待审核文章数',
    `pending_comments`     INT       NOT NULL DEFAULT 0 COMMENT '待审核评论数',
    `pending_guestbook`    INT       NOT NULL DEFAULT 0 COMMENT '待审核留言数',
    `pending_questions`    INT       NOT NULL DEFAULT 0 COMMENT '待审核提问数',
    `pending_webmentions`  INT       NOT NULL DEFAULT 0 COMMENT '待验证 Webmention 数',
    `error_count`          INT       NOT NULL DEFAULT 0 COMMENT '近 24 小时异常数（失败登录 + 失败/异常操作日志）',
    `content_html`         MEDIUMTEXT COMMENT '渲染后的日报正文 HTML',
    `summary`              VARCHAR(500) NOT NULL DEFAULT '' COMMENT '纯文本摘要',
    `sent_email`           TINYINT   NOT NULL DEFAULT 0 COMMENT '邮件是否发送成功：1是 0否',
    `create_time`          DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`          DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_daily_digest_date` (`digest_date`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '站长日报表';

-- 站长日报调度配置（幂等写入 sys_site_config）。
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'digest', 'digest_enabled', 'true', 'boolean', '是否启用站长日报（每日定时生成并发通知 / 邮件）', 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'digest_enabled');

INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`)
SELECT 'digest', 'digest_time', '09:00', 'text', '站长日报每日生成时间（HH:mm，服务端时区）', 2
WHERE NOT EXISTS (SELECT 1 FROM `sys_site_config` WHERE `config_key` = 'digest_time');

-- 后台「系统设置」下新增「站长日报」入口（幂等，兼容自定义菜单排序）。
INSERT INTO `sys_admin_menu` (`parent_id`, `label`, `route_name`, `icon`, `sort`, `status`)
SELECT parent.`id`, '站长日报', 'daily-digest', 'carbon:report', 7, 1
FROM `sys_admin_menu` parent
WHERE parent.`label` = '系统设置'
  AND parent.`parent_id` IS NULL
  AND NOT EXISTS (
      SELECT 1 FROM `sys_admin_menu` existing WHERE existing.`route_name` = 'daily-digest'
  )
ORDER BY parent.`id`
LIMIT 1;
