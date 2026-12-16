# NOFRAME · 个人数字实验室

> 不止于博客：把文章、作品、实验与笔记，放进一个属于自己的数字空间。

**一句话介绍**：NOFRAME 是一套面向个人开发者的数字内容平台，包含博客前台、创作中心、实时社交、管理后台与 Spring Boot 后端，覆盖从写作、发布、互动到内容运营的完整链路。

| 作品信息 | 内容 |
| --- | --- |
| 作品类型 | 个人数字实验室 / 全栈 Web 应用 |
| 当前状态 | 已上线 |
| 在线体验 | <https://noframe.bikeshare.online> |
| 管理后台 | <https://nofadmin.bikeshare.online> |
| 开源仓库 | <https://github.com/yaoqianxu-ll/noframe> |
| 技术栈 | Vue 3 · TypeScript · Spring Boot 3 · MySQL 8 · Redis · RabbitMQ · Elasticsearch |

---

## 界面预览

| 博客前台 · 暗色主题 | 博客前台 · 亮色主题 |
| :---: | :---: |
| <img src="https://raw.githubusercontent.com/yaoqianxu-ll/noframe/main/docs/images/home-dark.jpg" width="440" alt="博客前台暗色主题" /> | <img src="https://raw.githubusercontent.com/yaoqianxu-ll/noframe/main/docs/images/home-light.jpg" width="440" alt="博客前台亮色主题" /> |
| **文章详情 · 目录 / 阅读进度 / 代码高亮** | **实时聊天 · 好友 / 群聊 / 已读回执** |
| <img src="https://raw.githubusercontent.com/yaoqianxu-ll/noframe/main/docs/images/article.jpg" width="440" alt="文章详情页" /> | <img src="https://raw.githubusercontent.com/yaoqianxu-ll/noframe/main/docs/images/chat.jpg" width="440" alt="聊天界面" /> |
| **管理后台 · 仪表盘 / ECharts 统计** | **移动端 · 响应式布局** |
| <img src="https://raw.githubusercontent.com/yaoqianxu-ll/noframe/main/docs/images/admin.jpg" width="440" alt="管理后台仪表盘" /> | <img src="https://raw.githubusercontent.com/yaoqianxu-ll/noframe/main/docs/images/mobile.jpg" width="200" alt="移动端首页" /> |

---

## 使用方法

### 1. 访客：浏览与互动

1. 打开 <https://noframe.bikeshare.online>，首页可以直接进入文章（Journal）、作品（Works）、实验室（Lab）与笔记（Notes）。
2. 顶部搜索框支持全站检索，可以按文章、笔记、作品筛选结果。
3. 阅读文章时支持目录定位、阅读进度、代码复制与行高亮；登录后可以评论、点赞、收藏。
4. 登录方式：邮箱验证码注册 / 登录，也支持 GitHub、Gitee 第三方登录。
5. 登录后可使用好友、私信、群聊、通知中心等实时社交功能。

### 2. 创作者：写作与协作

1. 进入创作中心 `/studio`，点击「写文章」。
2. 使用浏览器内的 Markdown 编辑器写作，支持图片插入、表格、代码块、公式与实时预览。
3. 可以随时保存草稿；完成后提交审核，管理员审核通过后文章才会出现在 Journal。
4. 点击「邀请码加入」，输入文章所有者分享的 6 位邀请码，即可加入共同编辑。

### 3. 管理员：内容与运营

1. 登录管理后台 <https://nofadmin.bikeshare.online>。
2. 仪表盘查看访问趋势、内容分布、文章排行与最近评论。
3. 内容管理覆盖文章、分类、标签、作品、实验室、笔记与 Banner；Banner 支持拖拽排序与定时上下线。
4. 系统配置包含用户与角色、邮件 / OSS、前台导航、后台菜单、登录与操作日志。

### 4. 开发者：本地运行

```bash
# 1. 启动 MySQL / Redis / RabbitMQ / Elasticsearch
docker compose -f deploy/docker-compose.dev.yml up -d

# 2. 启动后端
cd noframe-server
cp .env.example .env   # 填写本地数据库、邮件、OSS 等配置
mvn spring-boot:run    # API: http://localhost:8080

# 3. 启动前台与后台
cd noframe-web && npm install && npm run dev     # http://localhost:5173
cd noframe-admin && npm install && npm run dev   # http://localhost:5174
```

