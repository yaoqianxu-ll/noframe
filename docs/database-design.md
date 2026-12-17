# NOFRAME 数据库设计

## 1. 基本规范

- 数据库：`noframe`
- 字符集：`utf8mb4`
- 排序规则：`utf8mb4_0900_ai_ci`
- 所有表必须包含：
  ```sql
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
  ```
- Java 实体统一继承 `BaseEntity`，使用 `LocalDateTime` + MyBatis-Plus 自动填充。
- 初始化脚本：
  - `database/schema.sql`：建库建表
  - `database/init-data.sql`：角色、权限、默认账号、站点配置、Banner、示例内容与评论

## 2. 表清单

### 用户与权限

| 表 | 说明 | 关键索引 |
| --- | --- | --- |
| `sys_user` | 用户（`avatar` 为已通过头像，`pending_avatar` / `avatar_review_status` / `avatar_submit_time` 记录待审核头像） | `uk_sys_user_email` |
| `sys_role` | 角色（USER / ADMIN / SUPER_ADMIN） | `uk_sys_role_code` |
| `sys_permission` | 权限点 | `uk_sys_permission_code` |
| `sys_user_role` | 用户-角色 | `uk_sys_user_role(user_id, role_id)` |
| `sys_role_permission` | 角色-权限 | `uk_sys_role_permission(role_id, permission_id)` |
| `sys_login_log` | 登录日志（含设备类型、系统版本、浏览器） | `idx_user_id`、`idx_email`、`idx_create_time` |
| `sys_login_device` | 登录设备 / 会话（Token 哈希、设备信息、在线状态、剩余有效期） | `uk_token_hash`、`idx_user_id, login_time` |
| `sys_operation_log` | 操作日志 | `idx_user_id`、`idx_create_time` |
| `sys_email_code` | 邮箱验证码记录（哈希） | `idx_email_scene`、`idx_expires_time` |

### 站点与文件

| 表 | 说明 | 关键索引 |
| --- | --- | --- |
| `sys_site_config` | 配置中心（basic/copyright/filing/seo/other） | `uk_sys_site_config_key`、`idx_group` |
| `sys_nav_menu` | 前台导航菜单（名称、地址、图标、排序、显隐） | `idx_status_sort` |
| `sys_admin_menu` | 管理端（后台）菜单（分组、路由、图标、排序、显隐） | `uk_route_name`、`idx_parent_sort` |
| `sys_scheduled_task` | 定时任务（每日数据库备份计划、执行结果与下次执行时间） | `idx_status_next` |
| `sys_banner` | Banner 运营位 | `idx_position_status_sort` |
| `sys_file` | OSS / 本地文件记录 | `uk_object_key`、`idx_category`、`idx_business` |

### 内容

| 表 | 说明 | 关键索引 |
| --- | --- | --- |
| `blog_article` | 文章（含 `review_status` 审核状态） | `uk_slug`、`idx_status_publish_time`、`idx_category_id`、`idx_author_id`、`idx_review_status` |
| `blog_article_collaborator` | 文章协作者（OWNER / EDITOR） | `uk(article_id, user_id)`、`idx_user_id` |
| `blog_article_invite` | 文章协作 6 位邀请码 | `uk_code`、`idx_article_id, status` |
| `blog_category` | 文章 / 笔记分类（`type` 区分） | `uk_slug`、`idx_type` |
| `blog_tag` | 标签 | `uk_slug` |
| `blog_article_tag` | 文章-标签 | `uk(article_id, tag_id)` |
| `blog_project` | 作品 | `uk_slug`、`idx_status_sort` |
| `blog_project_tag` | 作品-标签 | `uk(project_id, tag_id)` |
| `blog_lab` | 实验室项目（`runtime`：EXTERNAL / HTML / WASM；`demo_config` 存沙箱代码、依赖、参数与超时） | `uk_slug`、`idx_status_sort` |
| `blog_note` | 笔记 | `uk_slug`、`idx_status_publish_time`、`idx_category_id` |
| `blog_note_tag` | 笔记-标签 | `uk(note_id, tag_id)` |
| `blog_note_link` | 笔记双向链接（`[[目标]]` 引用） | `idx_source`、`idx_target`、`idx_raw_target` |

### AI 与 Agent

| 表 | 说明 | 关键索引 |
| --- | --- | --- |
| `ai_conversation` | 站内 AI 会话 | `idx_user_id, last_message_at` |
| `ai_message` | 会话消息（引用溯源随消息持久化） | `idx_conversation_id, id` |
| `ai_memory` | 访客长期记忆（PREFERENCE / AGREEMENT / FACT） | `idx_user_id, enabled` |
| `ai_agent_run` | 写作 / 整理 Agent 运行（`status=RUNNING/PREVIEW/CONFIRMED/...`，`source_mode=FREE/SITE`） | `idx_user_id, create_time`、`idx_user_id, status` |
| `ai_agent_step` | Agent 工具调用与预览步骤（参数 / 结果 / 状态） | `idx_run_id, seq` |
| `ai_agent_audit` | 作者确认后的写操作审计（变更前后 JSON、IP、成败） | `idx_run_id`、`idx_user_id, create_time` |

### 好友、聊天与通知

