#!/usr/bin/env bash
set -euo pipefail

SRC_DIR="${1:-03-源码}"
COMPOSE_FILE="${SRC_DIR}/docker-compose.yml"
BACKEND_DF="${SRC_DIR}/backend/Dockerfile"
FRONTEND_DF="${SRC_DIR}/frontend/Dockerfile"

ENV_EXAMPLE="${SRC_DIR}/.env.example"

echo "[deploy-check] 正在校验容器化部署制品..."
for f in "${COMPOSE_FILE}" "${BACKEND_DF}" "${FRONTEND_DF}" "${ENV_EXAMPLE}"; do
  if [[ ! -f "${f}" ]]; then
    echo "❌ 缺少关键部署文件: ${f}"
    exit 1
  fi
done

HEALTHCHECK_COUNT=$(grep -c "healthcheck:" "${COMPOSE_FILE}")
if [[ "${HEALTHCHECK_COUNT}" -lt 4 ]]; then
  echo "❌ docker-compose.yml 需为 MySQL/Redis/RabbitMQ/MinIO 全部 4 个中间件配置 healthcheck（当前仅 ${HEALTHCHECK_COUNT} 个）"
  exit 1
fi
HEALTHY_DEP_COUNT=$(grep -c "condition: service_healthy" "${COMPOSE_FILE}")
if [[ "${HEALTHY_DEP_COUNT}" -lt 4 ]]; then
  echo "❌ backend 需对 4 个基础中间件全部配置 condition: service_healthy（当前仅 ${HEALTHY_DEP_COUNT} 个）"
  exit 1
fi
if grep -Eq 'JWT_SECRET:\s*\$\{JWT_SECRET:-' "${COMPOSE_FILE}"; then
  echo "❌ docker-compose.yml 禁止包含明文 JWT_SECRET 回退值"
  exit 1
fi
grep -q "AS builder" "${BACKEND_DF}" || { echo "❌ backend/Dockerfile 未使用多阶段构建"; exit 1; }
grep -q "AS builder" "${FRONTEND_DF}" || { echo "❌ frontend/Dockerfile 未使用多阶段构建"; exit 1; }

if [[ -d "${SRC_DIR}/frontend/node_modules" ]] || [[ -d "${SRC_DIR}/frontend/dist" ]] || [[ -d "${SRC_DIR}/backend/target" ]]; then
  echo "⚠️  检测到 node_modules / dist / target 构建产物目录，提交压缩包前请清理以防体积超 200MB！"
fi

echo "✅ Docker 多阶段构建、四中间件健康检查与零明文密钥静态校验通过！"