> 本地默认账号见仓库 README；生产环境请第一时间修改默认密码，并通过环境变量或 `.env` 注入密钥。

---

## 制作过程

### 第一步：先把需求写清楚

动手写代码之前，先把「做什么」写成文档：需求规格、角色与权限、页面清单、验收标准。对应仓库中的 `docs/requirements.md`。这一步决定了后面所有模块的边界，也避免 AI 协作时越写越散。

### 第二步：架构与数据先行

确定前后端分离的整体架构，规划数据库表、接口前缀与统一返回结构：

- 前台 / 后台 / 后端三端独立构建；
- 接口统一 `/api/v1`，后台接口统一 `/api/v1/admin`；
- 返回结构统一 `{ code, message, data }`；
- DTO / VO / Entity 分离，Controller 只做校验与编排。

对应 `docs/architecture.md`、`docs/database-design.md`、`docs/api-design.md`。

### 第三步：分阶段迭代

- **第一阶段 · 功能建设**：博客前台、互动系统、创作与审核、实时社交、管理后台、全站检索、订阅推送。
- **第二阶段 · 工程化与内容深度**：CI/CD、可观测性、数据库迁移、安全加固、Markdown 增强、PWA 与离线阅读。
- **第三阶段 · 有生命的数字实验室**：3D 首页、AI 数字分身、Agent 写作、可玩实验室。

每个阶段只做当前最重要的事，做完再进入下一阶段。

### 第四步：AI 协作开发（Vibe Coding）

1. 用 `CLAUDE.md` / `AGENTS.md` 固化技术栈、代码分层、接口规范与安全红线。
2. 以「一个功能点」为单位让 AI 生成代码：先读需求与现有实现，再改代码，避免脱离项目上下文。
3. 每完成一个功能就编译、运行、验收，然后提交一次中文 commit，保持提交历史可回溯。
4. 复杂功能先补文档与设计，再让 AI 按文档实现；出问题时回到文档校正，而不是盲目堆补丁。

### 第五步：质量与部署

- 后端 `mvn test`，前台与后台 `npm run build`；
- Playwright E2E 覆盖核心链路，Lighthouse 检查性能与 SEO；
- GitHub Actions 跑 CI，Tag 自动构建镜像；
- Docker Compose + Nginx + HTTPS 一键部署，配套备份与安全检查清单。

---

## 自定义组件

NOFRAME 的界面不是套模板，而是按「个人数字实验室」的气质自建了一批组件：

| 组件 | 作用 | 位置 |
| --- | --- | --- |
| Aurora / LightRays / Particles | 极光、光轨与粒子背景，构成首页的空间感 | `src/components/bits/` |
| ClickSpark | 点击火花反馈 | `src/components/bits/ClickSpark.vue` |
| HyperspeedCanvas | 星速穿梭动效 | `src/components/bits/HyperspeedCanvas.vue` |
| MarqueeStrip / TextType | 跑马灯与流光文字 | `src/components/bits/` |
| ReadingProgress | 文章阅读进度条 | `src/components/ReadingProgress.vue` |
| ProjectCard / LabCard / ArticleRow / NoteRow | 四类内容的统一卡片体系 | `src/components/` |
| StudioMarkdownEditor | 站内 Markdown 写作与预览 | `src/components/studio/StudioMarkdownEditor.vue` |
| CommentSection | 评论、回复与互动 | `src/components/CommentSection.vue` |
| AiMascotButton | AI 助手悬浮入口 | `src/components/AiMascotButton.vue` |

内容渲染侧同样做了增强，作品介绍、文章和笔记可以混合使用：

- **图片**：标准 Markdown 图片语法，支持图注与并排排版；
- **Mermaid 图表**：代码块标注 `mermaid` 即可渲染流程图；
- **KaTeX 公式**：行内与块级公式；
- **代码块**：语法高亮、行号、一键复制；
- **HTML 折叠块**：用 `<details>` 收纳长内容，保持页面清爽。