| 表 | 说明 | 关键索引 |
| --- | --- | --- |
| `sys_user_friend` | 好友关系（0 待接受 / 1 已接受 / 2 已拒绝） | `uk(user_id, friend_id)`、`idx_user_status` |
| `chat_room` | 聊天室（GROUP / PRIVATE） | `idx_last_message_time`、`idx_owner_id` |
| `chat_room_member` | 成员、角色、最后已读消息游标 | `uk(room_id, user_id)`、`idx_user_status` |
| `chat_message` | 消息（TEXT / IMAGE / ARTICLE / VOICE / VIDEO / LOCATION / SYSTEM），`extra` 存富媒体元数据，`client_msg_id` 幂等 | `uk_client_msg_id`、`idx_room_id, id` |
| `sys_notice` | 管理端通知 / 公告 | `idx_status, publish_time` |
| `sys_notification` | 用户通知（审核、协作、入群邀请、公告） | `idx_user_id, read_status, id`、`idx_biz_type, biz_id` |
| `sys_user_webhook` | 用户文章推送 Webhook（飞书 / 钉钉） | `uk_user_id` |

### 互动与统计

| 表 | 说明 | 关键索引 |
| --- | --- | --- |
| `blog_comment` | 评论 / 回复（`root_id` 聚合同一楼层） | `idx_article_status`、`idx_user_id`、`idx_root_id` |
| `blog_like` | 点赞 | `uk(user_id, article_id)` |
| `blog_favorite` | 收藏 | `uk(user_id, article_id)` |
| `blog_visit_log` | 访问日志 | `idx_create_time`、`idx_page_type`、`idx_article_id` |

## 3. 关键设计说明

- **文章状态**：`0 草稿 / 1 已发布 / 2 已下线`；`review_status`：`0 未提交 / 1 待审核 / 2 已通过 / 3 已拒绝`。前台只读取 `status=1 AND review_status=2`。
- **协作邀请码**：6 位数字，7 天有效，最多 20 次；Redis 缓存 code → articleId，数据库为最终事实。
- **已读回执**：`chat_room_member.last_read_message_id` 是每个成员的消息游标，「谁读了消息 X」= 游标 ≥ X 的其他成员。
- **评论状态**：`0 待审核 / 1 已通过 / 2 已拒绝`。文章 `comment_count` 只在评论通过/拒绝/删除时调整。
- **点赞/收藏**：唯一键保证幂等；文章计数使用 `GREATEST(x + delta, 0)` 防止负数。
- **浏览量**：文章/作品/实验室/笔记详情读取时自增，使用原生 SQL 避免刷新 `update_time`。
- **分类类型**：文章与笔记共用 `blog_category`，通过 `type=ARTICLE|NOTE` 区分，写入时校验。
- **文件引用检查**：删除文件前检查文章正文/封面、作品、实验室、笔记、Banner、站点配置、用户头像。
- **验证码**：Redis 保存明文验证码用于比对（短期 TTL），数据库只保存 SHA-256 哈希用于审计。
- **Agent 写边界**：工具阶段只执行只读查询并生成 `preview_json`；确认时才由服务层落库，写前用内容哈希检测并发修改。普通作者只能写作 / 整理自己的草稿；笔记整理与合并仅管理员可用。
- **Agent 审计**：`ai_agent_step` 记录每次工具调用的参数与结果，`ai_agent_audit` 用独立事务记录每次确认落库的变更前后内容与成败，落库失败也保留审计。

## 4. 默认数据

| 端 | 用户名 | 邮箱 | 密码 | 角色 |
| --- | --- | --- | --- | --- |
| 管理后台 | `admin` | `admin@noframe.local` | `admin123` | SUPER_ADMIN |
| 博客前台 | `demo` | `demo@noframe.local` | `Demo@123456` | USER |
| 博客前台 | `alice` | `alice@noframe.local` | `Demo@123456` | USER（聊天演示） |
| 博客前台 | `bob` | `bob@noframe.local` | `Demo@123456` | USER（聊天演示） |

全站使用 `sys_user.username` 作为登录用户名（注册必填，唯一）；密码登录同时支持邮箱或用户名，验证码登录仍使用邮箱。用户名可在个人中心通过邮箱验证码修改。

> 生产环境首次部署后必须立即修改默认账号密码。

## 5. 迁移与备份

- 后续变更放入 `database/migration/`，按日期命名，例如 `20261210_add_xxx.sql`。
- 迁移脚本必须包含 `SET NAMES utf8mb4;`，避免中文注释或数据被按 latin1 写入造成乱码。
- 社交与实时能力迁移：`database/migration/20261211_social_realtime.sql`、`database/migration/20261212_chat_private_key.sql`。
- 数据备份菜单迁移：`database/migration/20261213_backup_menu.sql`（含连接字符集修复）。
- 定时备份任务迁移：`database/migration/20261213_scheduled_task.sql`。
- 历史注释乱码修复：`database/migration/20261213_fix_comment_charset.sql`。
- 备份脚本：`deploy/backup/backup.sh`（保留 7 天，可配置）。
- 恢复脚本：`deploy/backup/restore.sh <backup.sql.gz>`。
- 管理后台「系统设置 → 数据备份」提供可视化备份 / 下载 / 恢复与业务数据导出，文件默认位于 `deploy/backups/`。
