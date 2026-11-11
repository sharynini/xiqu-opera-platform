#!/usr/bin/env bash
# 部署前端到阿里云服务器（Nginx 静态目录）
# 用法: SERVER=<服务器IP> SERVER_USER=root ./scripts/deploy-frontend.sh
set -euo pipefail

SERVER="${SERVER:?请先设置服务器地址，例如 SERVER=1.2.3.4}"
SERVER_USER="${SERVER_USER:-root}"
REMOTE_DIR="${REMOTE_DIR:-/var/www/xiqu}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

echo ">>> 构建前端..."
cd "$ROOT/xiqu-frontend"
npm run build

echo ">>> 上传 dist 到 ${SERVER_USER}@${SERVER}:${REMOTE_DIR}..."
ssh "${SERVER_USER}@${SERVER}" "mkdir -p ${REMOTE_DIR}"
rsync -avz --delete dist/ "${SERVER_USER}@${SERVER}:${REMOTE_DIR}/"

echo ">>> 前端部署完成"
echo "    访问: http://${SERVER}"
echo ""
echo ">>> 若 API 请求失败，请在服务器配置 Nginx 代理："
echo "    参考 scripts/nginx-xiqu.conf"
echo "    sudo cp scripts/nginx-xiqu.conf /etc/nginx/conf.d/xiqu.conf"
echo "    sudo nginx -t && sudo systemctl reload nginx"
