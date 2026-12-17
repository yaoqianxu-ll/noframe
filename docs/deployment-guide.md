# NOFRAME 部署指南

## 1. 前置条件

- 一台可访问公网的 Linux 服务器（建议 2C4G 起）
- 已安装 Docker 24+ 与 Docker Compose v2
- 两个域名（或一个主域名 + 一个子域名）：
  - `example.com`：博客前台
  - `admin.example.com`：管理后台
- 域名 DNS A 记录已指向服务器

## 2. 获取代码

```bash
git clone https://github.com/yaoqianxu-ll/noframe.git
cd noframe/deploy
cp .env.example .env
```

编辑 `.env`：

- 修改 `MYSQL_ROOT_PASSWORD`、`DB_PASSWORD`、`REDIS_PASSWORD`、`RABBITMQ_PASSWORD` 为强密码
- 填写真实域名 `DOMAIN`、`ADMIN_DOMAIN`、`SITE_URL`、`ADMIN_URL`
- 按需配置邮件与 OSS（不启用则使用本地存储 / 跳过邮件发送）
- 登录有效期与无操作超时可在管理后台「站点配置 → 安全配置」调整；也可用 `SA_TOKEN_TIMEOUT` / `SA_TOKEN_ACTIVE_TIMEOUT`（秒）设置默认值，数据库中的安全配置优先

> `.env` 已被 `.gitignore` 忽略，切勿提交真实密钥。

## 3. 配置 HTTPS 证书

### 3.1 生产证书（Let's Encrypt）

首次申请使用 webroot 模式（先启动一个临时 HTTP 服务，避免与正式 Nginx 的 443 配置冲突）：

```bash
cd deploy
mkdir -p nginx/certs nginx/letsencrypt nginx/www

# 启动临时 ACME HTTP 服务
docker run -d --rm --name noframe-acme -p 80:80 \
  -v "$PWD/nginx/www:/var/www/certbot:ro" \
  -v "$PWD/nginx/bootstrap.conf:/etc/nginx/conf.d/default.conf:ro" \
  nginx:1.27-alpine

# 申请证书
docker run --rm \
  -v "$PWD/nginx/letsencrypt:/etc/letsencrypt" \
  -v "$PWD/nginx/www:/var/www/certbot" \
  certbot/certbot certonly --webroot -w /var/www/certbot \
  -d example.com -d admin.example.com \
  --email you@example.com --agree-tos --no-eff-email

# 复制证书并关闭临时服务
cp nginx/letsencrypt/live/example.com/fullchain.pem nginx/certs/
cp nginx/letsencrypt/live/example.com/privkey.pem nginx/certs/
docker stop noframe-acme
```

续期（正式 Nginx 运行时通过 webroot 验证，无需停机）：

```bash
0 4 * * * cd /opt/noframe/deploy && docker run --rm -v "$PWD/nginx/letsencrypt:/etc/letsencrypt" -v "$PWD/nginx/www:/var/www/certbot" certbot/certbot renew --webroot -w /var/www/certbot --quiet && cp nginx/letsencrypt/live/example.com/fullchain.pem nginx/certs/ && cp nginx/letsencrypt/live/example.com/privkey.pem nginx/certs/ && docker exec noframe-nginx nginx -s reload
```

### 3.2 本地测试证书

```bash
cd deploy/nginx
DOMAIN=noframe.local ADMIN_DOMAIN=admin.noframe.local ./generate-self-signed.sh
```

并在 `/etc/hosts` 中添加：

```text
127.0.0.1 noframe.local admin.noframe.local
```

## 4. 构建与启动

```bash
cd deploy
docker compose --env-file .env up -d --build
```

服务说明：

| 容器 | 说明 | 是否暴露端口 |
| --- | --- | --- |
| `noframe-mysql` | MySQL 8 | 否 |
| `noframe-redis` | Redis 7（密码） | 否 |
| `noframe-rabbitmq` | RabbitMQ 3.13（持久化，聊天 / 通知消息队列） | 否 |
| `noframe-server` | Spring Boot API + Netty WebSocket（8090） | 否（Nginx 代理 `/ws/`） |
| `noframe-web` | 博客前台静态站 | 否 |
| `noframe-admin` | 管理后台静态站 | 否 |
| `noframe-nginx` | HTTPS 入口 | 80 / 443 |

首次启动时，MySQL 会自动执行：

- `database/schema.sql`
- `database/init-data.sql`

> 初始化脚本只在数据卷为空时执行。已有数据库升级时，手动执行迁移脚本：
>
> ```bash
> docker exec -i noframe-mysql mysql --default-character-set=utf8mb4 -uroot -p"$MYSQL_ROOT_PASSWORD" noframe < ../database/migration/20261211_social_realtime.sql
> docker exec -i noframe-mysql mysql --default-character-set=utf8mb4 -uroot -p"$MYSQL_ROOT_PASSWORD" noframe < ../database/migration/20261212_chat_private_key.sql
> docker exec -i noframe-mysql mysql --default-character-set=utf8mb4 -uroot -p"$MYSQL_ROOT_PASSWORD" noframe < ../database/migration/20261213_article_webhook_push.sql
> ```
>
> 必须带 `--default-character-set=utf8mb4`，否则容器内 mysql 客户端可能按 latin1 读取 UTF-8 脚本，导致中文配置变成乱码。
>
> 如需重建数据库：`docker compose down -v`（会删除全部数据）。

