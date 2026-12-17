# ALMA.md — NOFRAME 项目智能体规则

> 本文件是 Alma 在 NOFRAME 项目（`/Users/liyue/code/noframe`）中的工作规则。
> 通用开发规范见 `AGENTS.md` / `CLAUDE.md`；与它们冲突时以更严格者为准，本文件补充 Alma 的执行方式、架构约定与部署经验。

## 0. 工作方式

- 默认中文沟通，先动手再汇报；收到任务先 `Grep/Read` 现有实现，再按项目既有风格改，不凭空造新范式。
- 大任务可以拆给子代理并行，但必须做**文件所有权划分**：同一文件同一时间只能有一个代理修改；共享文件（router、migration、`schema.sql`、`init-data.sql`、`SiteHeader/SiteFooter`、核心 Service）由主代理先搭脚手架并明确"禁改清单"。
- 子代理只写文件，**不运行 `mvn` / `npm run build`**（避免 `target/`、`dist/` 并发冲突）；主代理统一构建、修错、部署、提交。
- 不泄露任何密钥（`.env`、数据库密码、SMTP 授权码、API Key、Sa-Token）；回复中如涉及只显示"已配置"。
- 不覆盖用户未提交的改动；提交只 `git add` 本次相关文件，中文 commit（`feat:` / `fix:`）。
- 改动生产环境前必须备份；测试产生的数据（用户、内容、通知、Redis key、sa-token 会话）用完即清。

## 1. 项目速览

| 模块 | 路径 | 技术栈 |
| --- | --- | --- |
| 博客前台 | `noframe-web/` | Vue 3 + TS + Vite + Tailwind + shadcn-vue + Pinia（**禁止 Naive UI**） |
| 管理后台 | `noframe-admin/` | Vue 3 + TS + Vite + Naive UI + Iconify + ECharts + Pinia |
| 后端 | `noframe-server/` | Java 17 + Spring Boot 3 + MyBatis-Plus + MySQL 8 + Redis + Sa-Token + RabbitMQ + Netty WS + Easy-Es/ES 7.17 + Flyway；Maven 多模块：`noframe-common` / `noframe-media` / `noframe-core` / `noframe-content` / `noframe-community` / `noframe-agent` / `noframe-system` / `noframe-bootstrap` |
| 部署 | `deploy/` | Docker Compose + Nginx；实际线上在 sshmcpserver2 的 `/opt/noframe` |

- 数据库 `noframe`（utf8mb4 / utf8mb4_0900_ai_ci）。
- 后端按业务域分包：`article`、`category`、`tag`、`comment`、`guestbook`、`friendlink`、`series`、`gallery`、`archive`、`note`、`project`、`laboratory`、`auth`、`user`、`notification`、`ai`、`agent`、`chat`、`newsletter`、`push`、`webhook`、`statistics`、`site`、`menu`、`adminmenu`、`file`、`backup`、`proxy`、`observability`、`common`、`config`、`security`。

## 2. 强制编码规范

- 接口统一前缀 `/api/v1`，后台 `/api/v1/admin`；统一返回 `Result`（`{ code: 200, message, data }`）。
- Controller 只做校验与编排，业务在 Service，数据访问在 Mapper；DTO / VO / Entity 分离；参数用 Spring Validation；关键业务 `@Transactional`。
- 所有表带 `create_time` / `update_time`（继承 `BaseEntity`，自动填充）。
- 权限：登录 `@SaCheckLogin`，后台 `@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN"}, mode = SaMode.OR)`；写入/提交类接口加 `@RateLimit`（按用户 `byUser = true`）。
- 审核语义全站统一：`0 待审核 / 1 已通过 / 2 已拒绝`（评论、留言、友链、头像）；文章 `reviewStatus` 为 `0 未提交 / 1 待审核 / 2 已通过 / 3 已拒绝`，`status` 为 `0 草稿 / 1 已发布 / 2 已下线 / 3 定时发布`。
- 新功能上线前同步：Flyway 迁移（`noframe-server/noframe-bootstrap/src/main/resources/db/migration/V<yyyyMMddHHmmss>__desc.sql`）+ `database/schema.sql` + `database/init-data.sql`。
- 菜单是数据库驱动：前台导航 `sys_nav_menu`、后台菜单 `sys_admin_menu`。新增页面必须写**幂等**迁移插入菜单（`INSERT ... SELECT ... WHERE NOT EXISTS`），并保证后台路由 `name` 与 `sys_admin_menu.route_name` 完全一致（不一致侧边栏会隐藏该菜单）。
- 前端风格：
  - `noframe-web` 复用站点 token：`container-nf`、`page-hero`、`display-title`、`eyebrow`、`v-reveal`、`useSeo`、`LightRays`、CSS 变量 `--paper-rgb` / `--acid-rgb` / `--ink-rgb` / `--ember-rgb` 等。
  - `noframe-admin` 复用 `--a-*` CSS 变量与既有视图写法（`NCard` + toolbar + `NDataTable` + `NModal` + `useMessage`）；图片上传用 `@/components/ImageUploader.vue`（`category="article"`）。
