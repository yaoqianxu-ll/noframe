# NOFRAME 社交与实时能力实现方案

> 本文档是「用户创作 / 审核 / 协作、好友、Netty 聊天、RabbitMQ、Redis、通知中心」的实现契约。
> 后端、前台、管理端、部署均以本文档为准；实现过程中如调整接口，必须同步更新本文档。

## 1. 模块边界

| 模块 | 前台 `noframe-web` | 管理端 `noframe-admin` | 后端 `noframe-server` |
| --- | --- | --- | --- |
| 用户创作 | `/studio`、`/studio/edit/:id?` | 文章审核 `/content/reviews` | `studio` 接口、文章审核字段 |
| 协作 | 邀请码生成 / 加入 / 协作者列表 | 审核时展示协作者 | 邀请码、协作者表与服务 |
| 好友 | 聊天页好友面板、添加好友 | - | `friend` 包 |
| 聊天 / 聊天室 | `/chat` 全屏聊天 | - | `chat` 包 + Netty + RabbitMQ |
| 通知中心 | 顶栏铃铛、通知抽屉、`/notifications` | 通知管理 `/operations/notices` | `notification` 包 + RabbitMQ |
| 文章分享 | 文章详情分享到聊天室 / 私聊 | - | `/chat/share-article` |

## 2. 数据模型

新增 / 变更表见 `database/schema.sql` 与 `database/migration/20261211_social_realtime.sql`。

### 2.1 文章审核

`blog_article` 新增：

- `review_status`：`0` 未提交（草稿）、`1` 待审核、`2` 已通过、`3` 已拒绝，默认 `2`（历史文章 / 管理员直接发布视为已通过）。
- `review_remark`：审核意见。
- `reviewer_id`、`review_time`。

公开文章查询条件固定为 `status = 1 AND review_status = 2`。

### 2.2 文章协作

- `blog_article_collaborator(article_id, user_id, role)`：`OWNER` 所有者 / `EDITOR` 协作者；所有者同时写入一条 `OWNER` 记录。
- `blog_article_invite(article_id, inviter_id, code, expires_time, max_uses, used_count, status)`：6 位数字邀请码，唯一，默认 7 天有效、最多 20 次。

### 2.3 好友

`sys_user_friend(user_id, friend_id, status, remark)`：`0` 待接受、`1` 已接受、`2` 已拒绝。
接受后写入双向两条 `status=1` 记录，好友列表只查当前用户方向。

### 2.4 聊天

- `chat_room`：`GROUP` 群聊 / `PRIVATE` 私聊；`owner_id`、`private_key`（`minUserId:maxUserId` 唯一键，防重复私聊）、`member_count`、`last_message_*`、`status`。
- `chat_room_member`：`role`（`OWNER/ADMIN/MEMBER`）、`last_read_message_id`、`status`。
- `chat_message`：`msg_type`（`TEXT/IMAGE/ARTICLE/VOICE/VIDEO/LOCATION/SYSTEM`）、`content`、`article_id`、`client_msg_id`（幂等）、`extra`。
- 富媒体消息：`VOICE` / `VIDEO` 的 `content` 存资源地址，`extra` 存 `duration/size/cover/width/height`；
  `LOCATION` 的 `extra` 存百度 BD-09 坐标与 `name/address`，`content` 存位置名称用于会话预览。
  百度地图浏览器端 AK 通过管理后台「站点配置 → 地图配置」（`map.baidu_map_ak`）维护，随公开配置下发前台。

已读回执不额外存消息级明细：成员表的 `last_read_message_id` 即「读到此消息」的游标；
「谁读了当前消息」= 群成员中 `last_read_message_id >= messageId` 且不是发送者。

### 2.5 通知

- `sys_notice`：管理端发布的公告 / 通知草稿与发布状态。
- `sys_notification`：面向单个用户的通知，`type` 取值：
  `SYSTEM`、`ANNOUNCEMENT`、`ARTICLE_REVIEW`、`ARTICLE_COLLAB`、`CHAT_INVITE`、`ARTICLE_SHARE`。
  `action_status` 用于聊天室邀请（`0` 未处理、`1` 已接受、`2` 已拒绝）。

