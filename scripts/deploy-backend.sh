#!/usr/bin/env bash
# 部署后端到阿里云服务器
# 用法: SERVER=<服务器IP> SERVER_USER=root ./scripts/deploy-backend.sh
set -euo pipefail

SERVER="${SERVER:?请先设置服务器地址，例如 SERVER=1.2.3.4}"
SERVER_USER="${SERVER_USER:-root}"
REMOTE_DIR="${REMOTE_DIR:-/opt/xiqu-backend}"
JAR_NAME="xiqu-platform-0.0.1-SNAPSHOT.jar"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

echo ">>> 构建后端..."
cd "$ROOT/xiqu-backend"
mvn -q package -DskipTests

echo ">>> 上传 JAR 到 ${SERVER_USER}@${SERVER}..."
ssh "${SERVER_USER}@${SERVER}" "mkdir -p ${REMOTE_DIR}"
scp "target/${JAR_NAME}" "${SERVER_USER}@${SERVER}:${REMOTE_DIR}/"

echo ">>> 重启后端服务..."
ssh "${SERVER_USER}@${SERVER}" bash -s <<EOF
set -e
cd ${REMOTE_DIR}
# 停止旧进程
pkill -f "${JAR_NAME}" 2>/dev/null || true
sleep 2
# 启动新进程（后台运行，日志写入 app.log）
nohup java -jar ${JAR_NAME} --spring.profiles.active=prod > app.log 2>&1 &
echo "后端已启动，端口 8081"
EOF

echo ">>> 后端部署完成"
echo "    验证: curl http://${SERVER}:8081/api/test"
