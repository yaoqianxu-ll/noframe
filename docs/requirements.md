# NOFRAME 个人数字实验室
## 项目需求规格说明书与总体架构设计

**项目名称：** NOFRAME  
**项目定位：** 个人数字实验室  
**项目版本：** V1.0.0  
**文档版本：** 1.0  
**开发模式：** 前后端分离  
**网站语言：** 简体中文

---

# 一、项目概述

## 1.1 项目背景

NOFRAME 是一个面向个人开发者的数字内容平台。

平台不仅提供传统博客文章发布功能，还提供个人作品展示、技术实验、知识笔记、个人介绍等能力。

项目包含三个主要部分：

1. 博客前台：面向所有访客，提供内容浏览和互动。
2. 管理后台：面向管理员，提供内容维护和站点运营能力。
3. 后端服务：提供用户认证、内容管理、文件管理、站点配置等业务 API。

## 1.2 产品设计理念

核心设计理念：

- 不采用传统模板化博客设计。
- 采用实验性、非对称、创意型视觉设计。
- 通过 VueBits 实现首页动态视觉效果。
- 通过 shadcn-vue 构建统一的前台组件体系。
- 强调文章阅读体验和个人品牌表达。
- 管理后台强调功能完整性和操作效率。

## 1.3 用户角色

| 角色 | 权限 |
|---|---|
| 游客 | 浏览公开内容 |
| 注册用户 | 登录、评论、点赞、收藏 |
| 管理员 | 管理全部内容和站点配置 |
| 超级管理员 | 管理管理员、角色、系统权限 |

普通用户注册后默认只能获得普通用户权限，禁止通过客户端参数修改角色。

---

# 二、技术架构

## 2.1 前台技术栈

| 技术 | 用途 |
|---|---|
| Vue 3 | 前端框架 |
| TypeScript | 类型系统 |
| Vite | 构建工具 |
| VueBits | 首页动画与视觉效果 |
| shadcn-vue | 通用 UI 组件 |
| Tailwind CSS | 样式体系 |
| GSAP | 复杂动画时间轴，按需使用 |
| Pinia | 状态管理 |
| Vue Router | 路由管理 |
| Axios | HTTP 请求 |
| Markdown | 文章内容 |
| ECharts | 需要时用于数据可视化 |

要求：

1. 前台不得使用 Naive UI。
2. VueBits 主要用于首页动画、背景和交互效果。
3. shadcn-vue 负责按钮、弹窗、表单、导航等通用组件。
4. 建立统一的设计 Token。
5. 动画组件必须支持移动端降级。
6. 尊重系统减少动态效果的设置。

## 2.2 后台技术栈

| 技术 | 用途 |
|---|---|
| Vue 3 | 前端框架 |
| TypeScript | 类型系统 |
| Vite | 构建工具 |
| Naive UI | 后台 UI 组件 |
| Pinia | 状态管理 |
| Vue Router | 路由管理 |
| Axios | HTTP 请求 |
| ECharts | 数据统计 |
| Iconify | 图标资源 |

后台采用独立的布局和组件体系，不与博客前台混用 UI 组件。

## 2.3 后端技术栈

| 技术 | 用途 |
|---|---|
| Java 17 | 开发语言 |
| Spring Boot 3 | 后端框架 |
| MyBatis-Plus | ORM |
| MySQL 8 | 关系型数据库 |
| Redis | 缓存、验证码、限流 |
| Sa-Token | 登录认证和权限控制 |
| Spring Validation | 参数校验 |
| SpringDoc OpenAPI | 接口文档 |
| 阿里云 OSS SDK | 文件存储 |
| JavaMail / 邮件服务 SDK | 邮件发送 |

## 2.4 总体架构

```text
                  用户浏览器
                      |
                  HTTPS
                      |
                   Nginx
                 /       \
                /         \
         博客前台          管理后台
         Vue 3             Vue 3
         VueBits           Naive UI
         shadcn-vue        |
                \         /
                 \       /
                 Spring Boot 3
                       |
           +-----------+-----------+
           |           |           |
         MySQL        Redis      Aliyun OSS
           |           |           |
         业务数据     缓存       文件资源
```

---

# 三、前台功能需求

## 3.1 首页

首页是整个产品最重要的视觉入口。

功能：

