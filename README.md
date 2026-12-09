# NOFRAME · 个人数字实验室

NOFRAME 是一套面向个人开发者的数字内容平台，不止是博客，而是可以长期维护、持续扩展的个人数字内容基础设施。

## 项目组成

| 工程 | 说明 | 技术栈 |
| --- | --- | --- |
| `noframe-web` | 博客前台 | Vue 3 · TypeScript · Vite · VueBits · shadcn-vue · Tailwind CSS · Pinia |
| `noframe-admin` | 管理后台 | Vue 3 · TypeScript · Vite · Naive UI · Pinia · ECharts |
| `noframe-server` | 后端服务 | Java 17 · Spring Boot 3 · MyBatis-Plus · MySQL 8 · Redis · Sa-Token |
| `database` | 数据库脚本 | schema.sql / init-data.sql / migration |
| `deploy` | 部署配置 | Docker Compose · Nginx |

## 目录结构

```text
noframe/
├── noframe-web/        # 博客前台
├── noframe-admin/      # 管理后台
├── noframe-server/     # Spring Boot 后端
├── database/           # 数据库初始化脚本
├── deploy/             # Docker / Nginx 部署
├── docs/               # 需求、架构、API、部署文档
└── README.md
```

## 本地开发

### 1. 启动基础依赖（Docker）

```bash
docker compose -f deploy/docker-compose.dev.yml up -d
```

MySQL 默认端口 `3306`，Redis 默认端口 `6379`，数据库 `noframe`。

### 2. 启动后端

```bash
cd noframe-server
mvn spring-boot:run
```

- 服务地址：http://localhost:8080
- Swagger 文档：http://localhost:8080/swagger-ui.html

### 3. 启动博客前台

```bash
cd noframe-web
npm install
npm run dev
```

### 4. 启动管理后台

```bash
cd noframe-admin
npm install
npm run dev
```

## 默认账号

初始化数据后提供以下账号（仅用于本地开发，生产环境必须修改密码）：

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| `admin@noframe.local` | `Admin@123456` | 超级管理员 |
| `demo@noframe.local` | `Demo@123456` | 普通用户 |

## 文档

- [需求规格说明书](docs/requirements.md)
- [架构设计](docs/architecture.md)
- [数据库设计](docs/database-design.md)
- [API 设计](docs/api-design.md)
- [部署指南](docs/deployment-guide.md)

## 开发规范

详见 [CLAUDE.md](CLAUDE.md)。所有代码提交信息使用中文，每个功能点独立提交。
