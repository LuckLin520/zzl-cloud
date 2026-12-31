#!/usr/bin/env bash
# geo-portal 前端回滚：从远端备份恢复静态产物和/或 nginx 站点配置
# 备份由 deploy-f.sh 在每次部署时自动产生：
#   静态产物  /app/nginx/backup/web/geo-portal-<时间戳>.tar.gz
#   站点配置  /app/nginx/backup/conf/default.conf-<时间戳> 与 /app/nginx/conf.d/default.conf-<时间戳>
# 恢复前会先把当前版本再备份一次，回滚本身可被再次回滚。
#
# 用法：
#   bash rollback-f.sh                    # 交互选择范围 + 版本
#   bash rollback-f.sh --web-only         # 只回滚静态产物
#   bash rollback-f.sh --conf-only        # 只回滚站点配置
#   bash rollback-f.sh -y                 # 非交互：范围默认全部，各恢复最新备份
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
REMOTE_WEB="${REMOTE_WEB:-/app/nginx/web/geo-portal}"  # 远端静态目录
REMOTE_CONF="${REMOTE_CONF:-/app/nginx/conf.d/default.conf}"
BACKUP_BASE="${BACKUP_BASE:-/app/nginx/backup}"        # 远端备份根目录
# ================================================================

ASSUME_YES=0; SCOPE=""
for a in "$@"; do
  case "$a" in
    --web-only)  SCOPE="web" ;;
    --conf-only) SCOPE="conf" ;;
    -y|--yes) ASSUME_YES=1 ;;
    *) echo "未知参数: $a（可用 --web-only / --conf-only / -y）" >&2; exit 1 ;;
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
DST="$SSH_USER@$SSH_HOST"

cd "$ROOT_DIR"
[[ -n "$SSH_HOST" ]] || err "缺少 SSH_HOST，请在 .env 中配置"
"${SSH[@]}" "$DST" "echo ok" >/dev/null || err "SSH 连接失败：$DST:$SSH_PORT"
log "目标 $DST:$SSH_PORT，时间戳 $TS"