- 每完成一个功能提交一次，中文 commit；只提交本次相关文件。

## 3. 常用命令

```bash
# 后端
cd noframe-server && mvn -q compile
cd noframe-server && mvn -q test
cd noframe-server && mvn -q -DskipTests package   # → noframe-bootstrap/target/noframe-server-1.0.0.jar

# 管理后台
cd noframe-admin && npm run build                 # vue-tsc --noEmit && vite build

# 博客前台
cd noframe-web && npm run build

# 本地依赖
docker compose -f deploy/docker-compose.dev.yml up -d
```

验证顺序：后端 `mvn test` → admin `npm run build` → web `npm run build`；全绿后再部署。

## 4. 关键架构约定（易踩坑）

### 4.1 管理端审核通知（站内）
- 统一入口：`AdminNotificationService.notifyAdmins(type, title, content, bizType, bizId, link)`。
- 落库 `sys_admin_notification`（按管理员每人一条）→ 事务提交后经 RabbitMQ（`noframe.admin.notify.exchange` / `noframe.admin.notify.queue`）→ 消费者 → Netty WebSocket 推送 `ADMIN_NOTIFICATION` 帧 → 管理端右上角铃铛未读数 + 右侧 3 秒 toast。
- `link` 是**管理端前端路由**：如 `/content/reviews`、`/users/avatar-reviews`、`/operations/comments?status=0`、`/operations/guestbook?status=0`、`/operations/friend-links?status=0`、`/users`。审核页需读取 `route.query.status` 初始化筛选。
- 一切需要审核 / 申请 / 注册的新入口都必须调用它，不要绕开。

### 4.2 邮件通知（RabbitMQ 异步）
- 管理员审核邮件：`AdminReviewMailEventPublisher.publish(new AdminReviewMailEvent(type, title, content, link))` → 队列 `noframe.admin.mail.queue` → 发送到所有启用管理员（`ADMIN`/`SUPER_ADMIN` 且绑定邮箱）→ 模板 `EmailTemplateRenderer.adminReviewNotice`。事务内发布请包在 afterCommit 中。
- 用户邮件：`UserMailEventPublisher.publish(new UserMailEvent(...))` → 队列 `noframe.user.mail.queue`；`type` 为 `REVIEW_RESULT`（评论/留言审核结果）或 `GUESTBOOK_REPLY`（留言收到站长回复）。
- 邮件是否启用由后台 `sys_site_config(mail)` 或环境变量决定；未启用/未配置时静默跳过，不阻塞业务。所有模板集中在 `EmailTemplateRenderer`。
- 目前接入审核邮件的事件：文章待审核、头像待审核、评论待审核、留言待审核、友链申请。新增审核入口时同步补上站内通知 + 审核邮件。

### 4.3 WebSocket 与实时
- Netty WS 地址 `/ws/chat?token=...`（Nginx 已代理 `/ws/` → `8090`）。
- 前台 token 存 `localStorage.noframe_token`；管理端存 `noframe_admin_token`。
- `WsEnvelope` 帧类型：`CONNECTED`、`PONG`、`NOTIFICATION`、`ADMIN_NOTIFICATION`、`CHAT_*`、`ROOM_JOINED`、`ERROR`。
- 管理端 `stores/adminNotification.ts` 负责连接、重连、心跳、未读数与 toast；登录后由 `AdminLayout` 启动。

### 4.4 其他
- 评论、留言、友链都复用评论的审核与限流模式（发表默认 `status=0`，20 条/60 秒按用户限流；友链申请 5 次/小时）。
- 图片 / 文件上传走既有上传接口与 `ImageUploader`，禁止前端保存 OSS Secret。
- 搜索走 ES（article/note/project），失败自动降级 MySQL。
- 定时任务：`ArticleScheduleScheduler` 处理预约发布；`NewsletterScheduler` 处理周报；备份任务在 `backup` 域。
- AI 能力：`AiClient`（流式 `streamChat` / 非流式 `chatWithTools`）、`AiConfigService.settings()`；`ArticleAssistService` 用 `agentReady()` 判断可用。

## 5. 线上部署（sshmcpserver2）

