-- ============================================================
-- NOFRAME 初始化数据
-- 默认账号（仅本地开发使用，生产环境必须修改）：
--   admin / admin123                    （管理端超级管理员）
--   admin@noframe.local / admin123     （兼容邮箱登录）
--   demo@noframe.local  / Demo@123456   （普通用户）
--   alice@noframe.local / Demo@123456   （普通用户，聊天演示）
--   bob@noframe.local   / Demo@123456   （普通用户，聊天演示）
-- ============================================================

USE `noframe`;
SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 角色与权限
-- ------------------------------------------------------------
INSERT INTO `sys_role` (`id`, `code`, `name`, `description`) VALUES
    (1, 'USER', '普通用户', '浏览内容、评论、点赞、收藏'),
    (2, 'ADMIN', '管理员', '管理内容、Banner、评论、文件与统计'),
    (3, 'SUPER_ADMIN', '超级管理员', '拥有全部系统权限，可管理管理员账号'),
    (4, 'READONLY', '只读管理员', '仅可查看管理后台，不能修改任何数据');

INSERT INTO `sys_permission` (`id`, `code`, `name`, `description`) VALUES
    (1, 'article:manage', '文章管理', '新增、编辑、删除文章'),
    (2, 'category:manage', '分类管理', '管理内容分类'),
    (3, 'tag:manage', '标签管理', '管理标签'),
    (4, 'project:manage', '作品管理', '管理个人作品'),
    (5, 'lab:manage', '实验室管理', '管理实验室项目'),
    (6, 'note:manage', '笔记管理', '管理知识笔记'),
    (7, 'banner:manage', 'Banner 管理', '管理站点 Banner'),
    (8, 'comment:manage', '评论管理', '审核与管理评论'),
    (9, 'file:manage', '文件管理', '管理 OSS 文件'),
    (10, 'user:manage', '用户管理', '管理用户与角色'),
    (11, 'site:manage', '站点配置', '维护站点配置中心'),
    (12, 'statistics:view', '数据统计', '查看运营数据');

INSERT INTO `sys_role_permission` (`role_id`, `permission_id`)
SELECT 2, id FROM `sys_permission` WHERE id NOT IN (10, 11);
INSERT INTO `sys_role_permission` (`role_id`, `permission_id`)
SELECT 3, id FROM `sys_permission`;

-- ------------------------------------------------------------
-- 用户
-- ------------------------------------------------------------
INSERT INTO `sys_user` (`id`, `username`, `email`, `password`, `nickname`, `avatar`, `bio`, `status`) VALUES
    (1, 'admin', 'admin@noframe.local', '$2a$10$VuUqF01Awl3Krzd2RxeDrO6JmU6XicJQHDkLVKZxDgPG6W5C/00QG', 'NOFRAME 管理员', '', '在代码、设计与创造力之间游走。', 1),
    (2, 'demo', 'demo@noframe.local', '$2a$10$zA3yKxMV6frqALyiuMURw.hU/G/60xltPU.GzRn6Tk3pPHYbqOEyW', '演示用户', '', '这是一位热爱技术的演示用户。', 1),
    (3, 'alice', 'alice@noframe.local', '$2a$10$zA3yKxMV6frqALyiuMURw.hU/G/60xltPU.GzRn6Tk3pPHYbqOEyW', 'Alice', '', '前端与视觉设计爱好者。', 1),
    (4, 'bob', 'bob@noframe.local', '$2a$10$zA3yKxMV6frqALyiuMURw.hU/G/60xltPU.GzRn6Tk3pPHYbqOEyW', 'Bob', '', '后端与基础设施爱好者。', 1);

INSERT INTO `sys_user_role` (`user_id`, `role_id`) VALUES (1, 3), (2, 1), (3, 1), (4, 1);

-- 本地演示好友关系（双向已接受），便于直接体验聊天室
INSERT INTO `sys_user_friend` (`user_id`, `friend_id`, `status`) VALUES
    (2, 3, 1), (3, 2, 1),
    (2, 4, 1), (4, 2, 1),
    (3, 4, 1), (4, 3, 1);

