#!/usr/bin/env bash
# ============================================================
# 重置指定账号的 TOTP 两步验证（身份验证器与恢复码都丢失时的兜底）
# 用法：./reset-2fa.sh [username]
# 默认账号：admin
# 本地容器名不同时：MYSQL_CONTAINER=mysql-8.0.34 ./reset-2fa.sh admin
# ============================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ENV_FILE="${ENV_FILE:-$SCRIPT_DIR/../.env}"
USERNAME="${1:-admin}"
MYSQL_CONTAINER="${MYSQL_CONTAINER:-noframe-mysql}"

if [ -f "$ENV_FILE" ]; then
  set -a
  # shellcheck disable=SC1090
  source "$ENV_FILE"
  set +a
fi

DB_NAME="${DB_NAME:-noframe}"
DB_USER="${DB_USERNAME:-noframe}"
DB_PASS="${DB_PASSWORD:-}"

if ! [[ "$USERNAME" =~ ^[A-Za-z0-9_.@-]+$ ]]; then
  echo "用户名包含不支持的字符：$USERNAME"
  exit 1
fi
if [ -z "$DB_PASS" ]; then
  echo "未找到 DB_PASSWORD，请检查 $ENV_FILE"
  exit 1
fi

read -r -p "确认关闭账号 $USERNAME 的两步验证？输入 yes 继续: " CONFIRM
if [ "$CONFIRM" != "yes" ]; then
  echo "已取消"
  exit 0
fi

docker exec -e MYSQL_PWD="$DB_PASS" "$MYSQL_CONTAINER" mysql \
  -u"$DB_USER" --default-character-set=utf8mb4 "$DB_NAME" \
  -e "UPDATE sys_user SET totp_enabled = 0, totp_secret = NULL, totp_recovery_codes = '' WHERE username = '$USERNAME'; SELECT ROW_COUNT() AS updated;"

echo "完成：账号 $USERNAME 的两步验证已关闭，请立即重新登录并重新启用。"
