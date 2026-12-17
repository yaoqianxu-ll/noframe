# NOFRAME API 设计

## 1. 基本约定

- 统一前缀：`/api/v1`；后台接口：`/api/v1/admin/**`。
- 统一响应：
  ```json
  { "code": 200, "message": "操作成功", "data": null }
  ```
- 分页结构：
  ```json
  { "records": [], "total": 0, "page": 1, "pageSize": 10, "pages": 0 }
  ```
- 认证：`Authorization: Bearer <token>`（Sa-Token）。
- 时间格式：`yyyy-MM-dd HH:mm:ss`。
- 错误码：`400` 参数错误、`401` 未登录、`403` 无权限、`404` 不存在、`409` 冲突、`429` 请求频繁、`500` 服务异常。
- Swagger：开发环境 `http://localhost:8080/swagger-ui.html`（生产环境通过 `application-prod.yml` 关闭）。

## 2. 认证

| 方法 | 路径 | 认证 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/v1/auth/email/send-code` | 公开 | 发送验证码，`scene=REGISTER\|LOGIN\|RESET\|CHANGE\|USERNAME` |
| POST | `/api/v1/auth/register` | 公开 | 邮箱 + 用户名注册并自动登录 |
| POST | `/api/v1/auth/admin/login` | 公开 | 管理端用户名密码登录 |
| POST | `/api/v1/auth/login/password` | 公开 | 邮箱或用户名密码登录（`account`） |
| POST | `/api/v1/auth/login/code` | 公开 | 邮箱验证码登录 |
| POST | `/api/v1/auth/password/reset` | 公开 | 验证码重置密码 |
| POST | `/api/v1/auth/password/change` | 登录 | 修改密码 |
| POST | `/api/v1/auth/logout` | 登录 | 退出当前登录 |
| POST | `/api/v1/auth/logout-all` | 登录 | 退出所有设备 |
| GET | `/api/v1/auth/me` | 登录 | 当前用户信息 |
| PUT | `/api/v1/auth/profile` | 登录 | 修改昵称 / 简介 |
| POST | `/api/v1/auth/username/change` | 登录 | 邮箱验证码修改登录用户名 |
| POST | `/api/v1/auth/email/change` | 登录 | 验证码修改绑定邮箱 |
| GET | `/api/v1/auth/devices` | 登录 | 我的登录设备（含在线状态、剩余有效期、当前设备标记） |
| GET | `/api/v1/auth/login-logs` | 登录 | 我的登录日志（含设备与系统信息） |
| POST | `/api/v1/users/me/avatar/upload-policy` | 登录 | 申请头像上传凭证（自动选择 OSS / 本地） |
| POST | `/api/v1/users/me/avatar/local-upload` | 登录 | 本地存储模式上传头像 |
| POST | `/api/v1/users/me/avatar/complete` | 登录 | 上传完成并提交审核，审核通过前不替换当前头像 |

发送验证码限制：60 秒间隔、单邮箱每日 10 次、错误 5 次失效、10 分钟有效期、使用后立即失效。

## 3. 站点与 SEO

| 方法 | 路径 | 认证 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/v1/site/config` | 公开 | 分组站点配置（basic/copyright/filing/seo/other） |
| GET | `/api/v1/site/footer` | 公开 | Footer 动态信息（版权、备案、社交链接） |
| GET | `/api/v1/site/nav-menus` | 公开 | 启用中的前台导航菜单（含图标与排序） |
| GET | `/api/v1/site/banners?position=home` | 公开 | 时间窗口内启用的 Banner |
| POST | `/api/v1/site/banners/{id}/click` | 公开 | Banner 点击统计 |
| POST | `/api/v1/site/visit` | 公开 | 访问上报（60 秒去重） |
| GET | `/robots.txt` | 公开 | 动态 robots.txt |
| GET | `/sitemap.xml` | 公开 | 动态 Sitemap |

