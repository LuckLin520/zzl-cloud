#!/usr/bin/env bash
# geo-portal 前端独立部署：本地构建 -> 备份远端 -> 上传静态产物 -> 同步 default.conf(变化才传) -> 重载 nginx
# 远端布局（见 docker-compose.yml 的 nginx volumes）：
#   静态产物  /app/nginx/web/geo-portal  （容器内 /etc/nginx/web/geo-portal）
#   站点配置  /app/nginx/conf.d/default.conf
# 备份统一放在远端 /app/backup 下（web-<时间戳>.tar.gz / default.conf-<时间戳>）。
#
# 用法：
#   bash deploy-portal.sh              # 构建 + 部署（交互确认）
#   bash deploy-portal.sh --skip-build # 只部署本地已有 out/（如刚构建完想重传）
#   bash deploy-portal.sh -y           # 非交互（确认全过，定时任务/脚本调用用）
# ======================== 配置区（从 .env 读取，勿在脚本硬编码） ========================
set -euo pipefail
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
if [[ -f "$ROOT_DIR/.env" ]]; then
  set -a
  # shellcheck disable=SC1091
  source "$ROOT_DIR/.env"
  set +a
fi
SSH_HOST="${SSH_HOST:-}"
SSH_USER="${SSH_USER:-root}"
SSH_PORT="${SSH_PORT:-22}"
API_DOMAIN="${API_DOMAIN:-}"
GEO_DOMAIN="${GEO_DOMAIN:-}"
PORTAL_DIR="geo-portal"                 # 本地前端目录
OUT_DIR="$PORTAL_DIR/out"               # next export 产物目录
REMOTE_WEB="${REMOTE_WEB:-/app/nginx/web/geo-portal}"  # 远端静态目录
REMOTE_CONF="${REMOTE_CONF:-/app/nginx/conf.d/default.conf}"
LOCAL_CONF="default.conf.template"       # 站点配置模板（部署时替换域名）
BACKUP_BASE="${BACKUP_BASE:-/app/nginx/backup}"        # 远端备份根目录
# ================================================================

SKIP_BUILD=0; ASSUME_YES=0
for a in "$@"; do
  case "$a" in
    --skip-build) SKIP_BUILD=1 ;;
    -y|--yes) ASSUME_YES=1 ;;
    *) echo "未知参数: $a（可用 --skip-build / -y）" >&2; exit 1 ;;
  esac
done

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
TS="$(date +%Y%m%d%H%M)"
log(){ echo "[$(date +%H:%M:%S)] $*"; }
err(){ echo "[ERROR] $*" >&2; exit 1; }
confirm(){
  [[ "$ASSUME_YES" == 1 ]] && return 0
  read -r -p "$1 (y/n): " ans
  [[ "$ans" == "y" || "$ans" == "Y" ]] || { log "已取消"; exit 0; }
}

SSH_OPTS=(-o StrictHostKeyChecking=no -o ConnectTimeout=10)
SSH=(ssh "${SSH_OPTS[@]}" -p "$SSH_PORT")
SCP=(scp "${SSH_OPTS[@]}" -P "$SSH_PORT")
DST="$SSH_USER@$SSH_HOST"

cd "$ROOT_DIR"
[[ -n "$SSH_HOST" ]] || err "缺少 SSH_HOST，请在 .env 中配置"
[[ -n "$API_DOMAIN" ]] || err "缺少 API_DOMAIN，请在 .env 中配置"
[[ -n "$GEO_DOMAIN" ]] || err "缺少 GEO_DOMAIN，请在 .env 中配置"
[[ -d "$PORTAL_DIR" ]] || err "未找到 $PORTAL_DIR"
[[ -f "$LOCAL_CONF" ]] || err "未找到 $LOCAL_CONF"

# ---------- 1. 本地构建（生产配置走 geo-portal/.env.production） ----------
if [[ "$SKIP_BUILD" == 1 ]]; then
  [[ -f "$OUT_DIR/index.html" ]] || err "$OUT_DIR/index.html 不存在，先正常构建一次"
  log "跳过构建，使用现有 $OUT_DIR"