```mermaid
flowchart LR
    A["需求文档"] --> B["架构与数据设计"]
    B --> C["分阶段实现"]
    C --> D["编译 / 测试 / 验收"]
    D --> E["Docker Compose 部署"]
    E --> F["线上运行与迭代"]
```

---

## 技术架构

```mermaid
flowchart TB
    Client["浏览器 / 移动端"] --> Nginx["Nginx · HTTPS"]
    Nginx --> Web["noframe-web<br/>Vue 3 · Vite · Tailwind"]
    Nginx --> Admin["noframe-admin<br/>Vue 3 · Naive UI"]
    Web -- "/api/v1" --> Server["noframe-server<br/>Spring Boot 3 · Sa-Token"]
    Admin -- "/api/v1/admin" --> Server
    Web <-->|"WebSocket :8090"| Netty["Netty 长连接<br/>聊天 / 通知"]
    Server --> MySQL[("MySQL 8")]
    Server --> Redis[("Redis 7")]
    Server --> MQ[("RabbitMQ")]
    Server --> ES[("Elasticsearch 7")]
    Server --> OSS[("阿里云 OSS")]
```

- 前端：Vue 3 + TypeScript + Vite + Tailwind CSS + Pinia + Vue Router + Axios；
- 后台：Vue 3 + TypeScript + Vite + Naive UI + ECharts + Iconify；
- 后端：Java 17 + Spring Boot 3 + MyBatis-Plus + Sa-Token + Spring Validation + SpringDoc；
- 数据与中间件：MySQL 8 + Redis 7 + RabbitMQ 3.13 + Elasticsearch 7.17；
- 部署：Docker Compose + Nginx + HTTPS。

---

## 项目亮点

- **不是模板**：非对称布局、实验性排版与自建动效组件，首页本身就是作品的一部分。
- **内容不止文章**：文章、作品、实验室、笔记四类内容各自独立，又共享标签与全站搜索。
- **社区是活的**：好友、私信、群聊、已读回执与通知中心，基于 Netty 长连接与 RabbitMQ。
- **一个人也能维护**：从需求、架构、数据库到部署与安全检查，全部有文档；Docker Compose 一键起站。
- **工程化到位**：CI、E2E、Lighthouse、Prometheus / Grafana、Flyway、TOTP 与接口限流。

---

## 附：发布到 NOFRAME 后台时可填写的字段

| 后台字段 | 建议内容 |
| --- | --- |
| 项目名称 | NOFRAME · 个人数字实验室 |
| Slug | `noframe` |
| 项目简介 | 面向个人开发者的数字内容平台：博客、作品、实验室、笔记、创作中心、实时社交与管理后台。 |
| 封面 | 上传 `docs/images/home-dark.jpg` 或首页截图 |
| 技术栈 | Vue 3、TypeScript、Spring Boot 3、MySQL、Redis、RabbitMQ、Elasticsearch |
| GitHub 地址 | <https://github.com/yaoqianxu-ll/noframe> |
| 演示地址 | <https://noframe.bikeshare.online> |
| 项目介绍 | 直接粘贴以上正文（Markdown） |

---

<details>
<summary>通用作品发布模板（可复制给其他人使用）</summary>

````markdown
# 作品名称

> 一句话介绍这个作品解决了什么问题、带来了什么体验。

| 作品信息 | 内容 |
| --- | --- |
| 作品类型 | Web 应用 / 小工具 / 实验项目 |
| 当前状态 | 开发中 / 已上线 |
| 在线体验 | 链接 |
| 开源仓库 | 链接 |
| 技术栈 | 技术、技术、技术 |

## 界面预览

![首页截图](图片地址)

## 使用方法

1. 打开链接或运行方式；
2. 关键操作步骤；
3. 账号、权限或注意事项。

## 制作过程

### 灵感与需求
### 技术选型
### 实现与迭代
### 遇到的问题与解决方式

## 自定义组件

| 组件 | 作用 |
| --- | --- |
| 组件名称 | 组件说明 |

## 技术架构

```mermaid
flowchart LR
    A["前端"] --> B["后端"] --> C["数据库"]
```

## 项目亮点

- 亮点一
- 亮点二
- 亮点三
````

</details>
