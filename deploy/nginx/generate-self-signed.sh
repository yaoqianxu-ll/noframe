#!/usr/bin/env bash
# ============================================================
# 生成本地测试用自签名证书（生产环境请使用 Let's Encrypt）
# 用法：DOMAIN=noframe.local ADMIN_DOMAIN=admin.noframe.local ./generate-self-signed.sh
# ============================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
CERT_DIR="${CERT_DIR:-$SCRIPT_DIR/certs}"
DOMAIN="${DOMAIN:-noframe.local}"
ADMIN_DOMAIN="${ADMIN_DOMAIN:-admin.noframe.local}"

mkdir -p "$CERT_DIR"

openssl req -x509 -nodes -newkey rsa:2048 -days 365 \
  -keyout "$CERT_DIR/privkey.pem" \
  -out "$CERT_DIR/fullchain.pem" \
  -subj "/CN=$DOMAIN" \
  -addext "subjectAltName=DNS:$DOMAIN,DNS:$ADMIN_DOMAIN"

echo "自签名证书已生成：$CERT_DIR/fullchain.pem, $CERT_DIR/privkey.pem"
echo "将域名写入本机 hosts：127.0.0.1 $DOMAIN $ADMIN_DOMAIN"
