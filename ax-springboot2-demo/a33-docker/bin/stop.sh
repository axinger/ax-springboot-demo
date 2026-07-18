#!/bin/bash
# ===========================================================================
# 应用停止脚本（优雅停机）
# 用法: ./stop.sh
# ===========================================================================

APP_DIR="/opt/app"
APP_NAME="a33-docker"
PID_FILE="${APP_DIR}/${APP_NAME}.pid"
TIMEOUT=30

# 获取 PID
if [ -f "$PID_FILE" ]; then
    PID=$(cat "$PID_FILE")
elif pgrep -f "${APP_NAME}.jar" >/dev/null; then
    PID=$(pgrep -f "${APP_NAME}.jar")
else
    echo "未找到运行中的进程"
    exit 0
fi

echo "停止应用 (PID: $PID)..."

# 优雅停机：SIGTERM
kill "$PID" 2>/dev/null || true

# 等待退出
COUNT=0
while [ $COUNT -lt $TIMEOUT ]; do
    if ! ps -p "$PID" >/dev/null 2>&1; then
        echo "应用已停止"
        rm -f "$PID_FILE"
        exit 0
    fi
    sleep 1
    COUNT=$((COUNT + 1))
done

# 强制终止
echo "超时，强制终止..."
kill -9 "$PID" 2>/dev/null || true
rm -f "$PID_FILE"
echo "已强制停止"