-- ------------------------------------------------------------
-- 站点配置
-- ------------------------------------------------------------
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`) VALUES
    ('basic', 'site_name', 'NOFRAME', 'text', '网站名称', 1),
    ('basic', 'site_subtitle', '个人数字实验室', 'text', '网站副标题', 2),
    ('basic', 'site_logo', '', 'image', '网站 Logo', 3),
    ('basic', 'site_favicon', '', 'image', '网站 Favicon', 4),
    ('basic', 'site_description', '记录代码、设计与创造力的交汇处。NOFRAME 是一个不设边界的个人数字实验室。', 'textarea', '网站描述', 5),
    ('basic', 'site_keywords', 'NOFRAME,个人博客,数字实验室,前端开发,全栈', 'text', '网站关键词', 6),
    ('basic', 'site_domain', 'http://localhost:5173', 'text', '网站域名', 7),
    ('basic', 'default_share_image', '', 'image', '默认分享图片', 8),
    ('basic', 'contact_email', 'hello@noframe.local', 'text', '联系邮箱', 9),
    ('copyright', 'copyright_owner', 'NOFRAME', 'text', '版权主体', 1),
    ('copyright', 'copyright_start_year', '2024', 'number', '版权起始年份', 2),
    ('copyright', 'copyright_display_year', '', 'text', '版权展示年份（留空则使用当前年份）', 3),
    ('copyright', 'copyright_statement', '保留所有权利。', 'text', '版权声明', 4),
    ('copyright', 'powered_by', 'NOFRAME · 个人数字实验室', 'text', 'Powered By 文案', 5),
    ('copyright', 'show_copyright', 'true', 'boolean', '是否展示版权信息', 6),
    ('filing', 'icp_number', '', 'text', 'ICP 备案号', 1),
    ('filing', 'icp_link', 'https://beian.miit.gov.cn/', 'text', 'ICP 备案链接', 2),
    ('filing', 'police_number', '', 'text', '公安备案号', 3),
    ('filing', 'police_link', 'https://www.beian.gov.cn/', 'text', '公安备案链接', 4),
    ('filing', 'show_icp', 'false', 'boolean', '是否展示 ICP 备案', 5),
    ('filing', 'show_police', 'false', 'boolean', '是否展示公安备案', 6),
    ('seo', 'seo_title', 'NOFRAME · 个人数字实验室', 'text', '默认 SEO 标题', 1),
    ('seo', 'seo_description', '记录代码、设计与创造力的交汇处。', 'textarea', '默认 SEO 描述', 2),
    ('seo', 'seo_keywords', 'NOFRAME,个人博客,数字实验室', 'text', '默认 SEO 关键词', 3),
    ('seo', 'seo_share_image', '', 'image', '默认分享图片', 4),
    ('seo', 'robots_txt', 'User-agent: *\nAllow: /\n', 'textarea', 'robots.txt 配置', 5),
    ('seo', 'sitemap_enabled', 'true', 'boolean', '是否启用 Sitemap', 6),
    ('seo', 'google_verification', '', 'text', 'Google Search Console 验证信息', 7),
    ('seo', 'baidu_verification', '', 'text', '百度搜索资源平台验证信息', 8),
    ('other', 'site_announcement', '欢迎来到 NOFRAME —— 在这里，框架被打破，想法被记录。', 'textarea', '网站公告', 1),
    ('other', 'maintenance_mode', 'false', 'boolean', '网站维护状态', 2),
    ('other', 'maintenance_tip', '站点正在维护中，请稍后访问。', 'text', '网站维护提示', 3),
    ('other', 'social_links', '[{"name":"GitHub","url":"https://github.com"},{"name":"X","url":"https://x.com"},{"name":"Email","url":"mailto:hello@noframe.local"}]', 'json', '社交媒体链接（JSON 数组）', 4),
    ('other', 'footer_extra', '', 'textarea', '页脚自定义内容', 5);

-- ------------------------------------------------------------
-- Now 页面（/now）
-- ------------------------------------------------------------
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`) VALUES
    ('now', 'now_content', '## 正在做\n\n- 维护 NOFRAME 个人数字实验室\n- 写笔记、做实验、记录想法\n\n> 这是此刻的状态，而不是一份长期不变的简介。', 'textarea', 'Now 页面内容（Markdown）', 1),
    ('now', 'now_updated_at', '', 'text', 'Now 页面更新时间（例如 2026-12-15，留空则不展示）', 2);

-- ------------------------------------------------------------
-- AI 语义检索与站内 RAG（密钥仅在管理后台填写）
-- ------------------------------------------------------------
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`) VALUES
    ('ai', 'ai_enabled', 'false', 'boolean', '是否启用语义检索与站内 AI 问答', 1),
    ('ai', 'ai_base_url', '', 'text', 'OpenAI 兼容 API Base URL，例如 https://api.siliconflow.cn/v1', 2),
    ('ai', 'ai_api_key', '', 'password', 'Embedding / Chat API Key（已配置时不回显，留空表示不修改；本地 Ollama 可留空）', 3),
    ('ai', 'ai_embedding_model', '', 'text', 'Embedding 模型，例如 BAAI/bge-m3', 4),
    ('ai', 'ai_embedding_dim', '1024', 'number', 'Embedding 维度，必须与模型一致（例如 bge-m3 为 1024）', 5),
    ('ai', 'ai_chat_base_url', '', 'text', '可选：Chat 使用独立 Base URL 时填写，留空则复用 AI Base URL', 6),
    ('ai', 'ai_chat_api_key', '', 'password', '可选：Chat 使用独立 API Key 时填写（已配置时不回显，留空表示不修改）', 7),
    ('ai', 'ai_chat_model', '', 'text', 'Chat 模型，例如 deepseek-ai/DeepSeek-V3 或 qwen-plus', 8),
    ('ai', 'ai_top_k', '5', 'number', 'RAG 检索返回的资料片段数（1-10）', 9),
    ('ai', 'ai_min_score', '0.25', 'number', '向量相似度下限（0-1，低于该值的片段不参与结果）', 10),
    ('ai', 'ai_system_prompt', '', 'textarea', 'AI 问答系统提示词，留空使用内置的站内资料约束提示词', 11);

-- ------------------------------------------------------------
-- 地图配置（聊天位置消息使用百度地图 JS API）
-- ------------------------------------------------------------
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`) VALUES
    ('map', 'baidu_map_ak', '', 'text', '百度地图浏览器端 AK（用于聊天位置消息，需在百度地图开放平台配置 Referer 白名单）', 1);