- 创意型 Hero 首屏。
- 个人介绍。
- 动态背景。
- 动态文字和视觉效果。
- 最新文章。
- 精选作品。
- 实验室推荐。
- 最近更新。
- 网站公告。
- Footer 站点信息。

设计要求：

- 使用 VueBits 实现主要动画。
- 不使用传统后台式卡片堆叠布局。
- 采用非对称网格和大胆排版。
- 支持 PC、平板、手机。
- 动画不得明显影响首屏加载性能。

## 3.2 博客模块

功能：

- 文章列表。
- 文章详情。
- 文章分类。
- 标签筛选。
- 全站全文检索：文章、笔记、作品的标题 / 摘要 / 正文关键词搜索，支持类型筛选与命中高亮。
- Markdown 渲染。
- 代码高亮。
- 文章目录。
- 阅读进度。
- 阅读量统计。
- 点赞。
- 收藏。
- 评论。

文章状态：

- 草稿。
- 已发布。
- 已下线。

文章字段至少包括：

- 标题。
- 副标题。
- 封面。
- 摘要。
- Markdown 正文。
- 分类。
- 标签。
- 作者。
- 发布时间。
- 是否置顶。
- 是否推荐。
- SEO 标题。
- SEO 描述。
- SEO 关键词。
- URL Slug。

## 3.3 作品模块

用于展示个人项目。

功能：

- 作品列表。
- 作品详情。
- 项目截图。
- 项目介绍。
- 技术栈。
- GitHub 地址。
- 演示地址。
- 项目状态。
- 项目排序。
- 精选作品。

## 3.4 实验室模块

展示个人技术实验和创意 Demo。

功能：

- 实验项目列表。
- 实验项目详情。
- 实验分类。
- 项目预览图。
- 在线演示地址。
- 技术说明。
- 项目状态。

## 3.5 笔记模块

用于沉淀开发过程中的知识。

功能：

- 笔记列表。
- 笔记详情。
- 笔记分类。
- Markdown 内容。
- 标签。
- 关键词搜索。

## 3.6 关于页面

功能：

- 个人介绍。
- 技术方向。
- 技能展示。
- 个人经历。
- 项目经历。
- 联系方式。
- 社交平台链接。

## 3.7 用户互动

用户登录后支持：

- 发表评论。
- 回复评论。
- 点赞文章。
- 收藏文章。
- 查看个人资料。
- 修改昵称和头像。
- 修改密码。
- 退出登录。

评论暂定需要登录，评论内容支持后台审核。

---

# 四、用户认证系统

## 4.1 注册方式

采用邮箱注册。

注册流程：

1. 输入邮箱。
2. 请求邮箱验证码。
3. 接收验证码。
4. 输入验证码。
5. 设置密码。
6. 创建用户。
7. 自动登录。

## 4.2 登录方式

支持两种方式：

**方式一：邮箱密码登录**

邮箱 + 密码。

**方式二：邮箱验证码登录**

邮箱 + 邮箱验证码。

## 4.3 其他认证功能

- 忘记密码。
- 重置密码。
- 修改密码。
- 修改邮箱。
- 邮箱验证。
- 退出登录。
- 登录日志。
- 登录设备管理。

密码采用 BCrypt 哈希存储。

验证码采用 Redis 管理，并实现：

- 有效期。
- 发送频率限制。
- 错误次数限制。
- 验证码使用后失效。
- 邮箱发送频率限制。

邮箱验证码禁止明文写入业务日志。

## 4.4 权限要求

采用 Sa-Token 实现认证和权限控制。

普通用户不能访问管理后台。

后台权限必须由服务端校验，不能仅依赖前端路由隐藏。

---

# 五、管理后台功能

## 5.1 仪表盘

展示：

- 文章总数。
- 注册用户数量。
- 评论数量。
- 今日访问量。
- 总访问量。
- 文章访问排行。
- 最近注册用户。
- 最近评论。
- 最近系统操作。

## 5.2 内容管理

- 文章管理。
- 分类管理。
- 标签管理。
- 作品管理。
- 实验室管理。
- 笔记管理。
- 评论管理。

所有内容支持新增、编辑、删除、查询、分页、状态管理。

## 5.3 Banner 管理

Banner 是独立的运营管理模块。