### 4.1 WebSocket（Netty）

- 后端在 `CHAT_WS_PORT`（默认 8090）启动 Netty WebSocket，路径 `/ws/chat`。
- Nginx 已配置 `/ws/` 的 `Upgrade` / `Connection` 转发；浏览器使用 `wss://<domain>/ws/chat?token=<token>`。
- 健康检查：`nc -z server 8090` 或查看后端日志 `Netty chat server started on port 8090`。

### 4.2 RabbitMQ

- 开发环境：`docker compose -f deploy/docker-compose.dev.yml up -d rabbitmq`，管理台 <http://localhost:15672>（`root / 123456`）。
- 生产环境：由 `deploy/docker-compose.yml` 启动，账号密码见 `deploy/.env` 的 `RABBITMQ_USERNAME` / `RABBITMQ_PASSWORD`。
- 队列：`noframe.chat.persist.queue`、`noframe.notify.push.queue`，均为 durable；消息持久化。
- 死信：`noframe.dlx.exchange` → `noframe.chat.dead.queue` / `noframe.notify.dead.queue`，消费重试 3 次后进入 DLQ。
- 若从早期开发版本升级（旧队列没有 `x-dead-letter-*` 参数），RabbitMQ 会报 `PRECONDITION_FAILED`。先停止 server，删除旧队列后重启：
  ```bash
  docker exec noframe-rabbitmq rabbitmqctl delete_queue noframe.chat.persist.queue
  docker exec noframe-rabbitmq rabbitmqctl delete_queue noframe.notify.push.queue
  docker compose --env-file .env up -d server
  ```

检查状态：

```bash
docker compose ps
docker compose logs -f server
curl -I https://example.com
```

## 5. 首次运营配置

1. 访问 `https://admin.example.com`，使用 `admin / admin123` 登录。
2. **立即修改默认管理员密码**（个人中心 → 修改密码），并考虑禁用 / 删除演示账号。
3. 进入「站点配置」填写网站名称、Logo、备案号、SEO 信息、社交链接；在「邮件配置」填写 SMTP 并发送测试邮件；在「存储配置」填写 OSS 参数（凭证不完整时自动使用本地存储）。
4. 配置 OSS 与邮件环境变量后重启后端：
   ```bash
   docker compose --env-file .env up -d server
   ```
5. 上传/替换 Banner，检查前台展示。

## 6. 可选：预渲染快照（SEO）

后台发布内容后，如需静态 HTML 快照：

```bash
cd noframe-web
npm ci
PRERENDER_API=https://example.com CHROME_PATH=/usr/bin/chromium npm run build --if-present  # 先构建
npm run prerender
```

然后将 `dist/` 作为静态站点部署（替换 `noframe-web` 容器镜像内容），或在构建机执行：

```bash
cd deploy
PRERENDER=true PRERENDER_API=https://example.com docker compose build web
docker compose up -d web
```

> 预渲染需要可访问的后端 API 与构建机上的 Chromium。后台修改站点配置和 Banner 不影响快照，前台仍会通过 API 实时更新；新增文章后重新执行预渲染即可更新详情页快照。

## 7. 数据库备份

```bash
cd deploy
./backup/backup.sh
```

- 默认输出到 `deploy/backups/`
- 默认保留 7 天
- 建议 crontab 每日执行：

```bash
0 3 * * * /opt/noframe/deploy/backup/backup.sh >> /var/log/noframe-backup.log 2>&1
```

恢复：

```bash
./backup/restore.sh /opt/noframe/deploy/backups/noframe-20260101-030000.sql.gz
```

### 后台备份面板

管理后台「系统设置 → 数据备份」提供可视化操作：

- 查看备份列表、大小与来源（面板手动 / 定时任务 / 恢复前快照 / 定时脚本），可立即备份、下载与删除；
- 恢复前自动生成 `noframe-pre-restore-*` 快照，并要求输入完整文件名确认；
- 定时备份：可新建每日任务，设置执行时间（HH:mm）与保留天数，服务端每 30 秒检查一次并记录上次结果、下次执行时间；
- 业务数据（文章、笔记、评论、用户等）可按 CSV / JSON 导出，用户数据不包含密码哈希。

生产镜像已内置 mysql-client，面板直接调用 `mysqldump` / `mysql`。备份目录由 `BACKUP_DIR` 指定：容器内默认 `/data/backups`，已挂载到 `deploy/backups`，与定时脚本共用同一目录和保留策略（`BACKUP_RETENTION_DAYS`，默认 7 天）。

本地开发直接运行后端且未安装 MySQL 客户端时，可在 `noframe-server/.env` 中设置：