## 3. 核心流程

### 3.1 用户文章与审核

1. 用户在 `/studio` 写文章，编辑器复用 `md-editor-v3`（与管理端同一组件），`onUploadImg` 走通用文件上传接口，Markdown 中的链接由 `marked` 渲染为可点击 `<a>`。
2. `POST/PUT /api/v1/studio/articles`：`status=0` 保存草稿（`review_status=0`）；`status=1` 提交审核（`review_status=1`，`status=0`，不公开）。
3. 管理员在 `/content/reviews` 查看待审核文章，`POST /api/v1/admin/articles/{id}/review`：
   - 通过：`review_status=2`、`status=1`、补 `publish_time`，通知作者。
   - 拒绝：`review_status=3`、`status=0`、写入 `review_remark`，通知作者。
4. 已发布文章被用户再次编辑并提交时，先下线（`status=0`）并重新进入审核队列。

### 3.2 协作邀请码

1. 所有者 `POST /api/v1/studio/articles/{id}/invite-code` 生成 6 位数字码；同时写 Redis `noframe:article:invite:{code}`（TTL 7 天）。
2. 其他用户 `POST /api/v1/studio/articles/join` `{code}`：
   - 校验码、有效期、使用次数、非所有者、未加入；
   - 写 `blog_article_collaborator`、`used_count + 1`；
   - 给所有者创建 `ARTICLE_COLLAB` 通知。
3. 所有者可在协作者列表中移除协作者；协作者可编辑文章但不可删除、不可生成邀请码。

### 3.3 好友

- 通过用户名 / 邮箱搜索用户并发起好友请求。
- 对方接受后双向建立好友关系；拒绝只更新请求状态。
- 聊天室创建、群主邀请、私聊、文章分享到私聊均要求好友关系（服务端校验）。

### 3.4 聊天室

- 创建群聊：`POST /api/v1/chat/rooms` `{name, memberIds[], avatar?}`。
  - `memberIds` 至少 2 人（加群主 ≥ 3 人，硬性条件）；
  - 每个成员必须是当前用户已接受的好友；
  - 写入房间、成员、系统消息。
- 邀请入群：群主在右上角「三个点」→ 邀请好友。
  - `POST /api/v1/chat/rooms/{id}/invite` `{userIds[]}`，仅 `OWNER/ADMIN`；
  - 为每个被邀请者创建 `CHAT_INVITE` 通知（`biz_id=roomId`，`link=/chat?room={roomId}&invite={notificationId}`）；
  - 被邀请者在通知中心点击「加入聊天室」→ `POST /api/v1/chat/invites/{notificationId}/accept`；
  - 校验通知归属、类型、未处理；加入成员、`member_count + 1`、系统消息、通知群主。
- 私聊：`POST /api/v1/chat/private` `{userId}`，好友之间复用已有 `PRIVATE` 房间或新建。
- 房间列表返回最后一条消息、未读数、成员头像、在线人数；群聊支持群公告。

### 3.5 消息与已读

- 发送：WebSocket `CHAT_SEND` → 服务端校验成员身份 → 投递 RabbitMQ → 消费者落库 → 推送给在线成员。REST `POST /api/v1/chat/rooms/{id}/messages` 作为降级与测试入口。
- 消息类型：文本、图片、文章卡片、系统消息。
- 已读：客户端在进入房间 / 滚动到底部时发送 `CHAT_READ {roomId, messageId}`；服务端更新 `last_read_message_id`、清零 Redis 未读、向房间广播 `CHAT_READ`。
- 已读展示：自己发送的消息下方显示「已读 N」，点击调用 readers 接口查看头像 / 昵称 / 已读时间。
- 群成员加入时 `last_read_message_id` 初始化为当前最后一条消息，避免历史消息全部未读。

### 3.6 文章分享

`POST /api/v1/chat/share-article`：

- `{articleId, roomId}`：校验文章已公开、当前用户是房间成员；写入 `ARTICLE` 消息。
- `{articleId, userId}`：校验好友关系；复用 / 创建私聊；写入 `ARTICLE` 消息，并给对方创建 `ARTICLE_SHARE` 通知。
- 消息以卡片形式展示标题、摘要、封面，点击跳转 `/journal/{slug}`。

