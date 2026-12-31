#!/usr/bin/env bash
# zzl-cloud 交互式部署
#   选服务 -> 上传所选服务 jar(同名先备份) -> 启动所选服务容器
#   REMOTE_BASE为服务器所在的项目根目录，服务jar存放位置从docker-compose中build.args.JAR参数提取
#   Dockerfile/compose 每次比对内容(变化才备份上传)，jar 按所选服务上传。
#
# 用法: bash deploy.sh      (本地需已 mvn clean install -DskipTests)
# #  # 把本地公钥传到服务器(sshd配置PubkeyAuthentication改为yes)（或者在服务器手动添加公钥echo "ssh-ed25519 AAAAC3NzaC1...公钥内容..." >> ~/.ssh/authorized_keys）
# #  # 部署目标、端口、账号统一配置在项目根目录 .env（SSH_HOST / SSH_PORT / SSH_USER / REMOTE_BASE）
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
[[ -n "$SSH_HOST" ]] || { echo "[ERROR] 缺少 SSH_HOST，请在 $ROOT_DIR/.env 中配置" >&2; exit 1; }
# ================================================================
COMPOSE_FILE="docker-compose.yml"
DOCKERFILE="Dockerfile"
TS="$(date +%Y%m%d%H%M)"

log(){ echo "[$(date +%H:%M:%S)] $*"; }
err(){ echo "[ERROR] $*" >&2; exit 1; }

# [主名-时间戳.后缀]：a/b.jar -> a/b-202607091130.jar；Dockerfile -> Dockerfile-202607091130
backup_name(){
  local base ext; base="$(basename "$1")"
  if [[ "$base" == *.* ]]; then ext=".${base##*.}"; base="${base%.*}"; else ext=""; fi
  printf '%s/%s-%s%s' "$(dirname "$1")" "$base" "$TS" "$ext"
}

# 纯 ssh/scp：配了 SSH 密钥免密登录则全程零密码(推荐，见脚本下方说明)。
SSH_OPTS=(-o StrictHostKeyChecking=no -o ConnectTimeout=10)
SSH=(ssh "${SSH_OPTS[@]}" -p "$SSH_PORT")
SCP=(scp "${SSH_OPTS[@]}" -P "$SSH_PORT")

remote_sha(){ "${SSH[@]}" "$SSH_USER@$SSH_HOST" "sha256sum '$1' 2>/dev/null | cut -d' ' -f1" 2>/dev/null || true; }

# 文本文件：内容变化才处理，相同跳过。
# 上传流程：先以 .tmp 上传 -> 成功后备份旧文件 -> 去掉 .tmp 正式生效；传输失败则清理 .tmp
upload_text(){
  local local_file="$1" remote_file="$2" name tmp
  name="$(basename "$remote_file")"; tmp="$remote_file.tmp"
  local lh rh; lh="$(sha256sum "$local_file"|cut -d' ' -f1)"; rh="$(remote_sha "$remote_file")"
  if [[ -n "$rh" && "$lh" == "$rh" ]]; then log "$name 未变化，跳过"; return; fi
  # 1. 先以 .tmp 后缀上传，传输失败则清理残留 .tmp
  if ! "${SCP[@]}" "$local_file" "$SSH_USER@$SSH_HOST:$tmp"; then
    "${SSH[@]}" "$SSH_USER@$SSH_HOST" "rm -f '$tmp'" 2>/dev/null || true
    err "$name 上传失败，已清理 .tmp"
  fi
  # 2. 上传成功后备份旧文件(远端存在才备份)
  if [[ -n "$rh" ]]; then
    local bak; bak="$(backup_name "$remote_file")"
    "${SSH[@]}" "$SSH_USER@$SSH_HOST" "mv '$remote_file' '$bak'"
    log "$name 已变化，备份旧文件 -> $(basename "$bak")"
  else
    log "$name 远端不存在，直接上传"
  fi
  # 3. 备份完去掉 .tmp，正式生效
  "${SSH[@]}" "$SSH_USER@$SSH_HOST" "mv '$tmp' '$remote_file'"
  log "$name 上传完成"
}