# 交互选择版本：$1=描述 $2...=glob 列表；选中备份路径只走 stdout（提示文字一律走 stderr，避免 $(...) 误捕获）
# 无备份返回非零；用户选 0 表示跳过时返回 2
pick_backup(){
  local label="$1"; shift
  local files choice i
  mapfile -t files < <("${SSH[@]}" "$DST" "ls -t $* 2>/dev/null" 2>/dev/null || true)
  if [[ ${#files[@]} -eq 0 ]]; then
    log "$label 无远端备份，跳过" >&2
    return 1
  fi
  log "$label 可用备份（最新在前）：" >&2
  "${SSH[@]}" "$DST" "ls -lt $* 2>/dev/null | awk '{print \$6, \$7, \$8, \$9}'" >&2 || true
  if [[ "$ASSUME_YES" == 1 ]]; then
    echo "${files[0]}"
    return 0
  fi
  echo "  0) 跳过，不回滚$label" >&2
  for i in "${!files[@]}"; do
    printf "  %d) %s\n" "$((i+1))" "${files[$i]}" >&2
  done
  read -r -p "请选择$label 版本(默认 1 最新，0 跳过): " choice
  choice="${choice:-1}"
  if [[ "$choice" == "0" ]]; then return 2; fi
  if [[ "$choice" =~ ^[0-9]+$ ]] && (( choice>=1 && choice<=${#files[@]} )); then
    echo "${files[$((choice-1))]}"
    return 0
  fi
  err "无效选择: $choice"
}

# ---------- 范围选择 ----------
if [[ -z "$SCOPE" ]]; then
  if [[ "$ASSUME_YES" == 1 ]]; then
    SCOPE="all"
  else
    echo "回滚范围："
    echo "  1) 静态产物 + 站点配置"
    echo "  2) 仅静态产物"
    echo "  3) 仅站点配置"
    read -r -p "请选择(默认 1): " sc
    case "${sc:-1}" in
      1) SCOPE="all" ;;
      2) SCOPE="web" ;;
      3) SCOPE="conf" ;;
      *) err "无效选择: $sc" ;;
    esac
  fi
fi
log "回滚范围: $SCOPE"

# ---------- 静态产物回滚 ----------
if [[ "$SCOPE" == "all" || "$SCOPE" == "web" ]]; then
  log "==== 回滚静态产物 ===="
  if bak="$(pick_backup "静态产物" "'$BACKUP_BASE/web/geo-portal-'*.tar.gz"); then
    :
  else
    rc=$?
    [[ $rc == 2 ]] && log "静态产物已跳过" || log "[WARN] 静态产物无备份，跳过"
    bak=""
  fi
  if [[ -n "${bak:-}" ]]; then
    log "选中备份内容预览："
    "${SSH[@]}" "$DST" "tar -tzf '$bak' | head -n 5"
    confirm "确认恢复 $bak 到 $REMOTE_WEB？"
    # 先安全备份当前版本（存在才备）
    if "${SSH[@]}" "$DST" "test -d '$REMOTE_WEB'"; then
      safety="$BACKUP_BASE/web/geo-portal-$TS.tar.gz"
      "${SSH[@]}" "$DST" "tar -czf '$safety' -C '$(dirname "$REMOTE_WEB")' '$(basename "$REMOTE_WEB")'" || err "当前版本备份失败"
      log "当前版本已安全备份 -> $safety"
    fi
    "${SSH[@]}" "$DST" "rm -rf '$REMOTE_WEB' && mkdir -p '$REMOTE_WEB' && tar -xzf '$bak' -C '$(dirname "$REMOTE_WEB")'" || err "静态产物恢复失败"
    "${SSH[@]}" "$DST" "test -f '$REMOTE_WEB/index.html'" || err "恢复后 $REMOTE_WEB/index.html 不存在，备份包可能异常，请手动检查"
    log "静态产物已恢复为 $bak（纯静态更新，无需重载 nginx）"
  fi
fi

# ---------- 站点配置回滚 ----------
if [[ "$SCOPE" == "all" || "$SCOPE" == "conf" ]]; then
  log "==== 回滚站点配置 ===="
  if bak="$(pick_backup "站点配置" "'$BACKUP_BASE/conf/default.conf-'* '$REMOTE_CONF-'*"); then
    :
  else
    rc=$?
    [[ $rc == 2 ]] && log "站点配置已跳过" || log "[WARN] 站点配置无备份，跳过"
    bak=""
  fi
  if [[ -n "${bak:-}" ]]; then
    confirm "确认恢复 $bak 到 $REMOTE_CONF？"
    # 先安全备份当前配置（存在才备）
    safety=""
    if "${SSH[@]}" "$DST" "test -e '$REMOTE_CONF'"; then
      safety="$BACKUP_BASE/conf/default.conf-$TS"
      "${SSH[@]}" "$DST" "mkdir -p '$BACKUP_BASE/conf' && cp '$REMOTE_CONF' '$safety'" || err "当前配置备份失败"
      log "当前配置已安全备份 -> $safety"
    fi
    "${SSH[@]}" "$DST" "cp '$bak' '$REMOTE_CONF'" || err "站点配置恢复失败"
    if "${SSH[@]}" "$DST" "docker exec nginx nginx -t"; then
      "${SSH[@]}" "$DST" "docker exec nginx nginx -s reload"
      log "站点配置已恢复为 $bak，nginx 已重载"
    else
      echo "[ERROR] nginx -t 未通过，恢复回滚前配置" >&2
      if [[ -n "$safety" ]]; then
        "${SSH[@]}" "$DST" "cp '$safety' '$REMOTE_CONF' && docker exec nginx nginx -s reload" || true
        log "已恢复回滚前配置（$safety）并重载"
      fi
      err "回滚的配置未通过 nginx -t，已还原，请手动检查 $bak"
    fi
  fi
fi

log "前端回滚完成"