### 3.7 通知中心

- 顶栏铃铛 + 未读数（Redis 计数，DB 兜底），点击打开右侧通知抽屉；`/notifications` 为完整列表。
- 通知写入 DB 后通过 RabbitMQ 推送；在线用户实时收到 `NOTIFICATION`。
- 管理端「通知管理」：创建 / 编辑 / 删除草稿，发布后向全部正常用户批量写入 `sys_notification` 并实时推送；支持撤回。
- 撤回语义：仅停止后续展示并禁止再次发布，**不回收已写入用户通知中心的记录**（管理端弹窗已明确提示）。
- 通知类型对应的操作：文章审核结果 → 创作中心；协作加入 → 创作中心；聊天室邀请 → 加入聊天室；公告 → 查看详情。

## 4. 后端接口

> 统一前缀 `/api/v1`；除标注「公开」外均需登录；管理端接口需 `ADMIN/SUPER_ADMIN`。

### 4.1 创作中心（登录）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/studio/articles` | 我的 / 协作文章分页，`status`、`keyword` |
| GET | `/studio/articles/{id}` | 详情（所有者 / 协作者） |
| POST | `/studio/articles` | 新建；`status=1` 表示提交审核 |
| PUT | `/studio/articles/{id}` | 编辑；所有者 / 协作者 |
| DELETE | `/studio/articles/{id}` | 删除；仅所有者 |
| POST | `/studio/articles/{id}/invite-code` | 生成 6 位邀请码（仅所有者） |
| POST | `/studio/articles/join` | 使用邀请码加入协作 |
| GET | `/studio/articles/{id}/collaborators` | 协作者列表 |
| DELETE | `/studio/articles/{id}/collaborators/{userId}` | 移除协作者（仅所有者） |

### 4.2 管理端文章审核

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/admin/articles/reviews` | 待审核 / 已拒绝分页 |
| POST | `/admin/articles/{id}/review` | `{pass:boolean, remark}` |

### 4.3 好友（登录）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/friends` | 好友列表（含在线状态） |
| GET | `/friends/requests` | 收到 / 发出的请求 |
| GET | `/friends/search?keyword=` | 搜索用户与关系状态 |
| POST | `/friends/requests` | `{keyword}` 发起请求 |
| POST | `/friends/requests/{id}/accept` | 接受 |
| POST | `/friends/requests/{id}/reject` | 拒绝 |
| DELETE | `/friends/{userId}` | 删除好友 |

### 4.4 聊天（登录）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/chat/rooms` | 我的聊天室列表 |
| POST | `/chat/rooms` | 创建群聊（≥3 人，好友校验） |
| GET | `/chat/rooms/{id}` | 房间详情 + 成员 + 在线状态 |
| GET | `/chat/rooms/{id}/messages?beforeId=&pageSize=` | 历史消息（倒序取，返回正序） |
| POST | `/chat/rooms/{id}/messages` | REST 发送（WS 降级） |
| POST | `/chat/rooms/{id}/read` | `{messageId}` 更新已读 |
| GET | `/chat/rooms/{id}/messages/{messageId}/readers` | 已读成员 |
| POST | `/chat/rooms/{id}/invite` | 群主邀请好友 |
| POST | `/chat/invites/{notificationId}/accept` | 接受入群邀请 |
| POST | `/chat/invites/{notificationId}/reject` | 拒绝入群邀请 |
| POST | `/chat/private` | `{userId}` 获取 / 创建私聊 |
| POST | `/chat/share-article` | `{articleId, roomId?, userId?}` |
| GET | `/chat/online?userIds=` | 批量在线状态 |

### 4.5 通知（登录）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/notifications` | 分页，`readStatus` |
| GET | `/notifications/recent` | 最近 10 条 |
| GET | `/notifications/unread-count` | 未读数 |
| POST | `/notifications/{id}/read` | 单条已读 |
| POST | `/notifications/read-all` | 全部已读 |