```bash
BACKUP_DOCKER_CONTAINER=noframe-mysql
```

此时面板通过 `docker exec` 在 MySQL 容器内执行备份与恢复。

### 还原演练

备份面板提供「还原演练」：把备份恢复到临时数据库，校验表数量与核心表行数，完成后自动删除临时库，不会影响生产数据。

- 手动演练：备份文件行点击「演练」，或点击「演练最新备份」；
- 自动演练：默认每周日 04:00 执行，可通过 `BACKUP_VERIFY_CRON` 调整，`BACKUP_VERIFY_ENABLED=false` 关闭；
- 演练结果写入 `sys_backup_drill` 表并在面板展示，失败时 Prometheus 告警规则 `NoframeBackupDrillFailed` 会触发；
- 演练需要 `CREATE DATABASE` / `DROP DATABASE` 权限。建议在 `.env` 配置专用账号：

```bash
BACKUP_VERIFY_DB_USERNAME=noframe_verify
BACKUP_VERIFY_DB_PASSWORD=change-this-password
```

> 未配置专用账号时复用业务账号；业务账号通常没有建库权限，演练会记录失败原因，不影响正常备份。

## 8. 升级

```bash
cd noframe
git pull
cd deploy
docker compose --env-file .env up -d --build
```

- 升级前先备份数据库。
- 数据库结构变更放入 `noframe-server/noframe-bootstrap/src/main/resources/db/migration/`，命名 `V<版本>__<说明>.sql`，后端启动时由 Flyway 自动执行；已有库以 `schema.sql` 为基线（`baseline-version: 20261213000000`），无需手动执行。
- 如需临时关闭自动迁移（例如手工排查），设置 `FLYWAY_ENABLED=false`。
- 后端启动日志出现 `Started NoFrameApplication` 视为成功。

## 9. 日志与排障

```bash
docker compose logs -f server
docker compose logs -f nginx
docker compose logs -f mysql
```

常见问题：

| 问题 | 排查 |
| --- | --- |
| 502 Bad Gateway | 后端未启动或健康检查失败，查看 `server` 日志 |
| 证书错误 | `nginx/certs/fullchain.pem` / `privkey.pem` 是否存在且域名匹配 |
| 邮件验证码收不到 | 检查邮件环境变量、SMTP 端口与 `MAIL_ENABLED=true` |
| 上传失败（OSS） | 检查 Bucket CORS、STS/AccessKey 权限与 `OSS_PUBLIC_BASE_URL` |
| 数据库连接失败 | 确认 `.env` 密码与 MySQL 数据卷初始化状态 |
| 前端 404 | Nginx `try_files` 是否包含 `$uri/index.html` |
| 管理员丢失两步验证 | 登录页点击「用绑定邮箱验证码重置两步验证」；邮箱不可用时在服务器执行 `deploy/backup/reset-2fa.sh admin` |

## 10. 可观测性

可观测性组件默认不启动，需要时执行：

```bash
cd deploy
docker compose --profile observability up -d
```

| 服务 | 地址 | 说明 |
| --- | --- | --- |
| Prometheus | <http://127.0.0.1:9090> | 抓取后端与 RabbitMQ 指标 |
| Grafana | <http://127.0.0.1:3000> | 内置「NOFRAME 运行概览」仪表盘 |
| Alertmanager | <http://127.0.0.1:9093> | 告警分组、抑制与转发 |
| 后端管理端口 | `server:8081` | `/actuator/prometheus`，仅 Docker 内网 |

- 三个 Web 端口默认只绑定 `127.0.0.1`，远程查看请使用 SSH 隧道，不要直接暴露到公网；
- 指标覆盖 HTTP 流量与 P95、JVM 堆 / GC、HikariCP 连接池、慢 SQL、WebSocket 在线用户、RabbitMQ 队列积压；
- 慢 SQL 阈值由 `SQL_SLOW_THRESHOLD_MS` 控制（默认 500ms），日志只记录 Mapper 语句 ID，不记录参数；
- 告警链路：Prometheus → Alertmanager → 后端 `/api/v1/internal/alerts/alertmanager` → 飞书 / 钉钉；
- 飞书 / 钉钉的启用状态、类型、Webhook 地址与加签密钥可在管理后台「系统配置 → 告警配置」维护，保存后可直接发送测试告警；
- Webhook 地址留空时回退到 `.env` 的 `ALERT_WEBHOOK_*`；接收端令牌必须配置在 `.env`：

```bash
ALERT_WEBHOOK_TOKEN=change-this-alert-token   # 必须，Alertmanager 与后端共用
# 以下为可选的兜底配置；后台「告警配置」填写后会优先生效
ALERT_WEBHOOK_ENABLED=false
ALERT_WEBHOOK_TYPE=DINGTALK                   # 或 FEISHU
ALERT_WEBHOOK_URL=
ALERT_WEBHOOK_SECRET=
```

## 11. 安全检查

上线前请逐项完成 [security-checklist.md](security-checklist.md)。