-- ------------------------------------------------------------
-- 存储配置（OSS 默认启用，凭证不完整时自动回退本地存储）
-- 环境变量可作为回退值；管理后台填写后优先生效
-- ------------------------------------------------------------
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`) VALUES
    ('storage', 'oss_enabled', 'true', 'boolean', '是否启用 OSS（凭证不完整时自动回退本地存储）', 1),
    ('storage', 'oss_endpoint', '', 'text', 'OSS Endpoint，例如 oss-cn-hangzhou.aliyuncs.com', 2),
    ('storage', 'oss_bucket', '', 'text', 'OSS Bucket 名称（公共读）', 3),
    ('storage', 'oss_access_key_id', '', 'text', 'OSS AccessKey ID', 4),
    ('storage', 'oss_access_key_secret', '', 'password', 'OSS AccessKey Secret（已配置时不会回显，留空表示不修改）', 5),
    ('storage', 'oss_public_base_url', '', 'text', 'OSS 固定公开访问域名（可选，默认自动拼接 Bucket 域名）', 6);

-- ------------------------------------------------------------
-- 邮件配置（用于注册 / 登录 / 重置密码验证码）
-- 未在后台填写时回退到环境变量 MAIL_*
-- ------------------------------------------------------------
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`) VALUES
    ('mail', 'mail_enabled', 'false', 'boolean', '是否启用邮件发送', 1),
    ('mail', 'mail_host', '', 'text', 'SMTP 服务器地址，例如 smtp.qq.com', 2),
    ('mail', 'mail_port', '465', 'text', 'SMTP 端口（465 通常为 SSL，587 通常为 STARTTLS）', 3),
    ('mail', 'mail_username', '', 'text', 'SMTP 登录账号 / 授权码账号', 4),
    ('mail', 'mail_password', '', 'password', 'SMTP 密码或授权码（已配置时不会回显，留空表示不修改）', 5),
    ('mail', 'mail_from', '', 'text', '发件人邮箱（支持 显示名 <邮箱> 格式）', 6),
    ('mail', 'mail_ssl', 'true', 'boolean', '是否使用 SSL（关闭则使用 STARTTLS）', 7);