## 4. 内容（前台）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/search?keyword=&type=&page=&pageSize=` | 全站全文检索文章 / 笔记 / 作品 |
| GET | `/api/v1/articles` | 已发布文章分页；`categoryId/tagId/keyword/recommend` |
| GET | `/api/v1/articles/search?keyword=` | 关键词搜索（仅文章，兼容旧接口） |
| GET | `/api/v1/articles/slug/{slug}` | 文章详情（阅读量 +1） |
| GET | `/api/v1/articles/{id}` | 文章详情 |
| GET | `/api/v1/categories?type=ARTICLE` | 启用分类 |
| GET | `/api/v1/tags` | 标签列表 |
| GET | `/api/v1/projects` | 作品分页；`featured` 可选 |
| GET | `/api/v1/projects/featured` | 精选作品 |
| GET | `/api/v1/projects/slug/{slug}` | 作品详情 |
| GET | `/api/v1/labs` | 实验室分页 |
| GET | `/api/v1/labs/slug/{slug}` | 实验室详情 |
| GET | `/api/v1/labs/slug/{slug}/demo` | 已发布实验的可玩化配置（sandbox 运行用） |
| GET | `/api/v1/notes` | 笔记分页；`categoryId/keyword` |
| GET | `/api/v1/notes/slug/{slug}` | 笔记详情（含 `wikiLinks` 双向链接渲染映射） |
| GET | `/api/v1/notes/slug/{slug}/links` | 笔记出链、反链与未解析链接 |
| GET | `/api/v1/notes/graph` | 已发布笔记知识图谱；`categoryId/tagId` 可选 |

## 5. 公开数据

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/stats` | 全站公开数据面板（内容量、字词、写作热力图、标签、阅读数据） |
| GET | `/api/v1/stats/annual/{year}` | 指定年份的写作报告 |
| GET | `/api/v1/site/config` | 站点配置；含 `now` 分组，供 `/now` 页面渲染 |

## 6. AI 语义检索

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/ai/status` | AI 可用状态（enabled / searchEnabled / chatEnabled / chunkCount） |
| GET | `/api/v1/ai/search?query=&type=&limit=` | 向量 + BM25 混合语义检索 |
| GET | `/api/v1/ai/workspace?conversationId=` | 数字分身人设、推荐问题、会话历史与长期记忆；登录用户带个人数据 |
| POST | `/api/v1/ai/ask` | 多轮对话 + 站内 RAG 问答，请求含 `question`、可选 `history` / `conversationId`，SSE 返回 `meta / sources / token / error / done`；登录用户自动持久化消息 |
| GET | `/api/v1/ai/conversations` | 当前用户的会话历史（需登录） |
| GET / PATCH / DELETE | `/api/v1/ai/conversations/{id}` | 查看消息、重命名、删除会话（仅会话所属用户） |
| POST | `/api/v1/ai/conversations/{id}/distill` | 把会话整理为笔记或文章草稿，`type=note|article`（需登录） |
| GET / POST | `/api/v1/ai/memories` | 查看 / 新增当前用户的长期记忆（需登录） |
| PUT / DELETE | `/api/v1/ai/memories/{id}` | 编辑、启用/停用或删除长期记忆（需登录） |

长期记忆会在用户的问句中识别「请记住…」「以后请…」「我喜欢…」等明确指令并自动保存，也会在后续对话中注入系统提示词。数字分身名称、头衔、形象、简介、语气、回答边界与个人语料均在后台 `ai` 配置分组维护。

## 7. 互动

| 方法 | 路径 | 认证 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/v1/articles/{id}/comments` | 公开 | 已通过评论树 |
| POST | `/api/v1/comments` | 登录 | 发表评论 / 回复（进入待审核） |
| POST | `/api/v1/articles/{id}/like` | 登录 | 点赞（幂等） |
| DELETE | `/api/v1/articles/{id}/like` | 登录 | 取消点赞 |
| POST | `/api/v1/articles/{id}/favorite` | 登录 | 收藏（幂等） |
| DELETE | `/api/v1/articles/{id}/favorite` | 登录 | 取消收藏 |
| GET | `/api/v1/articles/{id}/interaction` | 可选 | 点赞 / 收藏状态与计数 |
| GET | `/api/v1/users/me/favorites` | 登录 | 我的收藏 |

## 6. 后台管理

> 以下接口均要求 `ADMIN` 或 `SUPER_ADMIN` 角色；写操作会记录操作日志。

### 用户与日志

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/admin/users` | 用户分页（keyword/status） |
| GET | `/api/v1/admin/users/{id}` | 用户详情 |
| PATCH | `/api/v1/admin/users/{id}/status` | 启用 / 禁用 |
| PUT | `/api/v1/admin/users/{id}/role` | 调整角色（仅 SUPER_ADMIN） |
| GET | `/api/v1/admin/login-logs` | 登录日志 |
| GET | `/api/v1/admin/operation-logs` | 操作日志 |
| GET | `/api/v1/admin/avatar-reviews` | 待审核头像分页 |
| PATCH | `/api/v1/admin/avatar-reviews/{userId}/review` | 审核头像（1 通过 / 2 拒绝） |
| GET | `/api/v1/admin/statistics/overview` | 仪表盘聚合数据 |

