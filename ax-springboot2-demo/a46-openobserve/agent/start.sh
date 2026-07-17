#!/usr/bin/env bash
###############################################################################
# 启动脚本 - OpenTelemetry Java Agent 模式 (Linux / macOS)
#
# 用途: 将 Spring Boot 应用以无侵入方式接入 OpenObserve。
#       通过 javaagent 自动采集 Traces / Metrics / Logs，并通过 OTLP 协议发往 OpenObserve。
#
# 前提:
#   1. 已启动 OpenObserve: docker compose up -d   (默认 http://localhost:5080)
#   2. 已打包应用:          mvn clean package -DskipTests
#   3. 已安装 curl / wget 用于 Agent 自动下载
#
# 使用:
#   ./agent/start.sh                                                          # 默认方式启动
#   OTEL_AGENT_VERSION=1.30.0 ./agent/start.sh                                # 指定 Agent 版本
#   OTEL_EXPORTER_OTLP_ENDPOINT=http://oo.example.com:5080 ./agent/start.sh   # 指定 O2 地址
#
# 更多细节: 见 agent/README.md
###############################################################################
set -euo pipefail

# ------------------------------ 配置 (可通过环境变量覆盖) ------------------------------
# OpenTelemetry Java Agent 版本
AGENT_VERSION="${OTEL_AGENT_VERSION:-1.30.0}"
# Agent jar 本地存放路径
AGENT_JAR_DIR="${OTEL_AGENT_DIR:-$(dirname "$0")}"
AGENT_JAR="${AGENT_JAR_DIR}/opentelemetry-javaagent.jar"
# Agent 下载地址
AGENT_URL="https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/download/v${AGENT_VERSION}/opentelemetry-javaagent.jar"

# 应用 jar
APP_JAR="${APP_JAR:-$(dirname "$0")/../target/a46-openobserve-2026.06.01-2.7.jar}"

# OpenObserve 地址
OO_URL="${OO_URL:-http://localhost:5080}"
OO_ORG="${OO_ORG:-default}"
OO_USERNAME="${OO_USERNAME:-demo@demo.com}"
OO_PASSWORD="${OO_PASSWORD:-Complexpass#123}"

# 应用名
OTEL_SERVICE_NAME="${OTEL_SERVICE_NAME:-a46-openobserve-demo}"

# 日志文件路径 (Fluent bit tail 这个目录)
# Linux 默认: /opt/logs/{app_name}
LOG_FILE_PATH="${LOG_FILE_PATH:-/opt/logs/${OTEL_SERVICE_NAME}}"
export LOG_FILE_PATH

# ------------------------------ OTel Agent 导出配置 ------------------------------
# OTLP 协议: http/protobuf (推荐) 或 grpc
OTEL_EXPORTER_OTLP_PROTOCOL="${OTEL_EXPORTER_OTLP_PROTOCOL:-http/protobuf}"
# OpenObserve 兼容 OTLP：endpoint 填根路径即可，Agent 会自动拼接 /v1/traces /v1/metrics /v1/logs
export OTEL_EXPORTER_OTLP_ENDPOINT="${OTEL_EXPORTER_OTLP_ENDPOINT:-${OO_URL}}"
# OpenObserve 的 OTLP 需要 Basic Auth: base64(email:password)
AUTH_TOKEN=$(printf '%s:%s' "${OO_USERNAME}" "${OO_PASSWORD}" | base64)
export OTEL_EXPORTER_OTLP_HEADERS="Authorization=Basic ${AUTH_TOKEN}"

# 三种信号全部启用 OTLP 导出
export OTEL_TRACES_EXPORTER="${OTEL_TRACES_EXPORTER:-otlp}"
export OTEL_METRICS_EXPORTER="${OTEL_METRICS_EXPORTER:-otlp}"
export OTEL_LOGS_EXPORTER="${OTEL_LOGS_EXPORTER:-otlp}"

# 采样: 生产一般用 parentbased_traceid_ratio, 演示用 always_on
export OTEL_TRACES_SAMPLER="${OTEL_TRACES_SAMPLER:-always_on}"

# 指标导出间隔 (毫秒)
export OTEL_METRIC_EXPORT_INTERVAL="${OTEL_METRIC_EXPORT_INTERVAL:-30000}"

