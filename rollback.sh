#!/usr/bin/env bash
# zzl-cloud 后端回滚
#   选服务 -> 选远端备份版本(jar) -> 安全备份当前版本 -> 恢复备份 -> 重建镜像重启容器
#   备份由 deploy.sh 在每次上传变化时自动产生：远端同目录 <原名>-<时间戳>.<后缀>
#   可选：同时回滚 Dockerfile / docker-compose.yml（deploy.sh 同样会备份这两个文件）
#
# 用法: bash rollback.sh [-y]      (-y 跳过二次确认，每个所选服务默认恢复最新备份)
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
REMOTE_BASE="${REMOTE_BASE:-/app/zzl-cloud}"
# ================================================================

ASSUME_YES=0
for a in "$@"; do
  case "$a" in
    -y|--yes) ASSUME_YES=1 ;;
    *) echo "未知参数: $a（可用 -y）" >&2; exit 1 ;;
  esac
done

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
COMPOSE_FILE="docker-compose.yml"
DOCKERFILE="Dockerfile"
TS="$(date +%Y%m%d%H%M)"

log(){ echo "[$(date +%H:%M:%S)] $*"; }
err(){ echo "[ERROR] $*" >&2; exit 1; }
confirm(){
  [[ "$ASSUME_YES" == 1 ]] && return 0
  read -r -p "$1 (y/n): " ans
  [[ "$ans" == "y" || "$ans" == "Y" ]] || { log "已取消"; exit 0; }
}

# [主名-时间戳.后缀]：与 deploy.sh 的 backup_name 同规则
backup_name(){
  local base ext; base="$(basename "$1")"
  if [[ "$base" == *.* ]]; then ext=".${base##*.}"; base="${base%.*}"; else ext=""; fi
  printf '%s/%s-%s%s' "$(dirname "$1")" "$base" "$TS" "$ext"
}
# 某文件的远端备份 glob：a/b.jar -> a/b-*.jar；Dockerfile -> Dockerfile-*
backup_glob(){
  local base ext; base="$(basename "$1")"
  if [[ "$base" == *.* ]]; then ext=".${base##*.}"; base="${base%.*}"; else ext=""; fi
  printf '%s/%s-*%s' "$(dirname "$1")" "$base" "$ext"
}

SSH_OPTS=(-o StrictHostKeyChecking=no -o ConnectTimeout=10)
SSH=(ssh "${SSH_OPTS[@]}" -p "$SSH_PORT")

# 列出远端备份（最新在前），每行一个绝对路径；无备份返回空
list_backups(){
  "${SSH[@]}" "$SSH_USER@$SSH_HOST" "ls -t $(backup_glob "$1") 2>/dev/null" 2>/dev/null || true
}