字段要求：

| 字段 | 说明 |
|---|---|
| title | 标题 |
| subtitle | 副标题 |
| image_url | PC 图片 |
| mobile_image_url | 移动端图片 |
| link_url | 跳转地址 |
| link_target | 跳转方式 |
| position | 展示位置 |
| start_time | 开始展示时间 |
| end_time | 结束展示时间 |
| sort | 排序值 |
| status | 状态 |
| click_count | 点击次数 |

功能：

- 新增 Banner。
- 编辑 Banner。
- 删除 Banner。
- 上传图片。
- 图片预览。
- 拖拽排序。
- 启用和禁用。
- 定时上线。
- 定时下线。
- 按位置查询。
- 点击统计。

前台根据 Banner 展示位置获取数据。

不得在前端硬编码 Banner 内容。

## 5.4 站点配置中心

站点配置必须支持后台动态维护。

配置分组：

### 基本配置

- 网站名称。
- 网站副标题。
- 网站 Logo。
- 网站 Favicon。
- 网站描述。
- 网站关键词。
- 网站域名。
- 默认分享图片。
- 联系邮箱。

### 版权配置

- 版权主体。
- 版权起始年份。
- 版权展示年份。
- 版权声明。
- Powered By 文案。
- 是否展示版权信息。

### 备案配置

- ICP 备案号。
- ICP 备案链接。
- 公安备案号。
- 公安备案链接。
- 是否展示 ICP 备案。
- 是否展示公安备案。

备案信息需要支持独立启用和关闭。

### SEO 配置

- 默认 SEO 标题。
- 默认 SEO 描述。
- 默认 SEO 关键词。
- 默认分享图片。
- robots.txt 配置。
- Sitemap 配置。
- Google Search Console 验证信息。
- 百度搜索资源平台验证信息。

### 其他配置

- 网站公告。
- 网站维护状态。
- 网站维护提示。
- 社交媒体链接。
- 页脚自定义内容。

站点配置统一通过后端 API 获取。

后台修改配置后，前台应及时更新，不需要重新构建前端项目。

## 5.5 导航菜单管理

前台顶部导航由后台动态维护，禁止在前端硬编码。

- 菜单名称与跳转地址（站内路径或外链）。
- 是否展示与排序，支持上移 / 下移调整顺序。
- 可从完整的 Iconify Carbon 图标库（2789 个，支持搜索）为每个导航项设置图标，前台导航与页脚 Sitemap 同步展示。
- 与后台菜单使用独立数据表与接口，互不影响。

## 5.6 后台菜单管理

管理端左侧导航同样由后台动态维护，与前台导航完全隔离。

- 支持顶级分组与二级页面菜单，页面菜单绑定已注册的前端路由。
- 菜单名称、图标（完整 Iconify Carbon 图标库）、排序、显示 / 隐藏均可配置。
- 删除分组时一并删除其子菜单，避免遗留孤立数据。
- 后台侧边栏启动时读取启用菜单，接口异常时回退到内置基础菜单。

## 5.7 用户管理

- 用户列表。
- 用户详情。
- 用户状态。
- 用户角色。
- 用户注册时间。
- 最后登录时间。
- 用户禁用。
- 用户恢复。

禁止普通管理员随意提升自身权限。

## 5.8 OSS 文件管理

- 文件列表。
- 文件名称。
- 文件类型。
- 文件大小。
- OSS Object Key。
- 文件公开 URL。
- 文件上传时间。
- 文件所属业务。
- 文件删除。

删除 OSS 文件之前必须检查是否仍被文章、Banner、作品等业务引用，防止产生资源损坏。

---

# 六、阿里云 OSS 存储设计

## 6.1 存储模式

使用阿里云 OSS 公共读 Bucket。

要求：

- 文件永久公开访问。
- 使用固定 URL。
- 不使用临时读取 URL。
- 不使用预签名读取 URL。
- 前台直接访问 OSS 图片。
- 数据库保存 Object Key 和固定 URL。
- 不向前端暴露 AccessKey Secret。

这里的永久访问指不使用 URL 签名过期机制，实际可访问性仍取决于 Bucket、对象是否存在、域名和 OSS 服务状态。

## 6.2 上传模式

使用前端直传 OSS。

流程：

