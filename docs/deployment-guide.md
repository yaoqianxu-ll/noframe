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

- 修改 `MYSQL_ROOT_PASSWORD`、`DB_PASSWORD`、`REDIS_PASSWORD` 为强密码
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
| `noframe-server` | Spring Boot API | 否 |
| `noframe-web` | 博客前台静态站 | 否 |
| `noframe-admin` | 管理后台静态站 | 否 |
| `noframe-nginx` | HTTPS 入口 | 80 / 443 |

首次启动时，MySQL 会自动执行：

- `database/schema.sql`
- `database/init-data.sql`

> 初始化脚本只在数据卷为空时执行。如需重建数据库：`docker compose down -v`（会删除全部数据）。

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

## 8. 升级

```bash
cd noframe
git pull
cd deploy
docker compose --env-file .env up -d --build
```

- 升级前先备份数据库。
- 数据库结构变更放入 `database/migration/` 并手动执行。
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

## 10. 安全检查

上线前请逐项完成 [security-checklist.md](security-checklist.md)。
