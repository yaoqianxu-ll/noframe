# NOFRAME · 个人数字实验室

NOFRAME 是一套面向个人开发者的数字内容平台：不止是博客，而是可以长期维护、持续扩展的个人数字内容基础设施。

仓库：<https://github.com/yaoqianxu-ll/noframe>

## 功能

- **博客前台**：创意首页、VueBits 风格大屏动效（极光 / 光轨 / 星速 / 点击火花 / 流光文字）、明暗主题切换、文章列表 / 详情、Markdown 渲染、代码高亮、目录、阅读进度、作品、实验室、笔记、关于、搜索、响应式布局
- **互动系统**：邮箱注册 / 登录、评论与回复、点赞、收藏、个人中心、评论审核
- **创作中心**：用户写文章（复用 md-editor-v3）、图片 / 链接、草稿、提交审核、管理员审核、6 位邀请码协作、文章分享到聊天
- **社交实时**：好友、私信、群聊 / 聊天室、Netty WebSocket、群主邀请、已读回执（可查看谁已读）、通知中心、管理端公告发布
- **管理后台**：明暗主题切换、仪表盘（ECharts）、文章 / 分类 / 标签 / 作品 / 实验室 / 笔记、Markdown 编辑器、图片上传、Banner 拖拽排序与定时上下线、评论审核、用户与角色、文件管理、邮件 / OSS 配置、登录 / 操作日志
- **基础设施**：Sa-Token 权限、邮箱验证码（Redis）、OSS 直传、文件引用检查、访问统计、动态 SEO、Sitemap / Robots、RabbitMQ 消息队列、Redis 缓存、Netty 长连接、Docker / Nginx / HTTPS、数据库备份

## 技术栈

| 工程 | 说明 | 技术 |
| --- | --- | --- |
| `noframe-web` | 博客前台 | Vue 3 · TypeScript · Vite · Tailwind CSS · VueBits 风格动画 · shadcn-vue 风格组件 |
| `noframe-admin` | 管理后台 | Vue 3 · TypeScript · Vite · Naive UI · ECharts · Iconify |
| `noframe-server` | 后端服务 | Java 17 · Spring Boot 3 · MyBatis-Plus · MySQL 8 · Redis · Sa-Token · Netty · RabbitMQ |
| `database` | 数据库脚本 | schema.sql / init-data.sql / migration |
| `deploy` | 部署 | Docker Compose · Nginx · HTTPS · 备份脚本 |

## 目录结构

```text
noframe/
├── noframe-web/        # 博客前台（含预渲染脚本）
├── noframe-admin/      # 管理后台
├── noframe-server/     # Spring Boot 后端
├── database/           # 数据库初始化脚本
├── deploy/             # Docker / Nginx / 备份
├── docs/               # 需求、架构、数据库、API、部署、SEO 文档
└── README.md
```

## 本地开发

### 1. 基础依赖

```bash
docker compose -f deploy/docker-compose.dev.yml up -d
```

开发编排同时启动 MySQL、Redis、RabbitMQ。RabbitMQ 管理台：<http://localhost:15672>（`root / 123456`）。

或使用已有 MySQL / Redis / RabbitMQ。MySQL 需创建数据库 `noframe` 并导入：

```bash
mysql -uroot -p < database/schema.sql
mysql -uroot -p < database/init-data.sql
```

已有数据库升级时执行：

```bash
mysql -uroot -p noframe < database/migration/20261211_social_realtime.sql
mysql -uroot -p noframe < database/migration/20261212_chat_private_key.sql
```

### 2. 后端

```bash
cd noframe-server
cp .env.example .env   # 填写本地 MySQL / Redis / 邮件 / OSS 配置
mvn spring-boot:run
```

> `.env` 已被 Git 忽略，本地密码不会提交；也支持直接用系统环境变量覆盖。

- 服务：http://localhost:8080
- Swagger：http://localhost:8080/swagger-ui.html
- Netty WebSocket：`ws://localhost:8090/ws/chat?token=<token>`（前台开发服务器已代理 `/ws`）
- 环境变量：`.env.example` 已包含 `RABBITMQ_*` 与 `CHAT_WS_PORT`

### 3. 前台

```bash
cd noframe-web
npm install
npm run dev      # http://localhost:5173
```

### 4. 管理后台

```bash
cd noframe-admin
npm install
npm run dev      # http://localhost:5174
```

## 默认账号

| 端 | 账号 | 密码 | 角色 |
| --- | --- | --- | --- |
| 管理后台 | `admin` | `admin123` | 超级管理员 |
| 博客前台 | `demo` 或 `demo@noframe.local` | `Demo@123456` | 普通用户 |
| 博客前台 | `alice` / `bob`（`*@noframe.local`） | `Demo@123456` | 普通用户（聊天演示） |

> 博客前台密码登录支持用户名或邮箱；用户名与昵称相互独立，用于登录，可在个人中心通过邮箱验证码修改。

> 仅用于本地开发，生产环境必须立即修改。

## 构建与测试

```bash
# 后端
cd noframe-server && mvn test && mvn -DskipTests package

# 前台 / 后台
cd noframe-web && npm run build
cd noframe-admin && npm run build

# 可选：SEO 预渲染（需后端运行）
cd noframe-web && npm run prerender
```

## 生产部署

```bash
cd deploy
cp .env.example .env
# 编辑 .env 与 Nginx 证书
docker compose --env-file .env up -d --build
```

详见 [部署指南](docs/deployment-guide.md) 与 [安全检查清单](docs/security-checklist.md)。

## 文档

- [需求规格说明书](docs/requirements.md)
- [架构设计](docs/architecture.md)
- [数据库设计](docs/database-design.md)
- [API 设计](docs/api-design.md)
- [前端开发指南](docs/frontend-guide.md)
- [后端开发指南](docs/backend-guide.md)
- [OSS 文件服务](docs/oss-guide.md)
- [SEO 方案](docs/seo-plan.md)
- [部署指南](docs/deployment-guide.md)
- [安全检查清单](docs/security-checklist.md)
- [社交与实时能力实现方案](docs/social-realtime-plan.md)

## 开发规范

详见 [CLAUDE.md](CLAUDE.md)。所有提交信息使用中文，每个功能点独立提交。