### 内容

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET / POST | `/api/v1/admin/articles` | 分页 / 新增 |
| GET / PUT / DELETE | `/api/v1/admin/articles/{id}` | 详情 / 编辑 / 删除 |
| PATCH | `/api/v1/admin/articles/{id}/status` | 草稿 / 发布 / 下线 |
| GET / POST | `/api/v1/admin/categories` | 分类列表 / 新增 |
| PUT / DELETE | `/api/v1/admin/categories/{id}` | 编辑 / 删除 |
| GET / POST | `/api/v1/admin/tags` | 标签列表 / 新增 |
| PUT / DELETE | `/api/v1/admin/tags/{id}` | 编辑 / 删除 |
| GET / POST | `/api/v1/admin/projects` | 作品分页 / 新增 |
| GET / PUT / DELETE | `/api/v1/admin/projects/{id}` | 详情 / 编辑 / 删除 |
| PATCH | `/api/v1/admin/projects/{id}/status` | 发布状态 |
| GET / POST | `/api/v1/admin/labs` | 实验室分页 / 新增 |
| GET / PUT / DELETE | `/api/v1/admin/labs/{id}` | 详情 / 编辑 / 删除 |
| PATCH | `/api/v1/admin/labs/{id}/status` | 发布状态 |
| GET / POST | `/api/v1/admin/notes` | 笔记分页 / 新增 |
| GET / PUT / DELETE | `/api/v1/admin/notes/{id}` | 详情 / 编辑 / 删除 |
| PATCH | `/api/v1/admin/notes/{id}/status` | 发布状态 |
| POST | `/api/v1/admin/notes/links/rebuild` | 重建全部笔记的双向链接关系 |
| POST | `/api/v1/admin/search/rebuild` | 全量重建全站检索索引 |
| GET | `/api/v1/admin/ai/status` | 语义索引状态与最近重建消息 |
| POST | `/api/v1/admin/ai/reindex` | 异步重建语义索引 |

### 运营与系统

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET / POST | `/api/v1/admin/banners` | Banner 分页 / 新增 |
| GET / PUT / DELETE | `/api/v1/admin/banners/{id}` | 详情 / 编辑 / 删除 |
| PATCH | `/api/v1/admin/banners/{id}/status` | 启用 / 禁用 |
| PUT | `/api/v1/admin/banners/sort` | 拖拽排序（传 ids 顺序） |
| GET | `/api/v1/admin/comments` | 评论分页（status/keyword） |
| PATCH | `/api/v1/admin/comments/{id}/status` | 通过 / 拒绝 |
| DELETE | `/api/v1/admin/comments/{id}` | 删除（根评论连带回复） |
| POST | `/api/v1/admin/files/upload-policy` | 申请上传凭证 |
| POST | `/api/v1/admin/files/local-upload` | 本地模式上传（开发） |
| POST | `/api/v1/admin/files/complete` | 上传完成保存记录 |
| GET | `/api/v1/admin/files` | 文件分页 |
| DELETE | `/api/v1/admin/files/{id}` | 删除（引用检查） |
| GET / PUT | `/api/v1/admin/site/configs` | 读取 / 批量更新站点配置 |
| GET / POST | `/api/v1/admin/nav-menus` | 导航菜单列表 / 新增 |
| PUT / DELETE | `/api/v1/admin/nav-menus/{id}` | 编辑 / 删除导航菜单 |
| PATCH | `/api/v1/admin/nav-menus/{id}/status` | 展示 / 隐藏导航菜单 |
| PUT | `/api/v1/admin/nav-menus/sort` | 按 ids 顺序重新排序 |
| GET / POST | `/api/v1/admin/admin-menus` | 后台菜单树 / 新增（与前台导航隔离） |
| GET | `/api/v1/admin/admin-menus/tree` | 启用的后台菜单树（侧边栏使用） |
| PUT / DELETE | `/api/v1/admin/admin-menus/{id}` | 编辑 / 删除后台菜单 |
| PATCH | `/api/v1/admin/admin-menus/{id}/status` | 展示 / 隐藏后台菜单 |
| PUT | `/api/v1/admin/admin-menus/sort` | 按 ids 顺序重新排序 |
| POST | `/api/v1/admin/mail/test` | 发送测试邮件（需先保存 SMTP 配置） |

> 站点配置分组：`basic/copyright/filing/seo/security/mail/storage/other`。`security` 用于设置登录有效期（天）与无操作超时（分钟，0 表示不启用）；`mail`、`storage`、`security` 不会下发到前台公开配置。

