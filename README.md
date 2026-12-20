<div align="center">

<img src="design/app-icon/noframe-icon/noframe-icon.preview.png" width="96" alt="NOFRAME 应用图标" />

# NOFRAME

**个人数字实验室 · 不止于博客**

在代码、设计与实验之间，构建一个不设边界的数字世界。

[![Java](https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Vue](https://img.shields.io/badge/Vue-3.5-42B883?logo=vuedotjs&logoColor=white)](https://vuejs.org/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5.9-3178C6?logo=typescript&logoColor=white)](https://www.typescriptlang.org/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?logo=mysql&logoColor=white)](https://www.mysql.com/)
[![Redis](https://img.shields.io/badge/Redis-7-DC382D?logo=redis&logoColor=white)](https://redis.io/)
[![RabbitMQ](https://img.shields.io/badge/RabbitMQ-3.13-FF6600?logo=rabbitmq&logoColor=white)](https://www.rabbitmq.com/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)](https://docs.docker.com/compose/)
[![MCP](https://img.shields.io/badge/MCP-Server-6E56CF)](noframe-mcp/README.md)
[![npm](https://img.shields.io/npm/v/noframe-mcp?logo=npm&color=CB3837)](https://www.npmjs.com/package/noframe-mcp)
[![License](https://img.shields.io/badge/license-MIT-green)](LICENSE)
[![CI](https://github.com/yaoqianxu-ll/noframe/actions/workflows/ci.yml/badge.svg)](https://github.com/yaoqianxu-ll/noframe/actions/workflows/ci.yml)
[![PRs Welcome](https://img.shields.io/badge/PRs-welcome-brightgreen)](https://github.com/yaoqianxu-ll/noframe/issues)

[架构设计](docs/architecture.md) · [快速开始](#-快速开始) · [部署指南](docs/deployment-guide.md) · [问题反馈](https://github.com/yaoqianxu-ll/noframe/issues)

</div>

---

NOFRAME 是一套面向个人开发者的数字内容平台：博客前台、创作中心、实时社交、管理后台与 Spring Boot 后端，覆盖写作、发布、互动、审核、通知与内容运营的完整链路。

它同时也是一个「可被外部世界读到」的站点：支持 Webmention、动态分享卡片，并提供 MCP Server，让外部 AI 客户端可以直接检索和阅读站内内容。

## 目录

- [在线站点](#在线站点)
- [为什么是 NOFRAME](#为什么是-noframe)
- [界面预览](#界面预览)
- [功能特性](#功能特性)
- [技术栈](#技术栈)
- [系统架构](#系统架构)
- [快速开始](#-快速开始)
- [构建与测试](#构建与测试)
- [生产部署](#生产部署)
- [目录结构](#目录结构)
- [文档索引](#文档索引)
- [开发规范](#开发规范)
- [参与贡献](#参与贡献)
- [Star History](#star-history)
- [许可证](#许可证)

## 在线站点

- 博客前台：https://noframe.bikeshare.online
- 管理后台：https://nofadmin.bikeshare.online

## 为什么是 NOFRAME

> 大多数个人博客长着同一张脸：文章列表 + 侧边栏 + 分页。
> NOFRAME 想验证另一种可能——让个人站点本身，也成为一件作品。

- **打破模板**：非对称布局、实验性排版、VueBits 着色器动效，首页不是列表，而是有呼吸感的空间。
- **内容不止文章**：文章、作品、实验室、笔记、代码片段与提问箱各自独立，又有专栏、相册、归档、留言板与友链，共享同一套标签与搜索体系。
- **阅读是可交互的**：正文可以直接跑代码、划词问 AI、划线批注，也可以交给浏览器「听」。
- **社区是活的**：好友、私信、群聊、已读回执、通知中心，基于 Netty 长连接与 RabbitMQ 构建。
- **AI 是住客**：站内 RAG 问答、写作 / 整理 Agent、AI 摘要与标签建议；外部 AI 也能通过 MCP Server 读取站点。
- **对开放网络友好**：Webmention 接收与发送、动态 OG 分享图、RSS / Atom / Sitemap，让站点不只是孤岛。
- **一个人也能维护**：Docker Compose 一键起站，Flyway 管理迁移，文档覆盖需求、架构、数据库、API、部署与安全检查。

## 界面预览

| 博客前台 · 暗色主题 | 博客前台 · 亮色主题 |
| :---: | :---: |
| <img src="docs/images/home-dark.jpg" width="440" alt="博客前台暗色主题" /> | <img src="docs/images/home-light.jpg" width="440" alt="博客前台亮色主题" /> |
| **文章详情 · 目录 / 阅读进度 / 代码高亮** | **实时聊天 · 好友 / 群聊 / 已读回执** |
| <img src="docs/images/article.jpg" width="440" alt="文章详情页" /> | <img src="docs/images/chat.jpg" width="440" alt="聊天界面" /> |
| **管理后台 · 仪表盘 / ECharts 统计** | **移动端 · 响应式布局** |
| <img src="docs/images/admin.jpg" width="440" alt="管理后台仪表盘" /> | <img src="docs/images/mobile.jpg" width="200" alt="移动端首页" /> |

## 功能特性

### 博客前台

- **创意首页**：VueBits 风格的极光、光轨、星速、点击火花与流光文字，暗色 / 亮色双主题，移动端自动降级。
- **阅读体验**：Markdown 渲染、代码高亮、KaTeX 公式、Mermaid 图表、文章目录、阅读进度、上下篇导航、相关文章推荐、专栏归属与系列目录。
- **可交互正文**：
  - 代码块「运行」：`js` / `html` 代码在 `sandbox="allow-scripts"` iframe 中执行，捕获 console 输出；
  - 划词工具条：选中正文即可「问 AI」或「划线批注」；
  - 听文章：浏览器语音合成朗读正文，支持播放 / 暂停 / 语速 / 音色与进度；
  - 我的批注：按文本偏移高亮，支持查看、编辑与删除。
- **内容矩阵**：文章（Journal）、作品（Works）、实验室（Lab，可玩化沙箱）、笔记（Notes，双链 + 知识图谱）、代码片段（Snippets）、专栏（Series）、相册（Gallery，灯箱浏览）、归档（Archive，按年月时间线）、留言板（Guestbook）、提问箱（Questions，匿名提问 / 站长回答）、友链（Links）、关于（About）、数据面板（Stats / Now）、离线阅读（Offline）、小工具（Tools）、灵感箱（Inspiration，一句话 / 链接 / 图片随手记录，AI 扩成写作提纲）。
- **PWA**：可安装到桌面，支持系统分享目标把链接与图片直接存进灵感箱，离线缓存与 Web Push 保持可用。
- **全站检索**：基于 Elasticsearch 的文章 / 笔记 / 作品全文检索，支持类型筛选、命中高亮，异常时自动回退 MySQL；`Cmd/Ctrl + K` 命令面板可快速跳转、切主题、随机读文章并实时搜索。
- **互动能力**：邮箱验证码注册 / 登录、第三方 OAuth 登录、评论与回复（Markdown、表情、@好友选择与高亮）、留言板（站长回复）、提问箱、友链申请、点赞、收藏、个人中心。
- **订阅更新**：可订阅专栏或标签，新文章发布时收到站内通知。
- **实时社交**：好友申请、私信、群聊、群主邀请、已读回执（可查看谁已读）、通知中心；页脚展示「此刻在线」人数与正在读的文章。
- **个人名片**：个人主页可生成暖纸档案风分享卡，带纸张微动与橡皮章动画，支持下载 PNG、复制链接与系统分享，卡片内置可扫码进入站点的二维码。
- **站内 AI**：AI 助手问答（语义检索 + 站内 RAG）、写作 / 整理 Agent 工作台。

### 创作中心

- 浏览器内 Markdown 写作（md-editor-v3），草稿自动保存、版本历史 diff 与回滚、图片 / 链接插入与实时预览。
- 文章提交审核 → 管理员审核 → 发布，支持预约发布；普通用户与管理员权限严格隔离。
- 6 位邀请码协作，文章可一键分享到聊天会话。
- 专栏归属与专栏内排序，文章 AI 摘要 / SEO 描述 / 标签建议一键生成并回填。
- 发布前 AI 审稿：从错别字、标题、SEO 与可读性四个维度打分并给出修改建议。
- 内容迁移：Markdown / ZIP 全量导出（含 YAML frontmatter），支持 Obsidian 仓库 ZIP 导入为草稿。

### 管理后台

- **可视化仪表盘**：ECharts 访问趋势、内容分布、文章访问排行、最近评论、用户与操作动态。
- **内容管理**：文章、文章审核、分类、标签、作品、实验室、笔记、专栏、相册（含照片管理）、代码片段。
- **运营管理**：Banner（拖拽排序、定时上下线）、评论审核、留言板审核与站长回复、提问箱回答与审核、Webmention 审核、友链审核、通知公告、Newsletter 周报。
- **审核中心**：统一审核工作台集中处理文章、头像、评论、留言与友链；审核 / 申请 / 注册事件经 RabbitMQ + Netty WebSocket 实时推送，右上角铃铛 + toast 直达对应页面。
- **用户与文件**：用户管理、角色调整、头像审核、文件管理（引用检查）。
- **系统设置**：站点配置、邮件 / OSS 配置、前台导航、后台动态菜单、登录与操作日志、Agent 审计、数据备份与导出、代理节点、站长日报（每日访问量 / 热门文章 / 待审内容 / 异常，站内通知 + 邮件）。

### 通知与邮件

- **站内通知**：用户通知（审核结果、评论回复、@ 提醒、专栏 / 标签订阅更新、点赞、协作邀请、聊天邀请等）+ 管理端审核通知，统一走 RabbitMQ 异步投递与 Netty WebSocket 实时推送。
- **审核邮件**：文章 / 头像 / 评论 / 留言 / 提问 / 友链等待审核事件，异步发送到管理员绑定邮箱。
- **用户邮件**：评论 / 留言审核结果、留言收到站长回复时邮件通知用户；全部邮件使用统一的「暖纸编辑风」模板，自动适配移动端。
- **订阅推送**：Newsletter 周报（邮件 + 异步队列）、PWA Web Push、文章发布 Webhook（飞书 / 钉钉）。

### 开放网络与集成

- **Webmention**：接收外部站点的提及 / 回复 / 点赞 / 转发，自动抓取验证并在文章页展示；文章发布时异步向外链发现并发送 Webmention。页面 `<head>` 声明接收端点，方便外部自动发现。
- **ActivityPub**：提供 WebFinger、Actor、Outbox、Followers 与带 HTTP Signature 验签的 Inbox，Mastodon 等联邦宇宙实例可直接搜索并关注站点，新文章发布会向关注者投递 Create 活动。
- **动态 OG 分享图**：`/api/v1/og/article/{slug}.png` 用 Java2D 实时生成 1200×630 分享卡片（标题 / 摘要 / 作者 / 日期 / 分类），无封面文章自动作为 `og:image`。
- **MCP Server**：`noframe-mcp/` 提供 stdio MCP 服务，已发布到 npm（[`noframe-mcp`](https://www.npmjs.com/package/noframe-mcp)，`npx -y noframe-mcp` 即可使用）；外部 AI 客户端可搜索站点、读取文章 / 笔记 / 专栏 / 作品 / 实验室。
- **Feed 与 SEO**：SSR 预渲染、Sitemap / Robots、RSS / Atom、页面级 meta 与 JSON-LD。

### 基础设施

- Sa-Token 权限体系、TOTP 两步验证、Redis 验证码 / 缓存 / 接口限流、BCrypt 密码存储。
- 阿里云 OSS 直传（未配置时回退本地存储）、OSS 缩略图与响应式 `srcset`、文件引用检查、访问统计与阅读数据（时长 / 完读率）。
- Netty WebSocket 长连接、RabbitMQ 异步消息、Flyway 版本化迁移、Docker / Nginx / HTTPS。
- 工程保障：GitHub Actions CI / Playwright E2E / Lighthouse 预算、Actuator + Prometheus + Grafana 可观测性、备份与还原演练。

## 技术栈

| 层 | 技术选型 |
| --- | --- |
| 博客前台 `noframe-web` | Vue 3 · TypeScript 5.9 · Vite 6 · Tailwind CSS · shadcn-vue 风格组件 · VueBits / Three.js 动效 · Pinia · Playwright 预渲染 · html-to-image |
| 管理后台 `noframe-admin` | Vue 3 · TypeScript 5.9 · Vite 6 · Naive UI · ECharts · Iconify · Pinia |
| 后端服务 `noframe-server` | Java 17 · Spring Boot 3.5 · MyBatis-Plus · Flyway · Easy-Es · Sa-Token · Spring Validation · SpringDoc · Netty · RabbitMQ · 阿里云 OSS SDK · ZXing |
| MCP Server `noframe-mcp` | Node.js · @modelcontextprotocol/sdk · Zod · stdio transport |
| 数据与中间件 | MySQL 8 · Redis 7 · RabbitMQ 3.13 · Elasticsearch 7.17 |
| 部署运维 | Docker Compose · Nginx · HTTPS · Shell 备份脚本 |

## 系统架构

```mermaid
flowchart TB
    Client["浏览器 / 移动端"] --> Nginx["Nginx · HTTPS"]
    Nginx --> Web["noframe-web<br/>Vue 3 · Vite · Tailwind"]
    Nginx --> Admin["noframe-admin<br/>Vue 3 · Naive UI"]
    Web -- "/api/v1" --> Server["noframe-server<br/>Spring Boot 3 · Sa-Token"]
    Admin -- "/api/v1/admin" --> Server
    Web <-->|"WebSocket :8090"| Netty["Netty 长连接<br/>聊天 / 通知"]
    Admin <-->|"WebSocket :8090"| Netty
    Netty -- 内部推送 --> Server
    Server --> MySQL[("MySQL 8<br/>业务数据")]
    Server --> Redis[("Redis 7<br/>缓存 / 验证码 / 限流 / 在线状态")]
    Server --> MQ[("RabbitMQ<br/>聊天 / 通知 / 邮件 / 周报")]
    Server --> ES[("Elasticsearch 7.17<br/>全文检索 / 向量检索")]
    Server --> OSS[("阿里云 OSS<br/>图片 / 文件")]
    Server --> LLM["AI Provider<br/>Chat / Embedding"]
    Server --> OG["OG / 二维码<br/>Java2D · ZXing"]
    MCP["noframe-mcp<br/>MCP Server"] -- "公开 API" --> Server
    ExternalAI["外部 AI 客户端"] -- "MCP stdio" --> MCP
```

后端严格分层：`Controller` 只做参数校验与编排，业务规则收敛在 `Service`，数据访问由 `Mapper` 完成；DTO / VO / Entity 分离，关键业务使用 `@Transactional`。接口统一前缀 `/api/v1`，后台接口统一 `/api/v1/admin`，返回结构统一为 `{ code, message, data }`。

## 🚀 快速开始

### 环境要求

| 依赖 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 17+ | 后端运行环境 |
| Node.js | 22+ | 前台、后台与 MCP 构建（CI 使用 24） |
| MySQL | 8.0+ | 业务数据库 `noframe` |
| Redis | 7+ | 验证码、缓存、会话、限流、在线状态 |
| RabbitMQ | 3.13+ | 异步消息（聊天 / 通知 / 邮件 / 周报） |
| Elasticsearch | 7.17.28 | 全文检索与向量检索（未启动时自动回退 MySQL） |
| Docker | 可选 | 一键启动本地依赖 |

### 1. 启动基础依赖

```bash
docker compose -f deploy/docker-compose.dev.yml up -d
```

该编排会启动 MySQL、Redis、RabbitMQ、Elasticsearch，并自动导入 `database/schema.sql` 与 `database/init-data.sql`。
RabbitMQ 管理台：<http://localhost:15672>（`root / 123456`）。

使用已有 MySQL 时，手动初始化空库：

```bash
mysql -uroot -p < database/schema.sql
mysql -uroot -p < database/init-data.sql
```

> 已有数据库升级无需手动执行脚本：后端启动时 Flyway 会自动应用 `noframe-server/noframe-bootstrap/src/main/resources/db/migration` 下的迁移文件（`V<时间戳>__说明.sql`），新表与菜单会自动补齐。`database/migration/` 为历史手工脚本，仅作留档。

### 2. 启动后端

```bash
cd noframe-server
cp .env.example .env   # 填写本地 MySQL / Redis / 邮件 / OSS 配置
mvn -q -DskipTests package
java -jar noframe-bootstrap/target/noframe-server-1.0.0.jar
```

| 服务 | 地址 |
| --- | --- |
| 业务 API | <http://localhost:8080> |
| Swagger UI | <http://localhost:8080/swagger-ui.html> |
| 管理指标 | <http://localhost:8081/actuator/prometheus> |
| WebSocket | `ws://localhost:8090/ws/chat?token=<token>` |
| Elasticsearch | <http://localhost:9200> |

> `.env` 已被 Git 忽略，本地密码不会提交；系统环境变量优先级更高。邮件默认关闭（`MAIL_ENABLED=false`），OSS 未配置密钥时自动回退本地存储，可按需开启。
> Elasticsearch 未启动时 `/api/v1/search` 自动回退 MySQL 模糊检索；设置 `EASY_ES_ENABLED=false` 可完全关闭 Easy-Es。

### 3. 启动前台与后台

```bash
# 博客前台
cd noframe-web && npm install && npm run dev     # http://localhost:5173

# 管理后台
cd noframe-admin && npm install && npm run dev   # http://localhost:5174
```

前台与后台的开发服务器都已代理 `/api`、`/uploads` 与 `/ws`，无需额外配置跨域。

### 4. 可选：启动 MCP Server

```bash
cd noframe-mcp && npm install && npm start
```

默认连接 `https://noframe.bikeshare.online`，可通过 `NOFRAME_API_BASE` 指向本地或其他站点。Claude Desktop / Alma 的配置示例见 [noframe-mcp/README.md](noframe-mcp/README.md)。

### 默认账号

| 端 | 账号 | 密码 | 角色 |
| --- | --- | --- | --- |
| 管理后台 | `admin` | `admin123` | 超级管理员 |
| 博客前台 | `demo` 或 `demo@noframe.local` | `Demo@123456` | 普通用户 |
| 博客前台 | `alice` / `bob`（`*@noframe.local`） | `Demo@123456` | 普通用户（聊天演示） |

> 前台密码登录支持用户名或邮箱；用户名与昵称相互独立，可在个人中心通过邮箱验证码修改。
> 以上账号仅用于本地开发，生产环境务必第一时间修改。

## 构建与测试

```bash
# 后端
cd noframe-server && mvn test && mvn -DskipTests package

# 前台 / 后台
cd noframe-web && npm run build
cd noframe-admin && npm run build

# MCP Server 冒烟（需能访问目标站点）
cd noframe-mcp && npm install && npm start

# 可选：SEO 预渲染（需后端已启动）
cd noframe-web && npm run prerender

# E2E（需后端、前台 5173、后台 5174 已启动）
cd noframe-web && npx playwright install chromium && npm run test:e2e
# 若本地 admin 已开启两步验证，额外传入密钥：
# E2E_ADMIN_TOTP_SECRET=<Base32 密钥> npm run test:e2e
```

> **Lighthouse 是什么**：Google 开源的 Web 质量审计工具，用真实浏览器打开页面，从性能、无障碍、最佳实践、SEO 四个维度打分（0–100）。CI 每晚对首页跑一次并生成 HTML / JSON 报告，阈值见 `noframe-web/.lighthouserc.cjs`；它不影响站点运行，是发布前的质量参考。

## 生产部署

```bash
cd deploy
cp .env.example .env    # 填写域名、数据库、OSS、证书等配置
docker compose --env-file .env up -d --build
```

Nginx 同时托管前台与后台，HTTPS 证书与备份策略见文档：

- [部署指南](docs/deployment-guide.md)
- [安全检查清单](docs/security-checklist.md)

> OG 分享图依赖容器内中文字体，`noframe-server/Dockerfile` 已安装 `fonts-noto-cjk`；重建镜像后生效。

## 目录结构

```text
noframe/
├── noframe-web/        # 博客前台（Vue 3 · 预渲染脚本）
├── noframe-admin/      # 管理后台（Vue 3 · Naive UI）
├── noframe-server/     # Spring Boot 多模块后端
│   ├── noframe-common/       # 公共基础（返回体、异常、分页、限流、工具）
│   ├── noframe-media/        # 相册、实验室
│   ├── noframe-core/         # 核心业务（用户认证、文章专栏、笔记、项目、搜索、AI、通知、站点、统计、二维码等）
│   ├── noframe-content/      # 归档、Newsletter
│   ├── noframe-community/    # 留言板、提问箱、友链、互动
│   ├── noframe-agent/        # 写作 / 整理 Agent
│   ├── noframe-system/       # 前后台菜单、备份、代理、安全
│   └── noframe-bootstrap/    # 启动入口、配置与 Flyway 迁移
├── noframe-mcp/        # MCP Server（Node.js · stdio）
├── database/           # schema.sql / init-data.sql / 历史迁移留档
├── deploy/             # Docker Compose · Nginx · 备份脚本
├── docs/               # 需求、架构、数据库、API、部署、SEO 文档
├── ALMA.md             # 项目智能体（Alma）协作规则与部署经验
├── LICENSE             # MIT 开源协议
└── README.md
```

## 文档索引

| 文档 | 内容 |
| --- | --- |
| [需求规格](docs/requirements.md) | 角色、模块、页面与验收标准 |
| [架构设计](docs/architecture.md) | 总体架构、工程划分、后端分层 |
| [数据库设计](docs/database-design.md) | 表结构、索引、字段约定 |
| [API 设计](docs/api-design.md) | 接口分组、参数与返回约定 |
| [前端开发指南](docs/frontend-guide.md) | 前台 / 后台目录与组件规范 |
| [后端开发指南](docs/backend-guide.md) | 分包、分层、异常与权限处理 |
| [OSS 文件服务](docs/oss-guide.md) | 直传签名、Bucket 与 CDN 配置 |
| [SEO 方案](docs/seo-plan.md) | 预渲染、Sitemap、结构化数据 |
| [部署指南](docs/deployment-guide.md) | Docker、Nginx、HTTPS、备份 |
| [安全检查清单](docs/security-checklist.md) | 上线前安全项逐条核对 |
| [社交与实时方案](docs/social-realtime-plan.md) | 好友、聊天、已读回执实现细节 |
| [全站检索方案](docs/search-plan.md) | Easy-Es 索引模型、同步、高亮与降级策略 |
| [语义检索与 RAG](docs/ai-rag-plan.md) | 向量索引、混合召回、站内问答与模型配置 |
| [写作 / 整理 Agent](docs/ai-agent-plan.md) | 工具调用、预览确认与写操作审计 |
| [实验室可玩化](docs/lab-playground-plan.md) | 沙箱运行、参数面板、文章嵌入与访客工具集 |
| [增长与写作体验功能](docs/growth-features-plan.md) | 灵感箱、站长日报、内容迁移、AI 审稿、图片优化、PWA 与 ActivityPub |
| [MCP Server](noframe-mcp/README.md) | 外部 AI 客户端接入与工具清单 |
| [项目展示文案](docs/vibecoding-work-showcase.md) | Vibe Coding 项目展示与过程记录 |

## 开发规范

- 接口统一前缀 `/api/v1`，后台接口 `/api/v1/admin`，返回结构 `{ code, message, data }`。
- 数据表统一使用 `create_time` / `update_time`，由 MyBatis-Plus 自动填充。
- DTO / VO / Entity 分离；Controller 只做校验与编排，业务逻辑在 Service，数据访问在 Mapper。
- 数据库变更统一写 Flyway 迁移并同步 `database/schema.sql`、`database/init-data.sql`。
- 密码使用 BCrypt 存储；所有密码、邮件授权码、OSS Secret 通过环境变量或 `noframe-server/.env` 注入，禁止提交。
- 普通用户不能获得管理员权限，角色变更必须经服务端校验。
- 提交信息使用中文，格式类似 `feat: 新增后台菜单管理` / `fix: 修复聊天时间显示`，一个功能点一次提交。

详见 [CLAUDE.md](CLAUDE.md) / [AGENTS.md](AGENTS.md) / [ALMA.md](ALMA.md)。

## 参与贡献

欢迎 Issue 与 Pull Request。建议流程：

1. Fork 仓库并从 `main` 切出功能分支，例如 `feat/full-text-search`。
2. 遵循 `CLAUDE.md` 中的技术栈与分层规范，不额外引入框架。
3. 提交前跑通对应端的构建与测试（`mvn test`、`npm run build`）。
4. 提交信息使用中文并保持单一职责，PR 描述中说明动机与验证方式。

## Star History

<a href="https://www.star-history.com/?repos=yaoqianxu-ll%2Fnoframe&type=date&legend=top-left">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=yaoqianxu-ll/noframe&type=date&theme=dark&legend=top-left" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=yaoqianxu-ll/noframe&type=date&legend=top-left" />
   <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=yaoqianxu-ll/noframe&type=date&legend=top-left" />
 </picture>
</a>

## 许可证

本项目基于 [MIT License](LICENSE) 开源。

Copyright © 2026 yaoqianxu