### 4.6 管理端通知

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/admin/notices` | 分页，`status`、`keyword` |
| POST | `/admin/notices` | 新建草稿 |
| GET / PUT / DELETE | `/admin/notices/{id}` | 详情 / 编辑 / 删除 |
| POST | `/admin/notices/{id}/publish` | 发布并推送全部用户 |
| POST | `/admin/notices/{id}/withdraw` | 撤回 |

### 4.7 通用文件上传（登录）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/files/upload-policy` | 申请上传凭证（图片 / 文章附件） |
| POST | `/files/local-upload` | 本地存储模式上传 |
| POST | `/files/complete` | 上传完成保存记录 |

## 5. WebSocket 协议

- 地址：`ws(s)://<host>/ws/chat?token=<Sa-Token>`；开发环境由 Vite 代理到 `localhost:8090`。
- 服务端 Netty 端口：`CHAT_WS_PORT`，默认 `8090`。
- 握手阶段校验 token 与用户状态；失败关闭连接（1008）。
- 客户端每 25s 发送 `PING`，服务端回 `PONG`；服务端 90s 无读事件关闭。
- 浏览器 WebSocket 无法自定义 Header，因此 token 通过 query 传递；Nginx 对 `/ws/` 关闭 access log，避免 token 落入日志。生产如需更高安全等级，可改为短期一次性 WS ticket。

统一帧格式：

```json
{ "type": "CHAT_SEND", "data": { }, "timestamp": 1760000000000 }
```

客户端 → 服务端：

| type | data | 说明 |
| --- | --- | --- |
| `PING` | - | 心跳 |
| `CHAT_SEND` | `{roomId, msgType, content, articleId?, clientMsgId}` | 发送消息 |
| `CHAT_READ` | `{roomId, messageId}` | 更新已读 |

服务端 → 客户端：

| type | data | 说明 |
| --- | --- | --- |
| `CONNECTED` | `{userId}` | 连接成功 |
| `PONG` | - | 心跳响应 |
| `CHAT_ACK` | `{clientMsgId}` | 消息已进入队列 |
| `CHAT_MESSAGE` | `ChatMessageVO` | 新消息 |
| `CHAT_READ` | `{roomId, userId, nickname, lastReadMessageId}` | 已读游标变化 |
| `NOTIFICATION` | `NotificationVO` | 新通知 |
| `ROOM_JOINED` | `{roomId, room}` | 邀请入群成功 |
| `ERROR` | `{message}` | 业务错误 |

## 6. RabbitMQ

- 开发环境 Docker：

```bash
docker run -d --name noframe-rabbitmq --hostname noframe-rabbitmq \
  -p 5672:5672 -p 15672:15672 \
  -e RABBITMQ_DEFAULT_USER=root \
  -e RABBITMQ_DEFAULT_PASS=123456 \
  -v noframe-rabbitmq-data:/var/lib/rabbitmq \
  --restart unless-stopped \
  rabbitmq:3.13-management
```

- 管理台：<http://localhost:15672>，`root / 123456`。
- Exchange / Queue（均 durable）：

| Exchange | Routing Key | Queue | 用途 |
| --- | --- | --- | --- |
| `noframe.chat.exchange` | `chat.persist` | `noframe.chat.persist.queue` | 聊天消息落库 + 推送 |
| `noframe.notify.exchange` | `notify.push` | `noframe.notify.push.queue` | 通知实时推送 |

- 消息使用 Jackson JSON 转换器，消息持久化（`deliveryMode=2`）。
- 发布失败时记录日志并同步降级处理，保证本地无 RabbitMQ 时核心功能仍可用；生产以 RabbitMQ 为准。
- 当前 WebSocket 会话注册表与 RabbitMQ 推送按**单实例**设计；多实例部署需要 Redis Pub/Sub 或每实例独立 fanout 队列，否则只有持有连接的实例能推送。

## 7. Redis