### 数据备份与导出（ADMIN / SUPER_ADMIN）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/admin/backups` | 备份概览与文件列表 |
| POST | `/api/v1/admin/backups` | 立即备份数据库，返回文件信息 |
| GET | `/api/v1/admin/backups/{name}/download` | 下载备份文件 |
| DELETE | `/api/v1/admin/backups/{name}` | 删除备份文件 |
| POST | `/api/v1/admin/backups/{name}/restore` | 恢复备份，body `{ "confirm": "<完整文件名>" }`，恢复前自动生成快照 |
| GET | `/api/v1/admin/exports` | 可导出的数据集列表 |
| GET | `/api/v1/admin/exports/{dataset}` | 导出数据集，`format=csv\|json` |
| GET / POST | `/api/v1/admin/scheduled-tasks` | 定时备份任务列表 / 新建 |
| PUT / DELETE | `/api/v1/admin/scheduled-tasks/{id}` | 编辑 / 删除定时任务 |
| PATCH | `/api/v1/admin/scheduled-tasks/{id}/status` | 启用 / 停用定时任务 |
| POST | `/api/v1/admin/scheduled-tasks/{id}/run` | 立即执行一次 |

> 数据集：`articles` / `notes` / `projects` / `labs` / `comments` / `users` / `categories` / `tags` / `files`；用户数据不含密码哈希。
> 定时任务请求使用 `dailyTime`（`HH:mm`）与 `retentionDays`；服务端每 30 秒检查一次到期任务，并记录上次执行结果与下次执行时间。

## 7. 示例

登录：

```bash
curl -X POST http://localhost:8080/api/v1/auth/login/password \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@noframe.local","password":"admin123"}'
```

携带 Token：

```bash
curl http://localhost:8080/api/v1/admin/users \
  -H 'Authorization: Bearer <token>'
```

完整接口参数与示例以 Swagger（开发环境）为准。


## 8. 创作中心、好友、聊天与通知

> 详细流程、数据表与 WebSocket 帧格式见 [social-realtime-plan.md](social-realtime-plan.md)。

### 创作中心（登录）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/studio/articles` | 我的 / 协作文章分页；`status`、`reviewStatus`、`keyword` |
| GET | `/api/v1/studio/articles/{id}` | 详情（作者 / 协作者） |
| POST | `/api/v1/studio/articles` | 新建；`status=1` 提交审核 |
| PUT | `/api/v1/studio/articles/{id}` | 编辑；`status=1` 重新提交审核 |
| DELETE | `/api/v1/studio/articles/{id}` | 删除（仅作者） |
| POST | `/api/v1/studio/articles/{id}/invite-code` | 生成 6 位协作邀请码（仅作者） |
| POST | `/api/v1/studio/articles/join` | `{code}` 加入协作 |
| GET | `/api/v1/studio/articles/{id}/collaborators` | 协作者列表 |
| DELETE | `/api/v1/studio/articles/{id}/collaborators/{userId}` | 移除协作者（仅作者） |

### AI Agent（创作中心，登录）

> 写作 / 整理 Agent 的设计说明见 [ai-agent-plan.md](ai-agent-plan.md)。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/studio/agents/options` | 工作台选项：文章、笔记（仅管理员）、标签、分类与 AI 状态 |
| POST | `/api/v1/studio/agents/runs` | 创建异步 Agent 任务；`agentType=WRITING\|ORGANIZING`，`action=WRITE_ARTICLE\|ORGANIZE_ARTICLE\|ORGANIZE_NOTE\|MERGE_NOTES`；写作可传 `sourceMode=FREE\|SITE`（自由创作 / 结合站内资料）；合并笔记时 `targetNoteId` 必填，`sourceNoteIds` 可省略由 Agent 检索 |
| GET | `/api/v1/studio/agents/runs` | 我的运行记录分页 |
| GET | `/api/v1/studio/agents/runs/{id}` | 运行详情：执行步骤、工具调用、diff 预览 |
| POST | `/api/v1/studio/agents/runs/{id}/confirm` | 作者确认预览并落库；写操作审计，确认前做内容哈希冲突检测 |
| POST | `/api/v1/studio/agents/runs/{id}/cancel` | 取消执行中 / 待确认任务 |

### Agent 审计（ADMIN / SUPER_ADMIN）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/admin/agents/runs` | 全部用户运行记录；`userId`、`status` |
| GET | `/api/v1/admin/agents/runs/{id}` | 运行详情 |
| GET | `/api/v1/admin/agents/audits` | 写操作审计分页；`userId`、`success` |
| GET | `/api/v1/admin/agents/audits/{id}` | 审计详情（含变更前后完整 JSON） |

