<div align="center">

<img src="design/app-icon/noframe-icon/noframe-icon.preview.png" width="96" alt="NOFRAME 应用图标" />

# NOFRAME

**个人数字实验室 · 不止于博客**

在代码、设计与实验之间，构建一个不设边界的数字世界。

[![Java](https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Vue](https://img.shields.io/badge/Vue-3.5-42B883?logo=vuedotjs&logoColor=white)](https://vuejs.org/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5.6-3178C6?logo=typescript&logoColor=white)](https://www.typescriptlang.org/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?logo=mysql&logoColor=white)](https://www.mysql.com/)
[![Redis](https://img.shields.io/badge/Redis-7-DC382D?logo=redis&logoColor=white)](https://redis.io/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)](https://docs.docker.com/compose/)
[![CI](https://github.com/yaoqianxu-ll/noframe/actions/workflows/ci.yml/badge.svg)](https://github.com/yaoqianxu-ll/noframe/actions/workflows/ci.yml)
[![PRs Welcome](https://img.shields.io/badge/PRs-welcome-brightgreen)](https://github.com/yaoqianxu-ll/noframe/issues)

[架构设计](docs/architecture.md) · [快速开始](#-快速开始) · [部署指南](docs/deployment-guide.md) · [问题反馈](https://github.com/yaoqianxu-ll/noframe/issues)

</div>

---

NOFRAME 是一套面向个人开发者的数字内容平台，包含博客前台、创作中心、实时社交、管理后台与 Spring Boot 后端，覆盖从写作、发布、互动到内容运营的完整链路。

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
- [路线图](#路线图)
- [参与贡献](#参与贡献)
- [许可证](#许可证)

## 在线站点

- 博客前台：https://noframe.bikeshare.online
- 管理后台：https://nofadmin.bikeshare.online

## 为什么是 NOFRAME

> 大多数个人博客长着同一张脸：文章列表 + 侧边栏 + 分页。
> NOFRAME 想验证另一种可能——让个人站点本身，也成为一件作品。

- **打破模板**：非对称布局、实验性排版、VueBits 着色器动效，首页不是列表，而是有呼吸感的空间。
- **内容不止文章**：文章、作品、实验室、笔记四类内容各自独立，又共享同一套标签与搜索体系。
- **社区是活的**：好友、私信、群聊、已读回执、通知中心，基于 Netty 长连接与 RabbitMQ 构建。
- **一个人也能维护**：Docker Compose 一键起站，文档覆盖需求、架构、数据库、API、部署与安全检查。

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

- **创意首页**：VueBits 风格的极光、光轨、星速、点击火花与流光文字，暗色 / 亮色双主题。
- **阅读体验**：Markdown 渲染、代码高亮、文章目录、阅读进度、封面与标签、作者信息。
- **内容矩阵**：文章（Journal）、作品（Works）、实验室（Lab）、笔记（Notes）、关于（About）与基于 Elasticsearch 的全站全文检索。
- **互动能力**：邮箱验证码注册 / 登录、评论与回复、点赞、收藏、个人中心。
- **实时社交**：好友申请、私信、群聊、群主邀请、已读回执（可查看谁已读）、通知中心。

### 创作中心

- 浏览器内 Markdown 写作（md-editor-v3），支持草稿、图片 / 链接插入与预览。
- 文章提交审核 → 管理员审核 → 发布，普通用户与管理员权限严格隔离。
- 6 位邀请码协作，文章可一键分享到聊天会话。

### 管理后台

- **可视化仪表盘**：ECharts 访问趋势、内容分布、文章访问排行、最近评论。
- **内容管理**：文章、分类、标签、作品、实验室、笔记、Banner 拖拽排序与定时上下线。
- **运营管理**：评论审核、通知公告、头像审核、文件管理。
- **系统配置**：用户与角色、邮件 / OSS 配置、前台导航、后台动态菜单、登录与操作日志。

### 基础设施

- Sa-Token 权限体系、Redis 验证码与缓存、阿里云 OSS 直传、文件引用检查、访问统计。
- 动态 SEO：SSR 预渲染、Sitemap / Robots、页面级 meta 注入。
- Netty WebSocket 长连接、RabbitMQ 异步消息、Docker / Nginx / HTTPS、数据库备份脚本。
- 工程保障：GitHub Actions CI / Playwright E2E / Lighthouse 预算、Actuator + Prometheus + Grafana 可观测性、Flyway 迁移、备份还原演练、TOTP 两步验证与接口限流。

## 技术栈

| 层 | 技术选型 |
| --- | --- |
| 博客前台 `noframe-web` | Vue 3 · TypeScript · Vite 6 · Tailwind CSS · shadcn-vue 风格组件 · VueBits 动效 · Pinia · Playwright 预渲染 |
| 管理后台 `noframe-admin` | Vue 3 · TypeScript · Vite 6 · Naive UI · ECharts · Iconify · Pinia |
| 后端服务 `noframe-server` | Java 17 · Spring Boot 3.3 · MyBatis-Plus · Easy-Es · Sa-Token · Spring Validation · SpringDoc · Netty · RabbitMQ · 阿里云 OSS SDK |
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
    Netty -- 内部 RPC / MQ --> Server
    Server --> MySQL[("MySQL 8<br/>业务数据")]
    Server --> Redis[("Redis 7<br/>缓存 / 验证码")]
    Server --> MQ[("RabbitMQ<br/>异步消息")]
    Server --> ES[("Elasticsearch 7<br/>全站全文检索")]
    Server --> OSS[("阿里云 OSS<br/>图片 / 文件")]
```

后端严格分层：`Controller` 只做参数校验与编排，业务规则收敛在 `Service`，数据访问由 `Mapper` 完成；DTO / VO / Entity 分离，关键业务使用 `@Transactional`。接口统一前缀 `/api/v1`，后台接口统一 `/api/v1/admin`，返回结构统一为 `{ code, message, data }`。

## 🚀 快速开始

### 环境要求

| 依赖 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 17+ | 后端运行环境 |
| Node.js | 22+ | 前台与后台构建（CI 使用 24） |
| MySQL | 8.0+ | 业务数据库 `noframe` |
| Redis | 7+ | 验证码、缓存、会话 |
| RabbitMQ | 3.13+ | 异步消息（聊天 / 通知） |
| Elasticsearch | 7.17.28 | 全站全文检索（未启动时自动回退 MySQL） |
| Docker | 可选 | 一键启动本地依赖 |

### 1. 启动基础依赖

```bash
docker compose -f deploy/docker-compose.dev.yml up -d
```

该编排会启动 MySQL、Redis、RabbitMQ、Elasticsearch，并自动导入 `database/schema.sql` 与 `database/init-data.sql`。
RabbitMQ 管理台：<http://localhost:15672>（`root / 123456`）。

使用已有 MySQL / Redis / RabbitMQ 时，手动初始化数据库：

```bash
mysql -uroot -p < database/schema.sql
mysql -uroot -p < database/init-data.sql

# 已有数据库升级
mysql -uroot -p noframe < database/migration/20261211_social_realtime.sql
mysql -uroot -p noframe < database/migration/20261212_chat_private_key.sql
```

### 2. 启动后端

```bash
cd noframe-server
cp .env.example .env   # 填写本地 MySQL / Redis / 邮件 / OSS 配置
mvn spring-boot:run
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

前台开发服务器已代理 `/api`、`/uploads` 与 `/ws`，无需额外配置跨域。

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

## 目录结构

```text
noframe/
├── noframe-web/        # 博客前台（Vue 3 · 预渲染脚本）
├── noframe-admin/      # 管理后台（Vue 3 · Naive UI）
├── noframe-server/     # Spring Boot 后端（按业务域分包）
├── database/           # schema.sql / init-data.sql / migration
├── deploy/             # Docker Compose · Nginx · 备份脚本
├── docs/               # 需求、架构、数据库、API、部署、SEO 文档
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

## 开发规范

- 接口统一前缀 `/api/v1`，后台接口 `/api/v1/admin`，返回结构 `{ code, message, data }`。
- 数据表统一使用 `create_time` / `update_time`，由 MyBatis-Plus 自动填充。
- DTO / VO / Entity 分离；Controller 只做校验与编排，业务逻辑在 Service，数据访问在 Mapper。
- 密码使用 BCrypt 存储；所有密码、邮件授权码、OSS Secret 通过环境变量或 `noframe-server/.env` 注入，禁止提交。
- 普通用户不能获得管理员权限，角色变更必须经服务端校验。
- 提交信息使用中文，格式类似 `feat: 新增后台菜单管理` / `fix: 修复聊天时间显示`，一个功能点一次提交。

详见 [CLAUDE.md](CLAUDE.md) / [AGENTS.md](AGENTS.md)。

## 路线图

### 第一阶段 · 功能建设（已完成）

- [x] 博客前台：首页动效、文章 / 作品 / 实验室 / 笔记、搜索、双主题
- [x] 互动系统：邮箱注册登录、评论、点赞、收藏、个人中心
- [x] 创作与审核：Markdown 编辑器、草稿、提交审核、邀请码协作
- [x] 实时社交：好友、私信、群聊、已读回执、通知中心
- [x] 管理后台：仪表盘、内容运营、用户角色、系统配置、日志
- [x] 全站全文检索（文章 / 笔记 / 作品，Easy-Es + Elasticsearch）
- [x] RSS / Atom 订阅与文章推送（飞书 / 钉钉 Webhook，RabbitMQ 异步投递）
- [x] 聊天富媒体（语音、视频、位置；百度地图 AK 由管理端配置）
- [x] 数据导出与可视化备份面板

### 第二阶段 · 工程化与内容深度（已完成）

不再以堆模块为目标，重点补齐可交付性与内容体验。

#### P0 · 工程底座

- [x] CI/CD 与质量门禁：GitHub Actions 跑后端测试与双端构建，Playwright E2E 覆盖核心链路，Lighthouse 性能预算，Tag 自动构建镜像
- [x] 可观测性：Actuator + Micrometer + Prometheus + Grafana，监控 HTTP P95、慢 SQL、连接池、WebSocket 在线数、消息堆积，告警接入飞书 / 钉钉 Webhook
- [x] 数据库迁移与恢复：Flyway 版本化迁移、一键恢复脚本、定期还原演练并记录在备份面板
- [x] 安全加固：管理端 TOTP 两步验证、Redis 全局限流、CSP / HSTS 响应头、依赖与密钥扫描

#### P1 · 内容与创作体验

- [x] 文章版本历史与定时发布：草稿自动保存、版本 diff / 回滚、预约发布
- [x] Markdown 增强：KaTeX 公式、Mermaid 图表、图片压缩转 WebP、代码块复制与行高亮
- [x] 订阅闭环：Newsletter 周报（邮件 + RabbitMQ 异步投递）、PWA Web Push
- [x] 阅读数据：完读率 / 阅读时长、相关文章推荐、热门排行
- [x] 第三方登录：GitHub / Gitee OAuth

#### P2 · 实验室气质

- [x] 笔记双向链接与知识图谱视图
- [x] 语义搜索与站内 RAG 问答（Elasticsearch 向量检索）
- [x] 年度写作报告与公开数据面板（`/stats`、`/now`）
- [x] PWA 与离线阅读

> 暂不考虑微服务拆分、原生 App 与复杂推荐系统——对单机 Docker Compose 部署的个人站点是纯负担。

### 第三阶段 · 有生命的数字实验室（规划中）

让站点从「可读」变为「可玩、可对话、可协作」：3D 首页、AI 数字分身、可运行实验与生活化内容。

#### P0 · 3D / WebGL 首页

- [ ] 3D 场景化首页：WebGL 粒子 / 空间布局，保留低性能设备与 `prefers-reduced-motion` 降级
- [ ] 首页与内容联动：文章 / 作品 / 实验以 3D 物件形式呈现，可直接进入
- [ ] 鼠标与滚动交互：视差、拾取、场景转场
- [ ] 场景配置化：首页元素与文案由后台维护，不硬编码

#### P1 · AI 数字人与个人数字分身

- [ ] 数字人形象与状态：待机、思考、说话，接入现有悬浮入口与独立工作台
- [ ] 个人数字分身：基于站点内容与个人语料设定人设、语气与回答边界
- [ ] 长期记忆：跨会话记住访客偏好与约定，可查看、编辑、删除
- [ ] 对话沉淀：引用溯源、会话历史，把对话整理为笔记或文章草稿

#### P2 · Agent 写作与整理

- [ ] 写作 Agent：选题、大纲、资料检索、初稿、润色，结果进入创作中心草稿
- [ ] 整理 Agent：自动打标签、生成摘要、关联文章与笔记、合并重复笔记、维护双向链接
- [ ] 审核与权限：Agent 改动先预览 diff，作者确认后落库，写操作全量审计
- [ ] 工具调用：搜索站点、读取草稿、查询统计等只读工具 + 受控写入

#### P3 · 实验室可玩化

- [ ] 实验在线运行：浏览器内执行（WebAssembly / iframe 沙箱）与依赖隔离
- [ ] 交互 Demo：参数面板、实时预览、运行日志，可一键嵌入文章与笔记
- [ ] 工具集：面向访客的小工具集合（编码、颜色、Markdown 等）
- [ ] 资源限制与超时，防止单个实验拖垮页面

#### P4 · 生活化内容

- [ ] 动态 / 说说：短内容、图片、心情，可同步到聊天与通知
- [ ] 音乐：歌单 / 正在听，文章可插入曲目
- [ ] 留言板：访客留言与站长回复，复用评论的审核与限流
- [ ] 相册：时间线 / 地图 / 标签视图，支持 PWA 离线缓存

> 工程约束不变：新增能力仍需通过 CI、限流与权限校验，3D 与 Agent 等重能力必须有降级路径。

## 参与贡献

欢迎 Issue 与 Pull Request。建议流程：

1. Fork 仓库并从 `main` 切出功能分支，例如 `feat/full-text-search`。
2. 遵循 `CLAUDE.md` 中的技术栈与分层规范，不额外引入框架。
3. 提交前跑通对应端的构建与测试（`mvn test`、`npm run build`）。
4. 提交信息使用中文并保持单一职责，PR 描述中说明动机与验证方式。

## 许可证

本仓库当前未附带开源许可证，默认保留所有权利（All rights reserved）。如需商用或二次分发，请先通过 [Issue](https://github.com/yaoqianxu-ll/noframe/issues) 联系作者。
