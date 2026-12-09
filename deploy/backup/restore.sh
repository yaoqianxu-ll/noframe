#!/usr/bin/env bash
# ============================================================
# NOFRAME MySQL 备份恢复脚本
# 用法：./restore.sh /path/to/noframe-YYYYmmdd-HHMMSS.sql.gz
# 警告：恢复会覆盖当前数据库数据，请先停止写入并确认备份文件。
# ============================================================
set -euo pipefail

if [ $# -lt 1 ]; then
  echo "Usage: $0 <backup.sql.gz>"
  exit 1
fi

BACKUP_FILE="$1"
if [ ! -f "$BACKUP_FILE" ]; then
  echo "Backup file not found: $BACKUP_FILE"
  exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ENV_FILE="${ENV_FILE:-$SCRIPT_DIR/../.env}"

if [ -f "$ENV_FILE" ]; then
  set -a
  # shellcheck disable=SC1090
  source "$ENV_FILE"
  set +a
fi

: "${MYSQL_ROOT_PASSWORD:?MYSQL_ROOT_PASSWORD is required}"
DB_NAME="${DB_NAME:-noframe}"

read -r -p "确认恢复备份到数据库 $DB_NAME ? 输入 yes 继续: " CONFIRM
if [ "$CONFIRM" != "yes" ]; then
  echo "已取消"
  exit 0
fi

gunzip -c "$BACKUP_FILE" | docker exec -i noframe-mysql mysql \
  -uroot -p"$MYSQL_ROOT_PASSWORD" \
  --default-character-set=utf8mb4 \
  "$DB_NAME"

echo "恢复完成：$BACKUP_FILE"