- 服务器：`ssh-mcp-server2`（root@124.221.113.208），项目在 `/opt/noframe`：
  - 后端：`/opt/noframe/app/app.jar`，容器 `noframe-server`（`docker compose restart server`，8089→8080，8090 WS）
  - 管理端静态：`/opt/noframe/admin/dist`（容器 `noframe-admin`，127.0.0.1:5001）
  - 前台静态：`/opt/noframe/web/dist`（容器 `noframe-web`，5000）
  - 数据库/Redis/RabbitMQ 均在 compose 内；Flyway 随服务启动自动迁移。
- 域名：前台 `https://noframe.bikeshare.online`，后台 `https://nofadmin.bikeshare.online`（1Panel OpenResty 反代：`/api/`→8089、`/ws/`→8090、`/`→5001）。
- 部署步骤：
  1. 本地构建：`mvn -q test` → `mvn -q -DskipTests package`；`noframe-admin`、`noframe-web` 各自 `npm run build`。
  2. 远端备份：`mkdir -p /opt/noframe/.deploy/<YYYYMMDD-说明>`；`cp app/app.jar .../app.jar.bak`；`tar czf .../admin-dist-backup.tar.gz -C admin dist`、`web-dist-backup.tar.gz` 同理。
  3. 上传：jar → `.deploy/.../app.jar.new`；本地 `tar czf` 的 admin/web dist → `.deploy/.../`。
  4. 远端替换：`cp .deploy/.../app.jar.new app/app.jar`（**用 cp 覆盖而不是 mv**，保持 inode 供容器单文件挂载）；`rm -rf admin/dist/* && cp -r <extract>/dist/. admin/dist/`（不要重命名挂载目录）；web 同理。
  5. `cd /opt/noframe && docker compose restart server`，等待约 20 秒。
  6. 验证：`docker ps`；`docker logs --tail=200 noframe-server` 看 `Started NoFrameApplication` 无异常；查 `flyway_schema_history` 最新迁移 `success=1`；确认新表/菜单；公共接口 200、后台接口未登录 401；页面路由 200；`index-*.js` hash 与本地一致。
  7. 冒烟测试（可选）：向 `noframe-redis` 写入 `noframe:email:code:REGISTER:<email>` 用注册/登录接口走链路；完成后清理测试用户、内容、通知、登录日志、Redis 验证码/限流 key 与 sa-token 会话。
  8. 清理本地 `/tmp` 临时包；中文 commit。
- 查线上配置：`set -a; . /opt/noframe/.env; set +a` 后 `docker exec noframe-mysql mysql ...`；不要把密码打印出来。

## 6. 子代理协作规则

- 适合并行时按模块拆分（如"友链 / 专栏 / 归档+相册 / AI 辅助"各自独立文件集），共享文件由主代理预先改好并在 prompt 中写明"禁改清单"。
- 子代理 prompt 必须包含：工作目录、已有脚手架（迁移、路由、菜单、共享类契约）、新增文件清单、校验/权限/限流/通知要求、禁改文件、不要运行构建与 git。
- `Task` handoff 填全 `goal / constraints / deliverable / acceptanceCriteria / artifactRefs`；完成后主代理逐块审查 diff、接入遗留 UI、统一构建修复、部署验证。

## 7. 功能地图（2026-12-17）

- 前台：Home、Journal（列表/详情/专栏/上一篇下一篇/相关文章/评论）、Works、Lab（可玩化）、Notes（双链+图谱）、Guestbook 留言板、Series 专栏、Gallery 相册、Links 友链、Archive 归档、About、Stats、Now、Offline、Search、Tools、Ask AI、Chat、Studio（写作 + Agent）、Notifications、Friends、个人主页。
- 后台：仪表盘、文章/审核/分类/标签/作品/实验室/笔记/专栏/相册、Banner、评论、留言板、友链、通知公告、Newsletter、用户、头像审核、文件、前台导航、后台菜单、站点配置、系统日志、Agent 审计、数据备份、代理节点。
- 基础设施：审核通知中心（铃铛 + toast + WS）、审核/用户邮件队列、AI 问答/Agent、Web Push、Webhook、全文检索、统计、备份与导出、可观测性、TOTP、限流。

## 8. 交付前自检清单

- [ ] 接口符合 `/api/v1` 前缀、`Result` 包装、Validation、权限注解与限流
- [ ] 新表含 `create_time/update_time`，Flyway 迁移 + `schema.sql` + `init-data.sql` 同步，菜单迁移幂等且 route name 对齐
- [ ] 审核/申请类入口已接 `AdminNotificationService` 与 `AdminReviewMailEventPublisher`（如适用）
- [ ] 三端构建/测试通过
- [ ] 已部署并验证（迁移、菜单、接口、页面、静态 hash），测试数据已清理
- [ ] 中文 commit，仅包含本次改动
