# Nginx 证书说明

`noframe.conf.template` 使用以下证书路径：

```text
/etc/nginx/certs/fullchain.pem
/etc/nginx/certs/privkey.pem
```

证书必须同时覆盖 `DOMAIN` 与 `ADMIN_DOMAIN`（SAN 证书或通配符证书）。

## Let's Encrypt 首次签发（webroot）

```bash
cd deploy
mkdir -p nginx/certs nginx/letsencrypt nginx/www

# 临时 ACME HTTP 服务
docker run -d --rm --name noframe-acme -p 80:80 \
  -v "$PWD/nginx/www:/var/www/certbot:ro" \
  -v "$PWD/nginx/bootstrap.conf:/etc/nginx/conf.d/default.conf:ro" \
  nginx:1.27-alpine

docker run --rm \
  -v "$PWD/nginx/letsencrypt:/etc/letsencrypt" \
  -v "$PWD/nginx/www:/var/www/certbot" \
  certbot/certbot certonly --webroot -w /var/www/certbot \
  -d example.com -d admin.example.com \
  --email you@example.com --agree-tos --no-eff-email

cp nginx/letsencrypt/live/example.com/fullchain.pem nginx/certs/
cp nginx/letsencrypt/live/example.com/privkey.pem nginx/certs/
docker stop noframe-acme
```

## 续期

正式 Nginx 运行时，`/.well-known/acme-challenge/` 会从 `nginx/www` 读取验证文件：

```bash
cd deploy
docker run --rm \
  -v "$PWD/nginx/letsencrypt:/etc/letsencrypt" \
  -v "$PWD/nginx/www:/var/www/certbot" \
  certbot/certbot renew --webroot -w /var/www/certbot --quiet
cp nginx/letsencrypt/live/example.com/fullchain.pem nginx/certs/
cp nginx/letsencrypt/live/example.com/privkey.pem nginx/certs/
docker exec noframe-nginx nginx -s reload
```

## 本地测试

```bash
DOMAIN=noframe.local ADMIN_DOMAIN=admin.noframe.local ./generate-self-signed.sh
```

本地浏览器需要信任自签名证书（或忽略警告）。
