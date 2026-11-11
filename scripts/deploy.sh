#!/usr/bin/env bash
# 一键部署前后端到阿里云服务器
# 用法: SERVER=<服务器IP> SERVER_USER=root ./scripts/deploy.sh
set -euo pipefail

DIR="$(cd "$(dirname "$0")" && pwd)"

echo "========== 部署后端 =========="
bash "$DIR/deploy-backend.sh"

echo ""
echo "========== 部署前端 =========="
bash "$DIR/deploy-frontend.sh"

echo ""
echo "========== 全部部署完成 =========="