```text
管理后台
    |
    | 请求上传授权
    v
Spring Boot
    |
    | 校验管理员身份
    | 生成短期上传凭证
    v
管理后台
    |
    | 使用上传凭证
    v
阿里云 OSS
    |
    | 上传成功
    v
返回固定公开 URL
    |
    v
Spring Boot 保存文件记录
```

短期凭证仅用于上传授权，不用于文件读取。

## 6.3 文件目录

```text
noframe/
├── logo/
├── avatar/
├── banner/
├── article/
├── project/
├── laboratory/
├── notes/
└── attachments/
```

上传文件采用 UUID 文件名，避免文件覆盖。

## 6.4 文件记录

数据库保存：

- 文件名称。
- 文件类型。
- 文件大小。
- Object Key。
- 固定公开 URL。
- 文件分类。
- 上传用户。
- 所属业务。
- create_time。
- update_time。

公共读 Bucket 不允许存放密码、密钥、私人文档等敏感资源。

---

# 七、数据库设计规范

## 7.1 数据库

MySQL 8。

数据库名称：

`noframe`

字符集：

`utf8mb4`

排序规则：

`utf8mb4_0900_ai_ci`

## 7.2 强制时间字段规范

所有业务表、系统表、日志表统一使用：

- `create_time`
- `update_time`

禁止使用：

- `created_at`
- `updated_at`
- `created_time`
- `updated_time`

统一定义：

```sql
create_time DATETIME NOT NULL
DEFAULT CURRENT_TIMESTAMP
COMMENT '创建时间',

update_time DATETIME NOT NULL
DEFAULT CURRENT_TIMESTAMP
ON UPDATE CURRENT_TIMESTAMP
COMMENT '更新时间'
```

该规范适用于所有数据库表，包括：

- 用户表。
- 角色表。
- 权限表。
- 文章表。
- 分类表。
- 标签表。
- 评论表。
- 点赞表。
- 收藏表。
- Banner 表。
- 站点配置表。
- 导航菜单表。
- 后台菜单表。
- 文件表。
- 邮箱验证码表。
- 登录日志表。
- 操作日志表。

即使是日志类表，也统一保留这两个字段。

Java 实体类统一使用 `LocalDateTime`。

MyBatis-Plus 统一实现自动填充。

## 7.3 数据库表规划

### 用户与权限

- sys_user
- sys_role
- sys_permission
- sys_user_role
- sys_role_permission
- sys_login_log
- sys_operation_log

### 邮件认证

- sys_email_code

### 站点管理

- sys_site_config
- sys_banner

### 文件管理

- sys_file

### 博客内容

- blog_article
- blog_category
- blog_tag
- blog_article_tag

### 用户互动

- blog_comment
- blog_like
- blog_favorite

### 个人作品

- blog_project
- blog_project_tag

### 实验室

- blog_lab

### 知识笔记

- blog_note

### 访问统计

- blog_visit_log

正式数据库设计阶段，需要为每张表输出完整字段、类型、索引、约束和 SQL 初始化脚本。

---

# 八、接口设计规范

统一接口前缀：

`/api/v1`

认证接口：

```text
POST /api/v1/auth/register
POST /api/v1/auth/login/password
POST /api/v1/auth/login/code
POST /api/v1/auth/email/send-code
POST /api/v1/auth/password/reset
POST /api/v1/auth/logout
GET  /api/v1/auth/me
```

文章接口：

```text
GET    /api/v1/articles
GET    /api/v1/articles/{id}
GET    /api/v1/articles/slug/{slug}
GET    /api/v1/categories
GET    /api/v1/tags
GET    /api/v1/articles/search
```

用户互动接口：

```text
POST   /api/v1/comments
GET    /api/v1/articles/{id}/comments
POST   /api/v1/articles/{id}/like
POST   /api/v1/articles/{id}/favorite
DELETE /api/v1/articles/{id}/favorite
```

站点配置接口：

```text
GET /api/v1/site/config
GET /api/v1/site/footer
GET /api/v1/site/banners
```

文件接口：

```text
POST   /api/v1/admin/files/upload-policy
POST   /api/v1/admin/files/complete
GET    /api/v1/admin/files
DELETE /api/v1/admin/files/{id}
```

后台管理接口统一使用：

`/api/v1/admin`