# 交互选择版本：$1=远端文件 $2=描述；选中备份路径只走 stdout（提示文字一律走 stderr，避免 $(...) 误捕获）
# 无备份返回非零；用户选 0 表示跳过时输出空并返回 2
pick_backup(){
  local remote_file="$1" label="$2" f n i choice
  mapfile -t files < <(list_backups "$remote_file")
  if [[ ${#files[@]} -eq 0 ]]; then
    log "$label 无远端备份，跳过" >&2
    return 1
  fi
  log "$label 可用备份（最新在前）：" >&2
  "${SSH[@]}" "$SSH_USER@$SSH_HOST" "ls -lt $(backup_glob "$remote_file") 2>/dev/null | awk '{print \$6, \$7, \$8, \$9}'" >&2 || true
  if [[ "$ASSUME_YES" == 1 ]]; then
    echo "${files[0]}"
    return 0
  fi
  echo "  0) 跳过，不回滚$label" >&2
  for i in "${!files[@]}"; do
    printf "  %d) %s\n" "$((i+1))" "$(basename "${files[$i]}")" >&2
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

# 服务名 -> compose 中的 JAR 路径
jar_of(){
  local s="$1" i
  for i in "${!svc_names[@]}"; do
    if [[ "${svc_names[$i]}" == "$s" ]]; then echo "${svc_jars[$i]}"; return 0; fi
  done
  return 1
}

# 单个服务回滚：恢复 jar -> 重建镜像重启容器；失败返回非零
# 重建失败时自动恢复回滚前版本并再重建一次，保证远端不残留起不来的包
rollback_one(){
  local svc="$1" jar remote bak safety
  jar="$(jar_of "$svc")" || { echo "[ERROR] 未知服务: $svc" >&2; return 1; }
  remote="$REMOTE_BASE/$jar"
  bak="$(pick_backup "$remote" "$svc jar")"
  case "$?" in
    1) echo "[WARN] $svc 无备份，跳过" >&2; return 1 ;;
    2) log "$svc 已跳过"; return 0 ;;
  esac
  log "$svc 将恢复为 $(basename "$bak")"
  [[ "$ASSUME_YES" == 1 ]] || confirm "确认回滚 $svc？" || return 1
  if "${SSH[@]}" "$SSH_USER@$SSH_HOST" "test -e '$remote'"; then
    safety="$(backup_name "$remote")"
    "${SSH[@]}" "$SSH_USER@$SSH_HOST" "cp '$remote' '$safety'" || return 1
    log "$svc 当前版本已安全备份 -> $(basename "$safety")"
  else
    safety=""
    log "$svc 远端当前无 jar，直接恢复备份"
  fi
  "${SSH[@]}" "$SSH_USER@$SSH_HOST" "cp '$bak' '$remote'" || return 1
  if "${SSH[@]}" "$SSH_USER@$SSH_HOST" "cd '$REMOTE_BASE' && docker compose up -d --build '$svc'"; then
    # 容器改名带备份时间戳后缀，便于区分回滚后的版本（如 zzl-geo-202610121433）
    suffix="$(basename "$bak" | grep -oE '[0-9]{12,}' | head -n1 || true)"
    if [[ -n "$suffix" ]]; then
      cid="$("${SSH[@]}" "$SSH_USER@$SSH_HOST" "cd '$REMOTE_BASE' && docker compose ps -q '$svc'" 2>/dev/null | head -n1 || true)"
      if [[ -n "$cid" ]]; then
        cname="$("${SSH[@]}" "$SSH_USER@$SSH_HOST" "docker inspect --format '{{.Name}}' '$cid' 2>/dev/null" | sed 's#^/##' || true)"
        if [[ -n "$cname" && "$cname" != *"$suffix"* ]]; then
          if "${SSH[@]}" "$SSH_USER@$SSH_HOST" "docker rename '$cid' '$cname-$suffix'"; then
            log "$svc 容器已改名 -> $cname-$suffix"
          else
            echo "[WARN] $svc 容器改名失败，不影响运行" >&2
          fi
        fi
      fi
    fi
    log "$svc 回滚成功（当前版本: $(basename "$bak")）"
    return 0
  fi
  echo "[ERROR] $svc 重建启动失败，恢复回滚前版本" >&2
  if [[ -n "$safety" ]]; then
    "${SSH[@]}" "$SSH_USER@$SSH_HOST" "cp '$safety' '$remote'" || { echo "[WARN] $svc 回滚前版本恢复失败，请手动检查远端 $remote" >&2; return 1; }
    if "${SSH[@]}" "$SSH_USER@$SSH_HOST" "cd '$REMOTE_BASE' && docker compose up -d --build '$svc'"; then
      log "$svc 已恢复回滚前版本并重启（$(basename "$safety")）"
    else
      echo "[ERROR] $svc 回滚前版本重启也失败，请手动检查" >&2
    fi
  else
    "${SSH[@]}" "$SSH_USER@$SSH_HOST" "rm -f '$remote'" 2>/dev/null || true
    log "$svc 无回滚前版本，已删除恢复的包，请手动处理"
  fi
  return 1
}

cd "$ROOT_DIR"
[[ -n "$SSH_HOST" ]] || err "缺少 SSH_HOST，请在 .env 中配置"
[[ -f "$COMPOSE_FILE" ]] || err "未找到 $COMPOSE_FILE"
[[ -f "$DOCKERFILE" ]]  || err "未找到 $DOCKERFILE"
"${SSH[@]}" "$SSH_USER@$SSH_HOST" "echo ok" >/dev/null || err "SSH 连接失败：$SSH_USER@$SSH_HOST:$SSH_PORT"
log "目标 $SSH_USER@$SSH_HOST:$SSH_PORT，时间戳 $TS"

# 1. 解析 compose 中 <服务名 -> build.args.JAR>（与 deploy.sh 同规则）
svc_names=(); svc_jars=()
while IFS=$'\t' read -r name jar; do
  jar="$(echo "$jar" | sed -E "s/^['\"]//; s/['\"]$//")"   # 去首尾引号
  svc_names+=("$name"); svc_jars+=("$jar")
done < <(awk '
  BEGIN{insvc=0; name=""}
  /^services:[[:space:]]*$/ {insvc=1; next}
  insvc && /^[A-Za-z]/ {insvc=0; name=""}
  insvc && /^  [-A-Za-z0-9_]+:[[:space:]]*$/ {sub(/^  /,""); sub(/:.*/,""); name=$0}
  insvc && name!="" && /^[[:space:]]+JAR:/ {sub(/^[[:space:]]+JAR:[[:space:]]*/,""); print name "\t" $0}
' "$COMPOSE_FILE")
[[ ${#svc_names[@]} -gt 0 ]] || err "未从 $COMPOSE_FILE 解析到带 build.args.JAR 的服务"

# 2. 交互选择服务
echo "可回滚服务："
for i in "${!svc_names[@]}"; do
  printf "  %d) %-16s jar: %s\n" "$((i+1))" "${svc_names[$i]}" "${svc_jars[$i]}"
done
echo "  a) 全部"
read -r -p "请选择(多选用逗号或空格分隔，如 1,2 或 a): " ans
ans="${ans//,/ }"
selected=()
if [[ "$ans" =~ ^[[:space:]]*[aA](ll)?[[:space:]]*$ ]]; then
  selected=("${svc_names[@]}")
else
  for n in $ans; do
    if [[ "$n" =~ ^[0-9]+$ ]] && (( n>=1 && n<=${#svc_names[@]} )); then
      selected+=("${svc_names[$((n-1))]}")
    else
      err "无效选择: $n"
    fi
  done
fi
[[ ${#selected[@]} -gt 0 ]] || err "未选择任何服务"

echo; echo "将回滚: ${selected[*]}"
[[ "$ASSUME_YES" == 1 ]] || confirm "确认开始?"

# 3. 逐服务恢复 jar 并重建启动；单个失败记录后继续
failed=()
for s in "${selected[@]}"; do
  log "==== 回滚服务: $s ===="
  if rollback_one "$s"; then
    log "$s 回滚成功"
  else
    failed+=("$s")
    log "[ERROR] $s 回滚失败，已记录，继续下一个"
  fi
done
"${SSH[@]}" "$SSH_USER@$SSH_HOST" "cd '$REMOTE_BASE' && docker compose ps"

if [[ ${#failed[@]} -eq 0 ]]; then
  log "全部服务回滚成功"
else
  log "[WARN] 仍有失败未处理: ${failed[*]}（回滚前版本均有时间戳安全备份，可手动恢复）"
fi
log "完成"