### 文章审核（ADMIN / SUPER_ADMIN）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/admin/articles/reviews` | 待审核 / 已拒绝分页 |
| POST | `/api/v1/admin/articles/{id}/review` | `{pass:boolean, remark}` |

### 通用文件上传（登录）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/v1/files/upload-policy` | 申请上传凭证（article / chat / avatar） |
| POST | `/api/v1/files/local-upload` | 本地存储模式上传 |
| POST | `/api/v1/files/complete` | 保存文件记录 |

### 好友（登录）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/friends` | 好友列表（含在线状态） |
| GET | `/api/v1/friends/requests` | 收到 / 发出的好友请求 |
| GET | `/api/v1/friends/search?keyword=` | 搜索用户与关系状态 |
| POST | `/api/v1/friends/requests` | `{keyword}` 发起好友请求 |
| POST | `/api/v1/friends/requests/{id}/accept` | 接受 |
| POST | `/api/v1/friends/requests/{id}/reject` | 拒绝 |
| DELETE | `/api/v1/friends/{userId}` | 删除好友 |

### 聊天（登录）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/chat/rooms` | 我的聊天室列表 |
| POST | `/api/v1/chat/rooms` | 创建群聊（至少 3 人，好友校验） |
| GET | `/api/v1/chat/rooms/{id}` | 房间详情 + 成员 + 在线状态 |
| GET | `/api/v1/chat/rooms/{id}/messages` | 历史消息（`beforeId` 游标） |
| POST | `/api/v1/chat/rooms/{id}/messages` | REST 发送（WS 降级） |
| POST | `/api/v1/chat/rooms/{id}/read` | `{messageId}` 更新已读游标 |
| GET | `/api/v1/chat/rooms/{id}/messages/{messageId}/readers` | 已读成员 |
| POST | `/api/v1/chat/rooms/{id}/invite` | 群主邀请好友 |
| POST | `/api/v1/chat/invites/{notificationId}/accept` | 接受入群邀请 |
| POST | `/api/v1/chat/invites/{notificationId}/reject` | 拒绝入群邀请 |
| POST | `/api/v1/chat/private` | `{userId}` 获取 / 创建私聊 |
| POST | `/api/v1/chat/share-article` | `{articleId, roomId?, userId?}` |
| GET | `/api/v1/chat/online?userIds=` | 批量在线状态 |

发送消息 `msgType` 支持 `TEXT / IMAGE / ARTICLE / VOICE / VIDEO / LOCATION`。
`VOICE`、`VIDEO` 的 `content` 为资源地址，`extra` 为 JSON 字符串（如 `{"duration":12,"size":34567,"cover":"..."}`）；
`LOCATION` 的 `content` 为位置名称，`extra` 为 `{"lat":39.9,"lng":116.4,"name":"地点","address":"地址"}`（BD-09 坐标）。
百度地图浏览器端 AK 在管理后台「站点配置 → 地图配置」维护（`map.baidu_map_ak`）。

### 通知（登录）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/notifications` | 分页，`readStatus` |
| GET | `/api/v1/notifications/recent` | 最近 10 条 |
| GET | `/api/v1/notifications/unread-count` | 未读数 |
| POST | `/api/v1/notifications/{id}/read` | 单条已读 |
| POST | `/api/v1/notifications/read-all` | 全部已读 |

### 文章推送 Webhook（登录）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/webhooks/me` | 获取当前用户的推送配置（密钥不回显） |
| PUT | `/api/v1/webhooks/me` | 保存配置；`type` 为 `FEISHU` / `DINGTALK`，`url` 仅允许官方机器人域名 |
| DELETE | `/api/v1/webhooks/me` | 删除配置 |
| POST | `/api/v1/webhooks/me/test` | 发送测试消息 |

> 文章首次发布（含审核通过、后台直接发布）后，服务端发布事件并经 RabbitMQ `noframe.article.exchange` 异步推送到所有启用配置的群机器人。

### 通知管理（ADMIN / SUPER_ADMIN）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET / POST | `/api/v1/admin/notices` | 分页 / 新建 |
| GET / PUT / DELETE | `/api/v1/admin/notices/{id}` | 详情 / 编辑 / 删除 |
| POST | `/api/v1/admin/notices/{id}/publish` | 发布并推送全部用户 |
| POST | `/api/v1/admin/notices/{id}/withdraw` | 撤回 |

### WebSocket

`ws(s)://<host>/ws/chat?token=<Sa-Token>`，帧格式与事件见 [social-realtime-plan.md](social-realtime-plan.md) 第 5 节。