-- ------------------------------------------------------------
-- 告警配置（Prometheus / Alertmanager 告警转发到飞书 / 钉钉）
-- Webhook 地址或密钥留空时回退到环境变量 ALERT_WEBHOOK_*
-- ------------------------------------------------------------
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`) VALUES
    ('alert', 'alert_webhook_enabled', 'false', 'boolean', '是否启用告警转发', 1),
    ('alert', 'alert_webhook_type', 'DINGTALK', 'text', '机器人类型：FEISHU 或 DINGTALK', 2),
    ('alert', 'alert_webhook_url', '', 'password', '机器人 Webhook 地址（已配置时不会回显，留空表示不修改）', 3),
    ('alert', 'alert_webhook_secret', '', 'password', '机器人加签密钥（可选，已配置时不会回显）', 4);
-- ------------------------------------------------------------
-- 安全配置（登录有效期 / 无操作超时）
-- ------------------------------------------------------------
INSERT INTO `sys_site_config` (`config_group`, `config_key`, `config_value`, `config_type`, `description`, `sort`) VALUES
    ('security', 'session_token_timeout_days', '7', 'number', '登录有效期（天，1-3650，修改后新登录生效）', 1),
    ('security', 'session_active_timeout_minutes', '0', 'number', '无操作自动退出（分钟，0 表示不启用；填 30 即 30 分钟无操作退出）', 2);

-- ------------------------------------------------------------
-- Banner
-- ------------------------------------------------------------
INSERT INTO `sys_banner` (`id`, `title`, `subtitle`, `image_url`, `mobile_image_url`, `link_url`, `link_target`, `position`, `start_time`, `end_time`, `sort`, `status`, `click_count`) VALUES
    (1, 'FRAME / BREAK', '打破框架的个人数字实验室', 'https://images.unsplash.com/photo-1518770660439-4636190af475?w=1920&q=80', 'https://images.unsplash.com/photo-1518770660439-4636190af475?w=800&q=80', '/journal', '_self', 'home', NULL, NULL, 1, 1, 0),
    (2, '代码 · 设计 · 实验', '在秩序与混沌之间构建数字世界', 'https://images.unsplash.com/photo-1550745165-9bc0b252726f?w=1920&q=80', 'https://images.unsplash.com/photo-1550745165-9bc0b252726f?w=800&q=80', '/works', '_self', 'home', NULL, NULL, 2, 1, 0);

-- ------------------------------------------------------------
-- 前台导航菜单
-- ------------------------------------------------------------
INSERT INTO `sys_nav_menu` (`label`, `path`, `icon`, `group_name`, `sort`, `status`) VALUES
    ('文章', '/journal', 'carbon:book', 'main', 1, 1),
    ('作品', '/works', 'carbon:portfolio', 'main', 2, 1),
    ('实验室', '/lab', 'carbon:chemistry', 'main', 3, 1),
    ('笔记', '/notes', 'carbon:notebook', 'main', 4, 1),
    ('创作中心', '/studio', 'carbon:pen', 'main', 5, 1),
    ('关于', '/about', 'carbon:user', 'main', 6, 1),
    ('专栏', '/series', 'carbon:catalog', 'explore', 7, 1),
    ('相册', '/gallery', 'carbon:image', 'explore', 8, 1),
    ('留言板', '/guestbook', 'carbon:message-queue', 'explore', 9, 1),
    ('友链', '/links', 'carbon:link', 'explore', 10, 1),
    ('归档', '/archive', 'carbon:archive', 'explore', 11, 1),
    ('提问箱', '/questions', 'carbon:help', 'explore', 12, 1),
    ('代码片段', '/snippets', 'carbon:code', 'explore', 13, 1);

-- ------------------------------------------------------------
-- 管理端（后台）菜单，与前台导航完全独立
-- ------------------------------------------------------------
INSERT INTO `sys_admin_menu` (`id`, `parent_id`, `label`, `route_name`, `icon`, `sort`, `status`) VALUES
    (1, NULL, '仪表盘', 'dashboard', 'carbon:dashboard', 1, 1),
    (2, NULL, '内容管理', NULL, 'carbon:document', 2, 1),
    (3, NULL, '运营管理', NULL, 'carbon:bullhorn', 3, 1),
    (4, NULL, '用户管理', 'users', 'carbon:user-multiple', 4, 1),
    (5, NULL, '头像审核', 'avatar-reviews', 'carbon:user-avatar', 5, 1),
    (6, NULL, '文件管理', 'files', 'carbon:folder', 6, 1),
    (7, NULL, '系统设置', NULL, 'carbon:settings', 7, 1),
    (8, 2, '文章管理', 'articles', 'carbon:blog', 1, 1),
    (9, 2, '文章审核', 'article-reviews', 'carbon:document-tasks', 2, 1),
    (10, 2, '分类管理', 'categories', 'carbon:category', 3, 1),
    (11, 2, '标签管理', 'tags', 'carbon:tag', 4, 1),
    (12, 2, '作品管理', 'projects', 'carbon:portfolio', 5, 1),
    (13, 2, '实验室管理', 'labs', 'carbon:chemistry', 6, 1),
    (14, 2, '笔记管理', 'notes', 'carbon:notebook', 7, 1),
    (15, 3, 'Banner 管理', 'banners', 'carbon:image', 1, 1),
    (16, 3, '评论管理', 'comments', 'carbon:chat', 2, 1),
    (17, 3, '通知管理', 'notices', 'carbon:notification', 3, 1),
    (18, 7, '前台导航', 'nav-menus', 'carbon:menu', 1, 1),
    (19, 7, '后台菜单', 'admin-menus', 'carbon:grid', 2, 1),
    (20, 7, '站点配置', 'site-config', 'carbon:settings-adjust', 3, 1),
    (21, 7, '系统日志', 'logs', 'carbon:list', 4, 1),
    (22, 7, '数据备份', 'backup', 'carbon:data-base', 5, 1),
    (23, 7, 'Agent 审计', 'agent-audits', 'carbon:bot', 6, 1),
    (24, 3, '留言板', 'guestbook', 'carbon:forum', 4, 1),
    (25, 2, '专栏管理', 'series', 'carbon:catalog', 8, 1),
    (26, 2, '相册管理', 'albums', 'carbon:image', 9, 1),
    (27, 3, '友链管理', 'friend-links', 'carbon:link', 5, 1),
    (28, 3, '提问箱', 'questions', 'carbon:help', 6, 1),
    (29, 2, '代码片段', 'snippets', 'carbon:code', 10, 1),
    (30, 3, 'Webmention', 'webmentions', 'carbon:network-4', 7, 1);

-- ------------------------------------------------------------
-- 定时任务（默认关闭，后台「数据备份」页可开启每日自动备份）
-- ------------------------------------------------------------
INSERT INTO `sys_scheduled_task` (`name`, `task_type`, `cron_expression`, `retention_days`, `status`) VALUES
    ('每日数据库备份', 'BACKUP', '0 0 3 * * ?', 7, 0);

-- ------------------------------------------------------------
-- 分类与标签
-- ------------------------------------------------------------
INSERT INTO `blog_category` (`id`, `name`, `slug`, `description`, `type`, `sort`, `status`) VALUES
    (1, '技术', 'tech', '代码、架构与工程实践', 'ARTICLE', 1, 1),
    (2, '设计', 'design', '视觉、交互与设计思考', 'ARTICLE', 2, 1),
    (3, '随笔', 'essay', '记录思考与生活', 'ARTICLE', 3, 1),
    (4, '学习笔记', 'study-note', '开发过程中的知识沉淀', 'NOTE', 1, 1);

INSERT INTO `blog_tag` (`id`, `name`, `slug`) VALUES
    (1, 'Vue', 'vue'),
    (2, 'Spring Boot', 'spring-boot'),
    (3, 'TypeScript', 'typescript'),
    (4, '设计', 'design'),
    (5, '随笔', 'essay'),
    (6, 'MySQL', 'mysql'),
    (7, 'Redis', 'redis'),
    (8, 'ECharts', 'echarts');

-- ------------------------------------------------------------
-- 文章
-- ------------------------------------------------------------
INSERT INTO `blog_article` (`id`, `title`, `subtitle`, `slug`, `cover`, `summary`, `content`, `category_id`, `author_id`, `status`, `is_top`, `is_recommend`, `view_count`, `like_count`, `favorite_count`, `comment_count`, `seo_title`, `seo_description`, `seo_keywords`, `publish_time`, `create_time`, `update_time`) VALUES
(1, '用 Vue 3 与 VueBits 打造会呼吸的首页', '当动画成为叙事的一部分', 'breathing-homepage-vue-bits',
 'https://images.unsplash.com/photo-1550745165-9bc0b252726f?w=1200&q=80',
 '首页不应该是卡片的堆叠，而应该像一次呼吸。这篇文章记录 NOFRAME 首页的视觉构建过程。',
 '## 为什么要做会呼吸的首页\n\n传统的博客首页往往是「文章列表 + 侧边栏」的模板化结构。NOFRAME 想尝试另一种可能：让首页本身成为一件作品。\n\n> 设计不是装饰，而是信息与情绪的组织方式。\n\n## 技术选型\n\n- Vue 3 + TypeScript 提供可靠的组件基础\n- VueBits 提供粒子、极光等动态视觉组件\n- GSAP 负责复杂动画时间轴\n\n```ts\nimport { onMounted, ref } from ''vue''\n\nconst intensity = ref(0.6)\n\nonMounted(() => {\n  // 根据设备的性能动态调节动画强度\n  const reduceMotion = window.matchMedia(''(prefers-reduced-motion: reduce)'').matches\n  intensity.value = reduceMotion ? 0 : 0.6\n})\n```\n\n## 移动端降级\n\n动画必须尊重 `prefers-reduced-motion`，并在低性能设备上自动降低粒子数量。视觉冲击力不能以牺牲可用性为代价。\n\n## 小结\n\n让技术服务于表达，而不是让表达迁就技术。',
 1, 1, 1, 1, 1, 1280, 42, 18, 3, '用 Vue 3 与 VueBits 打造会呼吸的首页 · NOFRAME', '记录 NOFRAME 首页的视觉构建过程：VueBits 动画、非对称布局与移动端降级。', 'Vue 3,VueBits,首页设计,动画', NOW() - INTERVAL 12 DAY, NOW() - INTERVAL 12 DAY, NOW() - INTERVAL 2 DAY),
(2, 'Spring Boot 3 与 Sa-Token 的权限设计实践', '从登录态到细粒度权限', 'spring-boot3-satoken-auth',
 'https://images.unsplash.com/photo-1555066931-4365d14bab8c?w=1200&q=80',
 '如何在一套前后端分离系统中建立清晰、可维护的认证与权限体系。',
 '## 认证与授权是两件事\n\n认证解决「你是谁」，授权解决「你能做什么」。很多项目把两者混在一起，最终难以维护。\n\n## Sa-Token 的核心概念\n\n| 概念 | 说明 |\n| --- | --- |\n| Token | 登录凭证 |\n| Session | 登录态数据 |\n| Role | 角色 |\n| Permission | 权限点 |\n\n```java\n@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN"}, mode = SaMode.OR)\n@RestController\n@RequestMapping("/api/v1/admin")\npublic class AdminController {\n    // ...\n}\n```\n\n## 服务端校验不可省略\n\n前端隐藏菜单只是体验优化，真正的权限边界必须在服务端。\n\n## 登录日志\n\n记录登录 IP、设备与结果，为安全审计提供依据。',
 1, 1, 1, 0, 1, 960, 31, 12, 2, 'Spring Boot 3 与 Sa-Token 的权限设计实践 · NOFRAME', '前后端分离系统中的认证与权限体系设计实践。', 'Spring Boot 3,Sa-Token,权限设计', NOW() - INTERVAL 20 DAY, NOW() - INTERVAL 20 DAY, NOW() - INTERVAL 5 DAY),
(3, '非对称布局：让个人网站摆脱模板感', '网格之外还有空间', 'asymmetric-layout-design',
 'https://images.unsplash.com/photo-1558655146-9f40138edfeb?w=1200&q=80',
 '对称带来秩序，非对称产生张力。聊聊如何用非对称网格构建有记忆点的页面。',
 '## 模板感的来源\n\n当所有元素都遵循同样的圆角、间距和卡片样式时，页面会变得可预测。可预测意味着安全，也意味着平庸。\n\n## 建立视觉层级\n\n1. 用尺寸制造焦点\n2. 用留白制造呼吸\n3. 用错位制造节奏\n\n## 非对称网格\n\nCSS Grid 让非对称布局变得简单：\n\n```css\n.hero {\n  display: grid;\n  grid-template-columns: minmax(0, 1.2fr) minmax(0, 0.8fr);\n  gap: clamp(24px, 6vw, 96px);\n}\n\n@media (max-width: 768px) {\n  .hero { grid-template-columns: 1fr; }\n}\n```\n\n## 克制\n\n非对称不是混乱。每一个偏离都需要理由。',
 2, 1, 1, 0, 1, 820, 25, 9, 1, '非对称布局：让个人网站摆脱模板感 · NOFRAME', '用非对称网格和视觉层级构建有记忆点的个人网站。', '非对称布局,CSS Grid,网页设计', NOW() - INTERVAL 26 DAY, NOW() - INTERVAL 26 DAY, NOW() - INTERVAL 10 DAY),
(4, '从零搭建个人数字实验室', '为什么博客远远不够', 'build-your-digital-lab',
 'https://images.unsplash.com/photo-1498050108023-c5249f4df085?w=1200&q=80',
 '博客只是起点。作品、实验、笔记与个人介绍共同构成了一个人的数字镜像。',
 '## 博客之外\n\n一个人在网上留下的痕迹，不止于文章。项目、实验、笔记，甚至是那些失败的尝试，都值得被记录。\n\n## NOFRAME 的模块\n\n- **Journal**：技术与思考\n- **Works**：作品与项目\n- **Lab**：实验与 Demo\n- **Notes**：知识沉淀\n\n## 长期主义\n\n好的个人站点应该可以持续维护十年，而不是三个月后变成荒草地。\n\n## 开始\n\n从最小的可用版本开始，然后持续生长。',
 3, 1, 1, 0, 0, 680, 18, 7, 0, '从零搭建个人数字实验室 · NOFRAME', '博客只是起点，作品、实验与笔记共同构成个人数字镜像。', '个人网站,数字实验室,长期主义', NOW() - INTERVAL 32 DAY, NOW() - INTERVAL 32 DAY, NOW() - INTERVAL 15 DAY),
(5, 'MyBatis-Plus 时间字段自动填充的最佳实践', '让 create_time 与 update_time 不再遗漏', 'mybatis-plus-time-fill',
 'https://images.unsplash.com/photo-1544383835-bda2bc66a55d?w=1200&q=80',
 '统一时间字段是数据库规范化的第一步，自动填充让规范真正落地。',
 '## 统一字段规范\n\n所有表使用 `create_time` 和 `update_time`，避免出现 `created_at`、`createTime` 等五花八门的写法。\n\n## 实现自动填充\n\n```java\n@Component\npublic class MyMetaObjectHandler implements MetaObjectHandler {\n    @Override\n    public void insertFill(MetaObject metaObject) {\n        LocalDateTime now = LocalDateTime.now();\n        strictInsertFill(metaObject, "createTime", LocalDateTime.class, now);\n        strictInsertFill(metaObject, "updateTime", LocalDateTime.class, now);\n    }\n}\n```\n\n## 数据库默认值也要保留\n\n应用层填充 + 数据库默认值，双保险。这样即使有人直接执行 SQL，也不会产生脏数据。',
 1, 1, 1, 0, 0, 540, 15, 6, 0, 'MyBatis-Plus 时间字段自动填充的最佳实践 · NOFRAME', '统一 create_time / update_time 并使用 MyBatis-Plus 自动填充。', 'MyBatis-Plus,时间字段,Java', NOW() - INTERVAL 40 DAY, NOW() - INTERVAL 40 DAY, NOW() - INTERVAL 20 DAY),
(6, 'TypeScript 类型体操入门笔记', '从 typeof 到条件类型', 'typescript-type-gymnastics',
 'https://images.unsplash.com/photo-1587620962725-abab7fe55159?w=1200&q=80',
 '类型不只是约束，也是文档和设计工具。记录一次 TypeScript 类型系统的学习。',
 '## 基础工具类型\n\n- `Partial<T>`：所有属性可选\n- `Pick<T, K>`：挑选属性\n- `Omit<T, K>`：排除属性\n- `Record<K, V>`：构造映射\n\n## 条件类型\n\n```ts\ntype IsString<T> = T extends string ? true : false\n```\n\n## 模板字面量类型\n\n```ts\ntype EventName = `on${Capitalize<string>}`\n```\n\n## 实践建议\n\n类型体操要适度。类型的目的是让代码更清晰，而不是炫技。',
 4, 1, 1, 0, 0, 420, 12, 5, 0, 'TypeScript 类型体操入门笔记 · NOFRAME', 'TypeScript 工具类型与条件类型学习笔记。', 'TypeScript,类型系统,笔记', NOW() - INTERVAL 45 DAY, NOW() - INTERVAL 45 DAY, NOW() - INTERVAL 25 DAY);

INSERT INTO `blog_article_tag` (`article_id`, `tag_id`) VALUES
    (1, 1), (1, 3), (2, 2), (2, 6), (3, 4), (4, 5), (5, 2), (5, 6), (6, 3);

-- ------------------------------------------------------------
-- 作品
-- ------------------------------------------------------------
INSERT INTO `blog_project` (`id`, `title`, `slug`, `summary`, `cover`, `content`, `tech_stack`, `github_url`, `demo_url`, `status`, `is_featured`, `sort`, `view_count`) VALUES
(1, 'NOFRAME 个人数字实验室', 'noframe', '一套可长期维护的个人数字内容平台，包含博客前台、管理后台与完整后端服务。', 'https://images.unsplash.com/photo-1461749280684-dccba630e2f6?w=1200&q=80',
 '## 项目简介\n\nNOFRAME 是一个面向个人开发者的数字内容平台，提供文章、作品、实验室、笔记与互动能力。\n\n## 技术栈\n\n- 前台：Vue 3 + VueBits + shadcn-vue + Tailwind CSS\n- 后台：Vue 3 + Naive UI + ECharts\n- 后端：Spring Boot 3 + MyBatis-Plus + MySQL + Redis\n\n## 设计目标\n\n不采用传统模板化博客设计，强调实验性、非对称与创意型视觉表达。',
 'Vue 3,Spring Boot 3,MySQL,Redis,TypeScript', 'https://github.com/yaoqianxu-ll/noframe', '', 1, 1, 1, 320),
(2, 'OSS 直传文件中心', 'oss-upload-center', '基于阿里云 OSS 的前端直传文件管理方案，支持上传凭证、文件记录与引用检查。', 'https://images.unsplash.com/photo-1544197150-b99a580bb7a8?w=1200&q=80',
 '## 背景\n\n传统后台上传会把文件流量压到应用服务器上。前端直传 OSS 可以显著降低服务器带宽压力。\n\n## 核心流程\n\n1. 前端请求上传凭证\n2. 后端校验身份并签名\n3. 前端直接上传 OSS\n4. 前端回传文件记录\n5. 后端保存并返回固定 URL',
 'Spring Boot,Aliyun OSS,Vue 3', '', '', 1, 1, 2, 210),
(3, '可视化数据面板', 'data-dashboard', '基于 ECharts 的运营数据可视化面板，展示访问趋势、内容与用户增长。', 'https://images.unsplash.com/photo-1551288049-bebda4e38f71?w=1200&q=80',
 '## 功能\n\n- 访问趋势折线图\n- 内容分布饼图\n- 用户增长柱状图\n- 热门文章排行\n\n## 设计\n\n深色主题，强调数据本身，弱化装饰元素。',
 'Vue 3,ECharts,TypeScript', '', '', 1, 1, 3, 160);

INSERT INTO `blog_project_tag` (`project_id`, `tag_id`) VALUES (1, 1), (1, 2), (1, 3), (2, 2), (3, 1), (3, 8);

-- ------------------------------------------------------------
-- 实验室
-- ------------------------------------------------------------
INSERT INTO `blog_lab` (`id`, `title`, `slug`, `summary`, `cover`, `content`, `category`, `tech_stack`, `demo_url`, `status`, `sort`, `view_count`) VALUES
(1, '粒子文字实验', 'particle-text', '用粒子系统将文字解构为可交互的光点，鼠标移动时产生排斥效果。', 'https://images.unsplash.com/photo-1504384308090-c894fdcc538d?w=1200&q=80',
 '## 实验说明\n\n将文本绘制到离屏 Canvas，读取像素点生成粒子，再用物理模拟让粒子回归与散开。\n\n## 技术要点\n\n- Canvas 2D\n- 粒子池复用\n- requestAnimationFrame 时间步进\n- 移动端性能降级',
 'Canvas 动画', 'Canvas,TypeScript', '', 1, 1, 180),
(2, '流体渐变背景', 'fluid-gradient', '基于 WebGL 的流体渐变背景实验，颜色随滚动与鼠标缓慢流动。', 'https://images.unsplash.com/photo-1557682250-33bd709cbe85?w=1200&q=80',
 '## 实验说明\n\n使用简化版流体噪声算法生成动态渐变，在低性能设备上回退为静态 CSS 渐变。\n\n## 技术要点\n\n- WebGL Shader\n- 噪声函数\n- 性能检测与降级',
 'WebGL', 'WebGL,GLSL', '', 1, 2, 140),
(3, '声音可视化实验', 'audio-visualizer', '使用 Web Audio API 与 Canvas 将声音频谱转化为动态几何图形。', 'https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=1200&q=80',
 '## 实验说明\n\n通过 Web Audio API 获取实时频谱数据，映射到环形几何体的半径与颜色，形成随音乐呼吸的视觉效果。\n\n## 技术要点\n\n- Web Audio API\n- Canvas 2D\n- 频谱映射\n- 低性能降级',
 'Audio', 'Web Audio,Canvas,TypeScript', '', 1, 3, 110);

-- ------------------------------------------------------------
-- 笔记
-- ------------------------------------------------------------
INSERT INTO `blog_note` (`id`, `title`, `slug`, `summary`, `content`, `category_id`, `status`, `view_count`, `publish_time`) VALUES
(1, 'Java 17 新特性速记', 'java17-notes', 'record、sealed class、模式匹配与文本块速记。',
 '## Records\n\n```java\npublic record Point(int x, int y) {}\n```\n\n## Sealed Classes\n\n```java\npublic sealed interface Shape permits Circle, Square {}\n```\n\n## 文本块\n\n```java\nString json = """\n    {"name": "noframe"}\n    """;\n```',
 4, 1, 260, NOW() - INTERVAL 8 DAY),
(2, 'CSS Grid 布局笔记', 'css-grid-notes', 'Grid 常用布局模式与响应式技巧汇总。',
 '## 基础\n\n```css\n.grid {\n  display: grid;\n  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));\n  gap: 24px;\n}\n```\n\n## 命名区域\n\n```css\n.layout {\n  grid-template-areas:\n    "header header"\n    "main aside"\n    "footer footer";\n}\n```',
 4, 1, 190, NOW() - INTERVAL 16 DAY),
(3, 'Redis 缓存穿透与击穿', 'redis-cache-notes', '缓存穿透、击穿、雪崩的区别与应对策略。',
 '## 缓存穿透\n\n查询不存在的数据，缓存与数据库都没有。解决：空值缓存、布隆过滤器。\n\n## 缓存击穿\n\n热点 Key 过期瞬间大量请求打到数据库。解决：互斥锁、逻辑过期。\n\n## 缓存雪崩\n\n大量 Key 同时过期。解决：过期时间加随机值、多级缓存。',
 4, 1, 310, NOW() - INTERVAL 24 DAY);

INSERT INTO `blog_note_tag` (`note_id`, `tag_id`) VALUES (1, 2), (2, 4), (3, 7);

-- ------------------------------------------------------------
-- 评论（与文章 comment_count 保持一致）
-- ------------------------------------------------------------
INSERT INTO `blog_comment` (`id`, `article_id`, `user_id`, `parent_id`, `root_id`, `content`, `status`) VALUES
    (1, 1, 2, 0, 0, '首页的动画很有呼吸感，粒子背景在移动端也很克制。', 1),
    (2, 1, 1, 1, 1, '谢谢，后续会继续打磨滚动叙事的细节。', 1),
    (3, 1, 2, 0, 0, '期待看到更多实验室的 Demo！', 1),
    (4, 2, 2, 0, 0, 'Sa-Token 的角色校验确实比只在前端隐藏菜单靠谱。', 1),
    (5, 2, 1, 4, 4, '服务端权限边界是不可省略的底线。', 1),
    (6, 3, 2, 0, 0, '非对称布局那段 CSS Grid 的例子很实用。', 1);
