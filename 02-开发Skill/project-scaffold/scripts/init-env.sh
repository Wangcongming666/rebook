#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
TPL_FILE="${SCRIPT_DIR}/../templates/.env.example"
TARGET_DIR="${1:-03-源码}"
ENV_FILE="${TARGET_DIR}/.env"

mkdir -p "${TARGET_DIR}"
if [[ -f "${ENV_FILE}" ]]; then
  echo "[INFO] ${ENV_FILE} 已存在，跳过覆盖（如需重置请先手动备份删除）。"
else
  cp "${TPL_FILE}" "${ENV_FILE}"
  echo "[OK] 已基于模板生成 ${ENV_FILE}"
fi

for pkg in common controller application domain infrastructure; do
  mkdir -p "${TARGET_DIR}/backend/src/main/java/com/rednote/${pkg}"
done
echo "[OK] 已校验后端四层 + common 目录结构（对应开发视图 V2）。"
