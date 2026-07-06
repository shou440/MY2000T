#!/bin/bash
# MY2000 Web服务器启动脚本

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(dirname "$SCRIPT_DIR")"

# 配置参数
NODE_PATH="/opt/my2000/bin/node"
SERVER_PATH="$PROJECT_DIR/web-server/server.js"
LOG_PATH="$PROJECT_DIR/logs/web-server.log"
PORT=3000  # 开发环境使用3000端口，ARM设备部署时可改为80

# 内存限制(MB)
MEMORY_LIMIT=128

# 启动Web服务器
echo "Starting MY2000 Web Management System..."
echo "Memory limit: ${MEMORY_LIMIT}MB"
echo "Port: ${PORT}"

# 检查Node.js是否存在
if [ ! -f "$NODE_PATH" ]; then
    echo "Error: Node.js not found at $NODE_PATH"
    exit 1
fi

# 启动服务器(带内存限制)
$NODE_PATH --max-old-space-size=${MEMORY_LIMIT} --max-semi-space-size=16 $SERVER_PATH >> $LOG_PATH 2>&1 &

WEB_PID=$!
echo "Web server started with PID: $WEB_PID"

# 保存PID到文件
echo $WEB_PID > "$PROJECT_DIR/web-server.pid"

# 等待服务器启动
sleep 2

# 检查服务器是否成功启动
if ps -p $WEB_PID > /dev/null; then
    echo "Web server started successfully"
    echo "Access URL: http://localhost:${PORT}"
else
    echo "Error: Web server failed to start"
    exit 1
fi