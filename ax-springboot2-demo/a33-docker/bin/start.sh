#!/bin/bash
# ===========================================================================
# 应用启动脚本（宿主机直接运行模式）
# 用法: ./start.sh
# ===========================================================================

set -e

# 配置
APP_DIR="/opt/app"
APP_NAME="a33-docker"
JAR_FILE="${APP_DIR}/${APP_NAME}.jar"
LOG_DIR="/var/log/app"
PID_FILE="${APP_DIR}/${APP_NAME}.pid"
JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk-amd64}"

# JVM 参数
JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+UseG1GC -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=${LOG_DIR}"
SPRING_PROFILES_ACTIVE="${SPRING_PROFILES_ACTIVE:-prd}"

# 检查 JAR
if [ ! -f "$JAR_FILE" ]; then
    echo "错误: 找不到 JAR 文件 $JAR_FILE"
    exit 1
fi

# 检查是否已运行
if [ -f "$PID_FILE" ]; then
    OLD_PID=$(cat "$PID_FILE")
    if ps -p "$OLD_PID" >/dev/null 2>&1; then
        echo "应用已在运行 (PID: $OLD_PID)"
        exit 1
    fi
    rm -f "$PID_FILE"
fi

# 创建目录
mkdir -p "$LOG_DIR"

# 启动
echo "启动 ${APP_NAME}..."
nohup "${JAVA_HOME}/bin/java" $JAVA_OPTS \
    -jar "$JAR_FILE" \
    --spring.profiles.active="${SPRING_PROFILES_ACTIVE}" \
    --spring.config.import="optional:file:${APP_DIR}/config/" \
    >> "${LOG_DIR}/startup.log" 2>&1 &

echo $! > "$PID_FILE"
echo "启动成功, PID: $(cat "$PID_FILE")"
