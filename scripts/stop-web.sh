#!/bin/bash
# MY2000 Web服务器停止脚本

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(dirname "$SCRIPT_DIR")"

PID_FILE="$PROJECT_DIR/web-server.pid"

# 停止Web服务器
echo "Stopping MY2000 Web Management System..."

# 检查PID文件是否存在
if [ ! -f "$PID_FILE" ]; then
    echo "Error: PID file not found"
    exit 1
fi

WEB_PID=$(cat "$PID_FILE")

# 检查进程是否存在
if ps -p $WEB_PID > /dev/null; then
    # 停止进程
    kill $WEB_PID
    
    # 等待进程结束
    sleep 2
    
    # 再次检查
    if ps -p $WEB_PID > /dev/null; then
        echo "Process still running, force killing..."
        kill -9 $WEB_PID
    fi
    
    echo "Web server stopped successfully"
else
    echo "Warning: Process with PID $WEB_PID is not running"
fi

# 清理PID文件
rm -f "$PID_FILE"