| Key | 类型 | 用途 |
| --- | --- | --- |
| `noframe:chat:online` | Set | 在线用户（连接 / 断开维护） |
| `noframe:chat:room:members:{roomId}` | Set | 房间成员 ID 缓存（10 分钟，成员变化时删除） |
| `noframe:chat:unread:{userId}:{roomId}` | String | 未读计数 |
| `noframe:notify:unread:{userId}` | String | 通知未读数 |
| `noframe:article:invite:{code}` | String | 邀请码 → articleId（7 天） |
| `noframe:friend:rate:{userId}` | String | 好友请求频率限制（可选） |

DB 为最终事实来源；Redis 读不到时回源数据库并回填。

## 8. 前台设计

整体沿用项目既有设计语言（深色画布 / 纸张色 / 酸性绿 / 余烬橙、Space Grotesk + JetBrains Mono、细描边、非对称网格），不引入新的 UI 组件库。

- 顶栏：搜索、通知铃铛（未读点）、聊天入口（未读点）、头像。
- `/chat`：Telegram 式三栏布局；左侧房间列表 + 好友 / 新建群；中间消息流 + 输入框；右侧信息抽屉（成员、群公告、邀请好友、已读详情）。移动端折叠为列表 / 会话两级。
- `/studio`：创作工作台；文章状态（草稿 / 待审核 / 已通过 / 已拒绝）、邀请码卡片、协作者列表。
- 编辑器：复用 `md-editor-v3`，图片上传走 `/files/*`，支持链接、表格、代码块；提交审核前展示状态提示。
- 通知抽屉：类型图标、未读高亮、邀请操作按钮、全部已读；点击跳转对应业务页面。
- 分享：文章详情「分享」→ 选择聊天室 / 好友 → 发送卡片消息。

## 9. 管理端

- `文章审核`：待审核列表、正文预览抽屉、通过 / 拒绝（填写意见）、审核记录。
- `通知管理`：公告 / 通知列表、新建 / 编辑、发布 / 撤回、查看送达范围。
- 菜单与路由：`内容管理 → 文章审核`、`运营管理 → 通知管理`。
- 保持 Naive UI + 既有 `--a-*` 设计变量。

## 10. 部署与启动

1. 启动基础依赖：

```bash
docker compose -f deploy/docker-compose.dev.yml up -d
```

`docker-compose.dev.yml` 新增 RabbitMQ 服务（root / 123456、持久化 volume、15672 管理台）。

2. 执行迁移（已有库）：

```bash
docker exec -i noframe-mysql mysql -uroot -proot123456 noframe < database/migration/20261211_social_realtime.sql
```

3. 后端环境变量（`noframe-server/.env`）：

```properties
RABBITMQ_HOST=localhost
RABBITMQ_PORT=5672
RABBITMQ_USERNAME=root
RABBITMQ_PASSWORD=123456
CHAT_WS_PORT=8090
CHAT_WS_ENABLED=true
```

4. 启动后端、前台、管理端：

```bash
cd noframe-server && mvn spring-boot:run
cd noframe-web && npm run dev
cd noframe-admin && npm run dev
```

5. Vite 将 `/ws` 代理到 `ws://localhost:8090`；生产 Nginx 增加 `/ws/` 的 Upgrade 转发。

## 11. 验收清单

- [ ] 普通用户可创建文章、插入图片与链接、保存草稿、提交审核。
- [ ] 管理员可通过 / 拒绝文章，作者收到通知；公开列表只展示审核通过的文章。
- [ ] 所有者生成 6 位邀请码，另一用户加入后可共同编辑，所有者收到通知。
- [ ] 三个及以上好友可创建聊天室；两人无法创建。
- [ ] 群主可从右上角菜单邀请好友，被邀请者在通知中心点击加入。
- [ ] Netty WebSocket 连接、断线重连、心跳、在线状态正常。
- [ ] 消息经 RabbitMQ 落库并实时推送；RabbitMQ 管理台可见队列。
- [ ] 群聊已读游标实时同步，点击「已读 N」可查看已读成员。
- [ ] 文章可分享到聊天室 / 私聊，卡片可跳转文章详情。
- [ ] 通知中心未读数、已读、全部已读、邀请操作正常。
- [ ] 管理端可发布公告，在线用户实时收到、离线用户登录后可见。
- [ ] `mvn -q compile`、`mvn -q test`、两个前端 `npm run build` 通过。
