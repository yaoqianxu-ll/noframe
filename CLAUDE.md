# NOFRAME 开发规范

## 项目定位

NOFRAME 个人数字实验室：博客前台 + 管理后台 + Spring Boot 后端。需求文档见 `docs/requirements.md`。

## 技术栈（禁止更换）

- 前台：Vue 3 + TypeScript + Vite + VueBits + shadcn-vue + Tailwind CSS + Pinia + Vue Router + Axios（禁止使用 Naive UI）
- 后台：Vue 3 + TypeScript + Vite + Naive UI + Pinia + Vue Router + Axios + ECharts + Iconify
- 后端：Java 17 + Spring Boot 3 + MyBatis-Plus + MySQL 8 + Redis + Sa-Token + Spring Validation + SpringDoc + Easy-Es + Elasticsearch 7.17 + 阿里云 OSS SDK

## 强制规范

1. 所有接口统一前缀 `/api/v1`，后台接口统一 `/api/v1/admin`。
2. 统一返回结构：`{ "code": 200, "message": "操作成功", "data": ... }`。
3. 所有数据库表统一使用 `create_time`、`update_time`（DATETIME，自动填充）。
4. Controller 只做参数校验与编排，业务逻辑在 Service，数据库访问在 Mapper。
5. DTO / VO / Entity 分离。
6. 所有接口参数使用 Spring Validation 校验。
7. 关键业务使用 `@Transactional`。
8. 密码使用 BCrypt 哈希存储。
9. 前端不得保存 OSS AccessKey Secret，不得硬编码站点配置与 Banner。
10. 普通用户不能获得管理员权限，角色变更必须服务端校验。
11. 邮箱验证码禁止明文写入业务日志。
12. 所有密码、邮箱授权码、OSS Secret 必须通过环境变量或 `noframe-server/.env` 注入；`.env` 已被 Git 忽略，禁止提交。
13. 每完成一个功能提交一次，提交信息使用中文。类似fix: 更改了什么

## 常用命令

```bash
# 后端编译与测试
cd noframe-server && mvn -q compile
cd noframe-server && mvn -q test

# 前端构建
cd noframe-web && npm run build
cd noframe-admin && npm run build

# 开发依赖
docker compose -f deploy/docker-compose.dev.yml up -d

# SEO 预渲染（需后端运行）
cd noframe-web && npm run build && npm run prerender

# 生产部署
cd deploy && cp .env.example .env && docker compose --env-file .env up -d --build
```

## 文档索引

- `docs/requirements.md`：需求规格
- `docs/architecture.md`：架构
- `docs/database-design.md`：数据库
- `docs/api-design.md`：API
- `docs/frontend-guide.md` / `docs/backend-guide.md`：开发指南
- `docs/oss-guide.md`：OSS 直传
- `docs/search-plan.md`：全站全文检索（Easy-Es）
- `docs/ai-rag-plan.md`：语义检索与站内 RAG
- `docs/ai-agent-plan.md`：写作 / 整理 Agent（预览确认、工具调用、审计）
- `docs/lab-playground-plan.md`：实验室可玩化（沙箱运行、参数/日志、文章嵌入、访客工具集）
- `docs/seo-plan.md`：SEO / 预渲染
- `docs/deployment-guide.md`：部署
- `docs/security-checklist.md`：上线检查

## 数据库

- 库名：`noframe`，字符集 `utf8mb4`，排序规则 `utf8mb4_0900_ai_ci`。
- 初始化脚本：`database/schema.sql`、`database/init-data.sql`。

## 代码组织

后端按业务域分包：`auth`、`user`、`article`、`category`、`tag`、`comment`、`project`、`laboratory`、`note`、`banner`、`site`、`file`、`statistics`、`common`、`config`、`security`。