else
  if [[ ! -d "$PORTAL_DIR/node_modules" ]]; then
    log "node_modules 缺失，先 npm ci 安装依赖"
    (cd "$PORTAL_DIR" && npm ci) || err "npm ci 失败"
  fi
  log "开始生产构建（npm run build，含混淆，耗时较长）"
  (cd "$PORTAL_DIR" && npm run build) || err "构建失败"
  [[ -f "$OUT_DIR/index.html" ]] || err "构建完成但 $OUT_DIR/index.html 不存在（检查 next.config.ts 是否有 output: 'export'）"
  log "构建完成：$OUT_DIR"
fi

# ---------- 2. 远端连通性 ----------
"${SSH[@]}" "$DST" "echo ok" >/dev/null || err "SSH 连接失败：$DST:$SSH_PORT"
log "目标 $DST:$SSH_PORT，时间戳 $TS"

# ---------- 3. 备份远端静态目录（存在才备） ----------
"${SSH[@]}" "$DST" "mkdir -p '$BACKUP_BASE/web'"
if "${SSH[@]}" "$DST" "test -d '$REMOTE_WEB'"; then
  bak="$BACKUP_BASE/web/geo-portal-$TS.tar.gz"
  "${SSH[@]}" "$DST" "tar -czf '$bak' -C '$(dirname "$REMOTE_WEB")' '$(basename "$REMOTE_WEB")'"
  log "已备份远端静态目录 -> $bak"
else
  log "远端 $REMOTE_WEB 不存在，跳过备份"
fi

# ---------- 4. 上传静态产物（先备份后清空，保证无残留旧文件） ----------
confirm "上传 $OUT_DIR 到远端 $REMOTE_WEB？"
"${SSH[@]}" "$DST" "rm -rf '$REMOTE_WEB' && mkdir -p '$REMOTE_WEB'"
"${SCP[@]}" -r "$OUT_DIR/." "$DST:$REMOTE_WEB/" || err "静态产物上传失败"
log "静态产物上传完成 -> $REMOTE_WEB"

# ---------- 5. default.conf 有变化才备份上传 ----------
RENDERED_CONF="$(mktemp)"
trap 'rm -f "$RENDERED_CONF"' EXIT
sed -e "s|__API_DOMAIN__|${API_DOMAIN}|g" -e "s|__GEO_DOMAIN__|${GEO_DOMAIN}|g" "$LOCAL_CONF" > "$RENDERED_CONF"
lh="$(sha256sum "$RENDERED_CONF" | cut -d' ' -f1)"
rh="$("${SSH[@]}" "$DST" "sha256sum '$REMOTE_CONF' 2>/dev/null | cut -d' ' -f1" 2>/dev/null || true)"
CONF_CHANGED=0
if [[ -n "$rh" && "$lh" == "$rh" ]]; then
  log "default.conf 未变化，跳过"
else
  tmp="$REMOTE_CONF.tmp"
  "${SCP[@]}" "$RENDERED_CONF" "$DST:$tmp" || { "${SSH[@]}" "$DST" "rm -f '$tmp'" 2>/dev/null || true; err "default.conf 上传失败，已清理 .tmp"; }
  if [[ -n "$rh" ]]; then
    bak="$REMOTE_CONF-$TS"
    "${SSH[@]}" "$DST" "mkdir -p '$BACKUP_BASE/conf' && cp '$REMOTE_CONF' '$BACKUP_BASE/conf/default.conf-$TS' && mv '$REMOTE_CONF' '$bak'"
    log "default.conf 已变化，备份旧文件 -> $bak（另存 $BACKUP_BASE/conf/default.conf-$TS）"
  else
    log "远端 default.conf 不存在，直接上传"
  fi
  "${SSH[@]}" "$DST" "mv '$tmp' '$REMOTE_CONF'"
  log "default.conf 上传完成"
  CONF_CHANGED=1
fi

# ---------- 6. 配置变化才重载 nginx（纯静态更新无需重载） ----------
if [[ "$CONF_CHANGED" == 1 ]]; then
  "${SSH[@]}" "$DST" "docker exec nginx nginx -t" || err "nginx -t 未通过，远端已备份，请手动检查"
  "${SSH[@]}" "$DST" "docker exec nginx nginx -s reload"
  log "nginx 已重载"
else
  log "配置无变化，无需重载 nginx"
fi

log "前端部署完成"
