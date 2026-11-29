#!/usr/bin/env bash
# ============================================================
# 餐易订备份：MySQL 全库 + 上传文件目录 files/
# 用法：bash deploy/backup.sh [备份根目录]（默认 /var/backups/food）
# 建议：crontab 每天凌晨执行；备份产物必须再同步一份到服务器之外
#       （对象存储/另一台机器），只存本机等于没有备份。
# 保留：最近 7 份。
# 恢复：见 deploy/README.md 的「备份与恢复」一节；上线后至少实测一次恢复。
# ============================================================
set -euo pipefail
BACKUP_ROOT="${1:-/var/backups/food}"
APP_DIR="${APP_DIR:-/opt/food}"
STAMP="$(date +%Y%m%d-%H%M%S)"
DEST="$BACKUP_ROOT/$STAMP"
mkdir -p "$DEST"

# 环境变量（MYSQL_* 与 /etc/food/food.env 保持一致）
: "${MYSQL_DATABASE:=food}" "${MYSQL_USERNAME:=food}"
if [ -z "${MYSQL_PASSWORD:-}" ] && [ -f /etc/food/food.env ]; then
  # shellcheck disable=SC1091
  set -a; . /etc/food/food.env; set +a
fi

echo "==> 备份 MySQL 数据库 $MYSQL_DATABASE"
mysqldump -u"$MYSQL_USERNAME" -p"$MYSQL_PASSWORD" \
  --single-transaction --routines --triggers "$MYSQL_DATABASE" \
  | gzip > "$DEST/db.sql.gz"

echo "==> 备份上传文件目录 $APP_DIR/files"
if [ -d "$APP_DIR/files" ]; then
  tar -czf "$DEST/files.tar.gz" -C "$APP_DIR" files
else
  echo "    （files/ 不存在，跳过）"
fi

echo "==> 清理 7 份之外的旧备份"
ls -1dt "$BACKUP_ROOT"/*/ 2>/dev/null | tail -n +8 | xargs -r rm -rf

echo "备份完成：$DEST"
ls -lh "$DEST"