# 资源属性
export OTEL_RESOURCE_ATTRIBUTES="service.name=${OTEL_SERVICE_NAME},deployment.environment=dev,service.version=2026.06.01-2.7"

# 日志通过 OTLP 发送 (Agent 自动桥接 Logback → OTLP，无需自己实现 Appender)
export OTEL_LOGS_EXPORTER=otlp

# ------------------------------ 1. 检查 / 下载 Agent ------------------------------
if [ ! -f "${AGENT_JAR}" ]; then
    echo "[Agent] 未找到 ${AGENT_JAR}，开始下载 v${AGENT_VERSION} ..."
    mkdir -p "${AGENT_JAR_DIR}"
    if command -v curl &>/dev/null; then
        curl -fsSL -o "${AGENT_JAR}" "${AGENT_URL}"
    elif command -v wget &>/dev/null; then
        wget -q -O "${AGENT_JAR}" "${AGENT_URL}"
    else
        echo "[Error] 未找到 curl 或 wget，请手动下载："
        echo "  ${AGENT_URL}"
        echo "  放到 ${AGENT_JAR}"
        exit 1
    fi
    echo "[Agent] 下载完成: ${AGENT_JAR}"
fi

# ------------------------------ 2. 检查应用 jar ------------------------------
if [ ! -f "${APP_JAR}" ]; then
    echo "[Error] 未找到应用 jar: ${APP_JAR}"
    echo "请先运行: mvn clean package -DskipTests"
    exit 1
fi

# ------------------------------ 3. 检查 OpenObserve 连通性 ------------------------------
echo "[Agent] 检查 OpenObserve (${OO_URL}) 连通性 ..."
if curl -fsS "${OO_URL}/healthz" -o /dev/null 2>/dev/null; then
    echo "[Agent] OpenObserve 已运行 ✓"
else
    echo "[Warn] OpenObserve 未响应，请确认已启动: docker compose up -d"
fi

# ------------------------------ 4. 启动 ------------------------------
echo ""
echo "========================  启动参数  ========================"
echo "  OTEL_SERVICE_NAME                = ${OTEL_SERVICE_NAME}"
echo "  OTEL_EXPORTER_OTLP_ENDPOINT      = ${OTEL_EXPORTER_OTLP_ENDPOINT}"
echo "  OTEL_EXPORTER_OTLP_PROTOCOL      = ${OTEL_EXPORTER_OTLP_PROTOCOL}"
echo "  OTEL_TRACES_EXPORTER             = ${OTEL_TRACES_EXPORTER}"
echo "  OTEL_METRICS_EXPORTER            = ${OTEL_METRICS_EXPORTER}"
echo "  OTEL_LOGS_EXPORTER               = ${OTEL_LOGS_EXPORTER}"
echo "  OTEL_TRACES_SAMPLER              = ${OTEL_TRACES_SAMPLER}"
echo "  OTEL_RESOURCE_ATTRIBUTES         = ${OTEL_RESOURCE_ATTRIBUTES}"
echo "  OpenObserve 组织                  = ${OO_ORG}"
echo "  OpenObserve Stream (logs)         = springboot-log"
echo "================================================================"
echo ""

java \
    -javaagent:"${AGENT_JAR}" \
    -Dlogging.file.path="${LOG_FILE_PATH}" \
    -Dotel.service.name="${OTEL_SERVICE_NAME}" \
    -Dotel.exporter.otlp.endpoint="${OTEL_EXPORTER_OTLP_ENDPOINT}" \
    -Dotel.exporter.otlp.headers="${OTEL_EXPORTER_OTLP_HEADERS}" \
    -Dotel.exporter.otlp.protocol="${OTEL_EXPORTER_OTLP_PROTOCOL}" \
    -Dotel.traces.exporter="${OTEL_TRACES_EXPORTER}" \
    -Dotel.metrics.exporter="${OTEL_METRICS_EXPORTER}" \
    -Dotel.logs.exporter="${OTEL_LOGS_EXPORTER}" \
    -Dotel.traces.sampler="${OTEL_TRACES_SAMPLER}" \
    -Dotel.metric.export.interval="${OTEL_METRIC_EXPORT_INTERVAL}" \
    -Dotel.resource.attributes="${OTEL_RESOURCE_ATTRIBUTES}" \
    -jar "${APP_JAR}"
