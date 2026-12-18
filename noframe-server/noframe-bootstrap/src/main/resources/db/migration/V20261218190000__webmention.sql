-- Webmention（IndieWeb）：接收外部站点对文章的提及 / 回复，验证后展示；文章发布时向外站链接发现并发送 Webmention。
CREATE TABLE IF NOT EXISTS `blog_webmention` (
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

-- 后台「运营管理」下新增「Webmention」入口（幂等，兼容自定义菜单排序）。
INSERT INTO `sys_admin_menu` (`parent_id`, `label`, `route_name`, `icon`, `sort`, `status`)
SELECT parent.`id`, 'Webmention', 'webmentions', 'carbon:network-4', 7, 1
FROM `sys_admin_menu` parent
WHERE parent.`label` = '运营管理'
  AND parent.`parent_id` IS NULL
  AND NOT EXISTS (
      SELECT 1 FROM `sys_admin_menu` existing WHERE existing.`route_name` = 'webmentions'
  )
ORDER BY parent.`id`
LIMIT 1;
