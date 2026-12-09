#!/usr/bin/env bash
# ============================================================
# NOFRAME MySQL 每日备份脚本
# 用法：./backup.sh
# 建议 crontab：
#   0 3 * * * /opt/noframe/deploy/backup/backup.sh >> /var/log/noframe-backup.log 2>&1
# ============================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ENV_FILE="${ENV_FILE:-$SCRIPT_DIR/../.env}"
BACKUP_DIR="${BACKUP_DIR:-$SCRIPT_DIR/../backups}"
RETENTION_DAYS="${RETENTION_DAYS:-7}"

if [ -f "$ENV_FILE" ]; then
  set -a
  # shellcheck disable=SC1090
  source "$ENV_FILE"
  set +a
fi

: "${MYSQL_ROOT_PASSWORD:?MYSQL_ROOT_PASSWORD is required}"
DB_NAME="${DB_NAME:-noframe}"

mkdir -p "$BACKUP_DIR"
STAMP="$(date +%Y%m%d-%H%M%S)"
TARGET="$BACKUP_DIR/noframe-$STAMP.sql.gz"

docker exec noframe-mysql mysqldump \
  -uroot -p"$MYSQL_ROOT_PASSWORD" \
  --single-transaction --routines --triggers \
  --default-character-set=utf8mb4 \
  "$DB_NAME" | gzip > "$TARGET"

find "$BACKUP_DIR" -name 'noframe-*.sql.gz' -type f -mtime +"$RETENTION_DAYS" -delete

echo "[$(date '+%F %T')] backup created: $TARGET ($(du -h "$TARGET" | cut -f1))"
