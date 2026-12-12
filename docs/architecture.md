# NOFRAME 架构设计

## 1. 总体架构

```text
                    用户浏览器
                        │
                 HTTPS（Nginx）
                  ┌─────┴─────┐
            博客前台          管理后台
         Vue 3 + Vite      Vue 3 + Vite
       VueBits / shadcn      Naive UI
                  └─────┬─────┘
                        │ /api/v1
                  Spring Boot 3
                        │
          ┌─────────────┼─────────────┬──────────────┐
       MySQL 8        Redis 7      阿里云 OSS    Elasticsearch 7
       业务数据     缓存 / 验证码    公开读文件     全站全文检索
```

## 2. 工程划分

| 目录 | 职责 | 技术 |
| --- | --- | --- |
| `noframe-web` | 博客前台：首页、文章、作品、实验室、笔记、关于、搜索、登录注册、个人中心 | Vue 3 + TypeScript + Vite + Tailwind CSS + VueBits 风格动画组件 |
| `noframe-admin` | 管理后台：仪表盘、内容、Banner、评论、用户、文件、站点配置、日志 | Vue 3 + TypeScript + Naive UI + ECharts |
| `noframe-server` | 统一业务 API | Java 17 + Spring Boot 3 + MyBatis-Plus + Easy-Es + Sa-Token |
| `database` | 建表与初始化数据 | MySQL 8 |
| `deploy` | 生产部署 | Docker Compose + Nginx + 备份脚本 |

## 3. 后端分层

```text
Controller（参数校验、权限注解、编排）
    ↓
Service（业务规则、事务、权限判断）
    ↓
Mapper（MyBatis-Plus / Easy-Es / SQL）
    ↓
MySQL / Redis / Elasticsearch / OSS
```

全站检索由 Easy-Es 托管统一索引 `noframe_search`，文章 / 笔记 / 作品的发布、更新、下线在事务提交后异步同步；Elasticsearch 不可用时自动回退到 MySQL 模糊匹配，详见 [全站检索方案](search-plan.md)。

关键约束：

- Controller 不写复杂业务逻辑。
- 业务异常统一抛出 `BusinessException`，由 `GlobalExceptionHandler` 转换为统一响应。
- 统一返回：`{ code, message, data }`；分页统一 `PageResult`。
- 所有表使用 `create_time`、`update_time`，由 `MyMetaObjectHandler` 自动填充。
- 阅读量、点赞数等统计自增使用 Mapper 原生 SQL，避免误触发 `update_time`。

## 4. 认证与权限

- Sa-Token 负责登录态；Token 通过 `Authorization: Bearer <token>` 传递。
- 登录方式：邮箱密码、邮箱验证码。
- 邮箱验证码保存在 Redis，设置有效期、发送频率、每日上限、错误次数上限；数据库仅保存 SHA-256 哈希。
- `sys_role` / `sys_user_role` 提供角色数据源，`StpInterfaceImpl` 向 Sa-Token 提供角色与权限。
- 后台接口统一标注 `@SaCheckRole({"ADMIN","SUPER_ADMIN"})`，服务端强制校验，前端路由隐藏仅作体验优化。
- 普通用户注册默认仅 `USER` 角色；角色调整仅超级管理员可执行，且不能降低自己的角色。

## 5. 文件存储

- 默认支持两种模式：
  - `OSS`：管理后台申请短期上传凭证，前端使用 PostObject 直传阿里云 OSS，完成后回传文件记录。
  - `local`：开发环境兜底，后端保存文件到 `uploads/`，通过 `/uploads/**` 静态映射访问。
- 数据库保存 Object Key、固定公开 URL、分类、上传人、所属业务。
- 删除文件前执行引用检查（文章、作品、实验室、笔记、Banner、站点配置、用户头像），被引用时拒绝删除。
- OSS AccessKey Secret 只存在于后端环境变量，前端永远接触不到。

## 6. SEO 方案

需求文档要求优先评估 Nuxt 3。评估结论与落地方式：

1. **保持 Vue 3 + Vite 技术栈**，避免项目中途更换框架带来的风险。
2. 运行时 SEO：动态 `title`、`description`、`keywords`、Open Graph、Canonical、JSON-LD（WebSite / BlogPosting / TechArticle / CreativeWork / Person）。
3. 站点级 SEO：后端动态输出 `/sitemap.xml` 与 `/robots.txt`，内容来自数据库与站点配置。
4. 可验证预渲染：`noframe-web/scripts/prerender.mjs` 在构建后抓取全部静态页与内容详情页，生成带完整正文与 Meta 的静态 HTML 快照；Nginx 对深链优先返回对应快照。
5. 新增内容后执行一次预渲染即可更新快照；站点配置与 Banner 仍通过 API 实时获取，无需重新构建。

详细说明见 [seo-plan.md](seo-plan.md)。

## 7. 统计与审计

- 前台路由上报访问（同 IP + 路径 60 秒去重），写入 `blog_visit_log`。
- 仪表盘聚合：内容数量、用户数量、评论数量、今日/总访问、14 天访问趋势、文章访问排行、内容分布、最近用户、最近评论、最近系统操作。
- 后台写操作通过 AOP 写入 `sys_operation_log`（操作人、方法、路径、IP、参数摘要）。
- 登录成功/失败均写入 `sys_login_log`，支持后台按邮箱与结果筛选。

## 8. 部署结构

```text
Nginx（80/443，双域名）
 ├── ${DOMAIN}       → web 容器（静态站点）
 ├── ${ADMIN_DOMAIN} → admin 容器（静态站点）
 ├── /api/           → server:8080
 ├── /uploads/       → server:8080
 ├── /sitemap.xml    → server:8080
 └── /robots.txt     → server:8080
MySQL / Redis 仅容器内网访问
```

详见 [deployment-guide.md](deployment-guide.md)。
