#!/usr/bin/env bash
# 本地构建前后端产物
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"

echo ">>> 构建后端 JAR..."
cd "$ROOT/xiqu-backend"
mvn -q package -DskipTests
echo "    产物: xiqu-backend/target/xiqu-platform-0.0.1-SNAPSHOT.jar"

echo ">>> 构建前端 dist..."
cd "$ROOT/xiqu-frontend"
npm run build
echo "    产物: xiqu-frontend/dist/"

echo ">>> 构建完成"