# jar：本地在 */target/* 找构建产物。
# 上传流程：先以 .tmp 上传 -> 成功后备份旧文件 -> 去掉 .tmp 正式生效；传输失败则清理 .tmp
# 失败返回非零（由调用方决定终止还是记录后继续），不直接退出。
# 成功上传时把备份路径记到 UPLOAD_BAK（无备份则为空），供 deploy_one 失败回滚用。
UPLOAD_BAK=""
upload_jar(){
  local jar_val="$1" base remote local_jar tmp
  base="$(basename "$jar_val")"; remote="$REMOTE_BASE/$jar_val"
  local_jar="$(find "$ROOT_DIR" -type f -name "$base" -path "*/target/*" 2>/dev/null | head -n1 || true)"
  if [[ -z "$local_jar" ]]; then echo "[ERROR] 本地未找到 $base，请先在根目录执行 mvn clean install -DskipTests" >&2; return 1; fi
  UPLOAD_BAK=""
  "${SSH[@]}" "$SSH_USER@$SSH_HOST" "mkdir -p '$(dirname "$remote")'" || return 1
  tmp="$remote.tmp"
  # 1. 先以 .tmp 后缀上传，传输失败则清理残留 .tmp
  if ! "${SCP[@]}" "$local_jar" "$SSH_USER@$SSH_HOST:$tmp"; then
    "${SSH[@]}" "$SSH_USER@$SSH_HOST" "rm -f '$tmp'" 2>/dev/null || true
    echo "[ERROR] $base 上传失败，已清理 .tmp" >&2; return 1
  fi
  # 2. 上传成功后备份旧文件(远端存在才备份)
  if "${SSH[@]}" "$SSH_USER@$SSH_HOST" "test -e '$remote'"; then
    local bak; bak="$(backup_name "$remote")"
    "${SSH[@]}" "$SSH_USER@$SSH_HOST" "mv '$remote' '$bak'" || return 1
    UPLOAD_BAK="$bak"
    log "远端已存在 $base，备份旧文件 -> $(basename "$bak")"
  fi
  # 3. 备份完去掉 .tmp，正式生效
  "${SSH[@]}" "$SSH_USER@$SSH_HOST" "mv '$tmp' '$remote'" || return 1
  log "$base 上传完成 -> $remote"
}

# 服务名 -> compose 中的 JAR 路径
jar_of(){
  local s="$1" i
  for i in "${!svc_names[@]}"; do
    if [[ "${svc_names[$i]}" == "$s" ]]; then echo "${svc_jars[$i]}"; return 0; fi
  done
  return 1
}

# 单个服务的完整部署：上传 jar -> 重建镜像重启容器；失败返回非零
# 重建失败时自动回滚本次上传（远端恢复部署前状态），避免失败包残留、
# 下次被当成"旧版本"又备份一次，保证备份链里全是真实上过线的版本。
deploy_one(){
  local svc="$1" jar remote
  jar="$(jar_of "$svc")" || { echo "[ERROR] 未知服务: $svc" >&2; return 1; }
  remote="$REMOTE_BASE/$jar"
  upload_jar "$jar" || return 1
  if "${SSH[@]}" "$SSH_USER@$SSH_HOST" "cd '$REMOTE_BASE' && docker compose up -d --build '$svc'"; then
    return 0
  fi
  echo "[ERROR] $svc 重建启动失败，回滚本次上传" >&2
  if [[ -n "$UPLOAD_BAK" ]]; then
    if "${SSH[@]}" "$SSH_USER@$SSH_HOST" "rm -f '$remote' '$remote.tmp' && mv '$UPLOAD_BAK' '$remote'"; then
      log "$svc 已回滚：远端 jar 恢复为部署前版本（$(basename "$UPLOAD_BAK")），失败包已删除"
    else
      echo "[WARN] $svc jar 回滚失败，请手动检查远端 $remote 与 $UPLOAD_BAK" >&2
    fi
  else
    "${SSH[@]}" "$SSH_USER@$SSH_HOST" "rm -f '$remote' '$remote.tmp'" 2>/dev/null || true
    log "$svc 首部署失败，已删除本次上传（远端之前无旧版本）"
  fi
  return 1
}

cd "$ROOT_DIR"
[[ -f "$COMPOSE_FILE" ]] || err "未找到 $COMPOSE_FILE"
[[ -f "$DOCKERFILE" ]]  || err "未找到 $DOCKERFILE"
log "目标 $SSH_USER@$SSH_HOST:$SSH_PORT，时间戳 $TS"

# 1. 解析 compose 中 <服务名 -> build.args.JAR>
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
echo "可部署服务："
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

echo; echo "将部署: ${selected[*]}"
read -r -p "确认开始? (y/n): " ok
[[ "$ok" == "y" || "$ok" == "Y" ]] || { log "已取消"; exit 0; }

# 3. 远端根目录 + 上传 Dockerfile/compose(内容比对)
"${SSH[@]}" "$SSH_USER@$SSH_HOST" "mkdir -p '$REMOTE_BASE'"
upload_text "$DOCKERFILE"   "$REMOTE_BASE/$DOCKERFILE"
upload_text "$COMPOSE_FILE" "$REMOTE_BASE/$COMPOSE_FILE"

# 4-5. 逐服务上传 jar 并重建启动；单个失败记录后继续，不阻塞其他服务
failed=()
for s in "${selected[@]}"; do
  log "==== 部署服务: $s ===="
  if deploy_one "$s"; then
    log "$s 部署成功"
  else
    failed+=("$s")
    log "[ERROR] $s 部署失败，已记录，继续下一个"
  fi
done
"${SSH[@]}" "$SSH_USER@$SSH_HOST" "cd '$REMOTE_BASE' && docker compose ps"

# 6. 失败汇总 + 询问重试（只重试失败的服务，直到成功或用户放弃）
while [[ ${#failed[@]} -gt 0 ]]; do
  echo
  log "以下服务部署失败（${#failed[@]} 个）: ${failed[*]}"
  read -r -p "是否重试这些失败的服务? (y/n): " ok_retry
  if [[ "$ok_retry" != "y" && "$ok_retry" != "Y" ]]; then break; fi
  retry=("${failed[@]}"); failed=()
  for s in "${retry[@]}"; do
    log "==== 重试服务: $s ===="
    if deploy_one "$s"; then
      log "$s 重试成功"
    else
      failed+=("$s")
      log "[ERROR] $s 重试仍失败"
    fi
  done
  "${SSH[@]}" "$SSH_USER@$SSH_HOST" "cd '$REMOTE_BASE' && docker compose ps"
done
if [[ ${#failed[@]} -eq 0 ]]; then
  log "全部服务部署成功"
else
  log "[WARN] 仍有失败未处理: ${failed[*]}（远端旧 jar 均有时间戳备份，可手动回滚）"
fi

# 6. 检查 mysql 容器是否运行，未运行则提示是否启动（mysql 独立管理，不随业务服务自动拉起）
mysql_running="$("${SSH[@]}" "$SSH_USER@$SSH_HOST" "docker inspect -f '{{.State.Running}}' zzl-mysql 2>/dev/null || echo false")"
if [[ "$mysql_running" != "true" ]]; then
  log "mysql 容器(zzl-mysql)未运行"
  read -r -p "是否启动 mysql 容器? (y/n): " ok_mysql
  if [[ "$ok_mysql" == "y" || "$ok_mysql" == "Y" ]]; then
    "${SSH[@]}" "$SSH_USER@$SSH_HOST" "cd '$REMOTE_BASE' && docker compose up -d mysql"
    "${SSH[@]}" "$SSH_USER@$SSH_HOST" "cd '$REMOTE_BASE' && docker compose ps mysql"
    log "mysql 容器已启动"
  else
    log "已跳过 mysql 启动（service-sooboo 依赖 mysql，未启动将无法连接数据库）"
  fi
fi

log "完成"
