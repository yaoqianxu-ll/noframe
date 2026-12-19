# 增长与写作体验功能实施计划

本文档对应 2026-12-19 规划的一批功能，按「写作闭环 → 数据留存 → 开放网络」排列。所有实现遵循仓库既有规范：接口前缀 `/api/v1`、统一 `Result` 包装、DTO / VO / Entity 分离、Flyway 迁移。

## 1. 灵感收集箱

**目标**：一句话、一个链接、一张图随手记录；写作时可让 AI 把一条灵感扩成提纲。

**数据表 `blog_inspiration`**

| 字段 | 说明 |
| --- | --- |
| id | 主键 |
| user_id | 所属用户 |
| type | TEXT / LINK / IMAGE |
| content | 文本内容（≤2000） |
| url | 链接（可空） |
| image_url | 图片地址（可空） |
| source | WEB / SHARE / TELEGRAM |
| status | 0 收件箱 / 1 已整理 / 2 已归档 |
| article_id | 转为文章后的文章 ID（可空） |
| create_time / update_time | 标准时间字段 |

**接口**

- `GET /api/v1/inspirations`：分页（status / type / keyword 筛选），仅本人数据
- `GET /api/v1/inspirations/{id}`：详情
- `POST /api/v1/inspirations`：创建
- `PUT /api/v1/inspirations/{id}`：编辑
- `DELETE /api/v1/inspirations/{id}`
- `POST /api/v1/inspirations/{id}/outline`：AI 生成提纲，返回 `{ title, outline }`
- `POST /api/v1/inspirations/{id}/convert`：标记已转为文章（body `articleId`）
- `POST /api/v1/webhook/telegram`：Telegram Bot 收集入口（按配置的 secret token 校验）

**Telegram 配置**（`sys_site_config`，group `telegram`）：`telegram_enabled`、`telegram_bot_token`、`telegram_webhook_secret`、`telegram_owner_user_id`。

**前台**：`/inspiration` 收件箱页 + 全站快捷捕获浮动框；PWA 分享目标写入；写作页可选取灵感生成提纲并带入编辑器。

## 2. 站长日报

**目标**：每天一封邮件或站内通知，包含访问量、热门文章、待审内容与异常报错。

**数据表 `sys_daily_digest`**

| 字段 | 说明 |
| --- | --- |
| id | 主键 |
| digest_date | 日报日期（唯一） |
| visit_count | 当日访问量 |
| unique_visitor_count | 当日独立访客（按 IP 去重） |
| top_articles | 热门文章 JSON |
| pending_articles / pending_comments / pending_guestbook / pending_questions / pending_webmentions | 待审数量 |
| error_count | 近 24h 异常操作数量（fallback：失败登录 / 5xx 日志，按现有数据可用字段实现） |
| content_html | 渲染后的日报正文 |
| sent_email | 邮件是否发送成功 |
| create_time / update_time | 标准时间字段 |

**接口**

- `GET /api/v1/admin/digests`：分页
- `GET /api/v1/admin/digests/{id}`：详情
- `POST /api/v1/admin/digests/generate`：立即生成一份（手动触发）
- `GET /api/v1/admin/digests/settings` / `PUT /api/v1/admin/digests/settings`：开关与发送时间

**调度**：每日默认 09:00 生成；通过 `noframe.digest.cron` / `noframe.digest.enabled` 配置。生成后向所有管理员发 `DAILY_DIGEST` 站内通知，并尝试向管理员邮箱发送 HTML 邮件（邮件未配置时跳过，不影响生成）。

**后台**：系统设置 → 站长日报页面，列表 + 预览 + 立即生成 + 开关设置。

## 3. 内容导入导出

**目标**：Markdown / ZIP 全量导出，支持 Obsidian 仓库导入。

**接口**

- `GET /api/v1/studio/content/export`：导出当前用户全部文章与笔记为 ZIP（Markdown + YAML frontmatter + `README.md` 清单）
- `POST /api/v1/studio/content/import/obsidian`：上传 Obsidian 仓库 ZIP，解析 `.md`（YAML frontmatter 的 title/tags/date），创建为当前用户的草稿文章或笔记，返回导入统计
- `GET /api/v1/studio/content/import/template`（可选）：下载导入说明模板

**规则**：跳过 `.obsidian/`、附件目录；`[[wiki 链接]]` 转为普通文本或保留；重名自动加后缀；导入结果返回成功 / 跳过 / 失败数量与原因摘要。