所有接口统一返回结构：

```json
{
  "code": 200,
  "message": "操作成功",
  "data": null
}
```

分页接口采用统一分页结构。

所有需要认证的接口都必须在后端进行权限验证。

---

# 九、SEO 与搜索引擎优化

采用完整 SEO 方案。

要求：

1. 文章独立 URL Slug。
2. 动态页面标题。
3. 动态 Meta Description。
4. 动态 Keywords。
5. Open Graph 元信息。
6. Sitemap.xml。
7. robots.txt。
8. Canonical URL。
9. 结构化数据 JSON-LD。
10. 文章发布时间和更新时间。
11. 图片 Alt 属性。
12. 合理的内链结构。

前台 SEO 采用 SSR 或预渲染方案。

需要注意：Vue 3 + Vite 普通 SPA 本身并不能保证搜索引擎获得完整页面内容，因此需要在架构阶段明确 SSR 或预渲染实现方式。

优先评估 Nuxt 3 是否更适合前台 SEO。如果保留纯 Vue 3 + Vite，则采用可验证的预渲染方案，并确保文章详情页可以被正确抓取。

---

# 十、项目工程结构

```text
noframe/
│
├── noframe-web/
│   ├── src/
│   │   ├── api/
│   │   ├── assets/
│   │   ├── components/
│   │   ├── layouts/
│   │   ├── router/
│   │   ├── stores/
│   │   ├── styles/
│   │   ├── composables/
│   │   └── views/
│   │       ├── home/
│   │       ├── journal/
│   │       ├── works/
│   │       ├── lab/
│   │       ├── notes/
│   │       ├── about/
│   │       └── auth/
│   │
│   └── package.json
│
├── noframe-admin/
│   ├── src/
│   │   ├── api/
│   │   ├── components/
│   │   ├── layouts/
│   │   ├── router/
│   │   ├── stores/
│   │   └── views/
│   │       ├── dashboard/
│   │       ├── article/
│   │       ├── category/
│   │       ├── tag/
│   │       ├── project/
│   │       ├── laboratory/
│   │       ├── note/
│   │       ├── banner/
│   │       ├── comment/
│   │       ├── user/
│   │       ├── file/
│   │       └── system/
│   │
│   └── package.json
│
├── noframe-server/
│   ├── src/main/java/
│   │   └── com/noframe/
│   │       ├── common/
│   │       ├── config/
│   │       ├── security/
│   │       ├── auth/
│   │       ├── user/
│   │       ├── article/
│   │       ├── category/
│   │       ├── tag/
│   │       ├── comment/
│   │       ├── project/
│   │       ├── laboratory/
│   │       ├── note/
│   │       ├── banner/
│   │       ├── site/
│   │       ├── file/
│   │       └── statistics/
│   │
│   └── pom.xml
│
├── database/
│   ├── schema.sql
│   ├── init-data.sql
│   └── migration/
│
├── deploy/
│   ├── docker/
│   ├── nginx/
│   └── docker-compose.yml
│
├── docs/
│   ├── requirements.md
│   ├── architecture.md
│   ├── database-design.md
│   ├── api-design.md
│   ├── frontend-guide.md
│   ├── backend-guide.md
│   ├── oss-guide.md
│   └── deployment-guide.md
│
└── README.md
```

具体包结构允许根据业务复杂度细化，但禁止把所有业务代码堆积在单个公共模块中。

---

# 十一、开发阶段规划

## Phase 1：项目基础设施

- 初始化 Git 仓库。
- 创建前台工程。
- 创建后台工程。
- 创建 Spring Boot 工程。
- 配置 MySQL。
- 配置 Redis。
- 配置统一返回结果。
- 配置全局异常处理。
- 配置参数校验。
- 配置 MyBatis-Plus。
- 配置自动时间填充。
- 配置 SpringDoc。
- 建立环境配置文件。

验收：前后端均能正常运行，数据库连接正常，API 文档可以访问。

## Phase 2：用户认证与权限

- 邮箱注册。
- 邮箱验证码。
- 邮箱密码登录。
- 邮箱验证码登录。
- 忘记密码。
- 修改密码。
- Sa-Token。
- 用户角色。
- 后台权限控制。
- 登录日志。

验收：普通用户和管理员权限隔离，未授权用户不能访问管理接口。

## Phase 3：OSS 文件服务

- OSS SDK。
- OSS 配置。
- 前端直传。
- 上传凭证。
- 文件记录。
- 图片预览。
- 文件删除。
- 文件引用检查。

验收：文件上传后生成固定公开 URL，重新打开浏览器仍然可以访问。

## Phase 4：站点配置与 Banner

- 站点基本配置。
- 版权配置。
- ICP 备案配置。
- 公安备案配置。
- SEO 配置。
- Footer 动态配置。
- Banner CRUD。
- Banner 排序。
- Banner 上下线。
- Banner 点击统计。

验收：后台修改配置后，前台无需重新构建即可获取最新信息。

## Phase 5：内容管理

- 文章。
- 分类。
- 标签。
- 作品。
- 实验室。
- 笔记。
- Markdown 编辑器。
- 内容状态。
- 图片上传。

验收：后台可以完整维护所有内容，前台可以读取已发布内容。

## Phase 6：博客前台

- 创意首页。
- VueBits 动画。
- 文章列表。
- 文章详情。
- 作品页面。
- 实验室页面。
- 笔记页面。
- 关于页面。
- 搜索。
- SEO。

验收：页面具有统一的视觉体系，支持移动端和桌面端。

## Phase 7：互动系统

- 评论。
- 评论回复。
- 点赞。
- 收藏。
- 用户资料。
- 用户状态。
- 评论审核。

验收：所有互动功能具备身份验证和权限控制。

## Phase 8：统计与部署

- 访问统计。
- 内容统计。
- 用户统计。
- ECharts 仪表盘。
- Docker 部署。
- Nginx 配置。
- HTTPS。
- 数据库备份。
- OSS 资源管理。
- 生产环境安全检查。

验收：可以通过正式域名访问，服务能够稳定运行，具备基本备份和恢复能力。

---

# 十二、开发质量要求

1. 所有代码必须具有明确的业务职责。
2. 禁止在 Controller 中编写复杂业务逻辑。
3. Service 负责业务处理。
4. Mapper 负责数据库访问。
5. DTO、VO、Entity 必须合理分离。
6. 所有接口必须进行参数校验。
7. 关键业务必须进行事务控制。
8. 密码必须使用 BCrypt。
9. 不允许前端保存 OSS Secret。
10. 普通用户不能获得管理员权限。
11. 所有数据库表统一使用 create_time、update_time。
12. 所有接口统一使用 `/api/v1`。
13. 不允许前端硬编码站点配置和 Banner。
14. 生产环境禁止输出敏感配置信息。
15. 关键功能必须编写测试。
16. 不允许使用未经验证的假接口冒充真实业务。
17. 所有功能开发完成后必须通过构建和基本验收。

---

# 十三、Codex 开发协作规范

Codex 必须按照阶段执行，不允许一次性生成整个项目。

执行要求：

1. 开始开发前先阅读项目根目录文档。
2. 每次只执行明确指定的开发阶段。
3. 修改代码前检查现有工程结构。
4. 不得随意更换技术栈。
5. 不得擅自删除已有业务代码。
6. 每个阶段完成后运行构建和测试。
7. 发现问题必须先分析原因再修复。
8. 更新对应的开发文档。
9. 记录已完成任务和未完成任务。
10. 未通过验收不得直接进入下一阶段。

每个阶段都应提供：

- 本阶段实现内容。
- 修改文件清单。
- 数据库变更。
- 接口变更。
- 测试结果。
- 遗留问题。
- 下一阶段建议。

---

# 十四、V1.0 交付标准

最终交付包括：

- 完整博客前台。
- 完整管理后台。
- Spring Boot 后端。
- MySQL 初始化 SQL。
- Redis 配置。
- 邮箱认证系统。
- 阿里云 OSS 上传服务。
- 站点配置中心。
- Banner 管理。
- 内容管理系统。
- 用户互动系统。
- SEO 方案。
- Docker 部署文件。
- Nginx 配置。
- API 文档。
- 项目部署说明。
- 项目 README。

**最终目标：**

已经绑定了gh 可以直接帮我建立仓库，仓库使用公开的

NOFRAME 不仅是一套能够发布文章的博客系统，而是一套可以长期维护、持续扩展的个人数字内容平台。