**前台**：创作中心 → 内容迁移页面（导出下载 + 导入上传 + 结果展示）。

## 4. 文章级 AI 审稿

**目标**：发布前检查错别字、标题、SEO、可读性，给出修改建议。

**接口**

- `POST /api/v1/studio/ai/article-review`：登录用户可用，body `{ title, content, summary?, seoTitle?, seoDescription? }`，返回结构化结果：
  ```json
  {
    "score": 86,
    "dimensions": { "title": 80, "seo": 75, "readability": 90, "typos": 95 },
    "issues": [{ "type": "TYPO|TITLE|SEO|READABILITY", "severity": "HIGH|MEDIUM|LOW", "quote": "...", "message": "...", "suggestion": "..." }],
    "summary": "整体评价"
  }
  ```
- 复用 `AiClient.chatWithTools` 非流式 JSON 输出，解析失败时业务异常。

**前台**：写作页侧栏「AI 审稿」面板，显示总分、维度分与问题列表，点击问题可定位 / 复制建议。

## 5. 图片优化

**目标**：OSS 缩略图 + 响应式 `srcset`，文章页移动端更快。

**实现**

- 后端新增 `GET /api/v1/site/image-config`：返回 `{ enabled, hosts: [...], widths: [480, 800, 1200], format: "webp" }`，hosts 来源于 OSS 公开域名配置。
- 前台 Markdown 图片统一加 `loading="lazy"`、`decoding="async"`；命中 OSS 域名时生成 `srcset`（`x-oss-process=image/resize,w_<width>/format,webp`）与 `sizes`。
- 文章封面同样应用响应式属性。

## 6. PWA 安装引导 + 分享目标

**目标**：装到桌面；手机分享链接 / 图片直接进灵感箱。

**实现**

- `site.webmanifest` 增加 `share_target`（POST multipart，接收 title / text / url / image）。
- `sw.js` 拦截 `/share-target` POST：把表单数据暂存 Cache，303 重定向到 `/inspiration?shared=1`；灵感箱页面读取后自动填充。
- 新增安装引导组件：监听 `beforeinstallprompt`，站点页脚 / 右下角轻提示「安装 NOFRAME 到桌面」，可关闭并记忆。

## 7. ActivityPub

**目标**：Mastodon 用户可以直接关注站点。

**数据表 `blog_ap_follower`**：actor_id（唯一）、inbox_url、shared_inbox_url、username、domain、status、follow_activity_json、create_time / update_time。

**接口（站点根路径，非 `/api/v1`）**

- `GET /.well-known/webfinger?resource=acct:<username>@<domain>`：返回 `application/jrd+json`
- `GET /ap/actor`：Person Actor（`application/activity+json`，含 publicKey）
- `GET /ap/outbox`：已发布文章 Create 活动集合
- `GET /ap/followers`：关注者集合
- `GET /ap/articles/{slug}`：文章对象
- `POST /ap/inbox`：接收 Follow / Undo，校验 HTTP Signature；Follow 落库并回送 Accept

**发布联动**：文章发布事件（`ArticlePublishedEvent`）异步向所有 active followers 的 inbox 投递 Create 活动，使用 RSA-SHA256 HTTP Signature 签名。

**配置**：`sys_site_config` group `federation`：`ap_enabled`、`ap_username`、`ap_display_name`、`ap_summary`、`ap_private_key`、`ap_public_key`（私钥仅后台可读、接口掩码）。

**部署**：`noframe-web/vite.config.ts` 增加 `/.well-known` 与 `/ap` 代理；`deploy/nginx/noframe.conf.template` 增加对应 location。

---

## 文件与迁移编号约定

| 功能 | Flyway 迁移 |
| --- | --- |
| 灵感收集箱 | `V20261219110000__inspiration_inbox.sql` |
| 站长日报 | `V20261219120000__daily_digest.sql` |
| ActivityPub | `V20261219140000__activitypub.sql` |
| 图片优化配置 | `V20261219150000__image_optimization.sql` |

## 验收口径

- `cd noframe-server && mvn -q -DskipTests compile` 通过，`mvn -q test` 全绿；
- `cd noframe-web && npm run build` 与 `cd noframe-admin && npm run build` 通过；
- 所有新增接口有 Swagger `@Operation` 注释与参数校验；
- 所有新增表具备 `create_time` / `update_time`；
- 不提交 `.env`、密钥或任何凭证。
