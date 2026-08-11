@echo off
REM ###############################################################################
REM 启动脚本 - OpenTelemetry Java Agent 模式 (Windows)
REM
REM 用途: 将 Spring Boot 应用以无侵入方式接入 OpenObserve。
REM       通过 javaagent 自动采集 Traces / Metrics / Logs，并通过 OTLP 协议发往 OpenObserve。
REM
REM 前提:
REM   1. 已启动 OpenObserve: docker compose up -d
REM   2. 已打包应用:          mvn clean package -DskipTests
REM   3. 已安装 PowerShell (Win7+/Win10+ 自带)
REM
REM 使用 (PowerShell):
REM   .\agent\start.bat
REM   $env:OTEL_AGENT_VERSION="1.30.0"; .\agent\start.bat        REM 指定 Agent 版本
REM   $env:OO_URL="http://oo.example.com:5080"; .\agent\start.bat REM 指定 O2 地址
REM 更多细节: 见 agent\README.md
REM ###############################################################################

setlocal enabledelayedexpansion

rem ------------------------------ 配置 ------------------------------
set "AGENT_VERSION=1.30.0"
if not "%OTEL_AGENT_VERSION%"=="" set "AGENT_VERSION=%OTEL_AGENT_VERSION%"

set "AGENT_JAR_DIR=%~dp0"
set "AGENT_JAR=%AGENT_JAR_DIR%opentelemetry-javaagent.jar"
set "AGENT_URL=https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/download/v%AGENT_VERSION%/opentelemetry-javaagent.jar"

set "APP_JAR=%~dp0..\target\a46-openobserve-2026.09.01-2.7.jar"

set "OO_URL=http://localhost:5080"
if not "%OO_URL%"=="" set "OO_URL=%OO_URL%"

set "OO_ORG=default"
set "OO_USERNAME=admin@qq.com"
set "OO_PASSWORD=Abcd#1234"

set "OTEL_SERVICE_NAME=a46-openobserve-demo"
set "OTEL_EXPORTER_OTLP_PROTOCOL=http/protobuf"

rem 日志文件路径 (Fluent bit tail 这个目录)
rem Windows 默认: D:\opt\logs\{app_name}
if "%LOG_FILE_PATH%"=="" set "LOG_FILE_PATH=D:\opt\logs\%OTEL_SERVICE_NAME%"

rem ------------------------------ OTel 导出配置 ------------------------------
set "OTEL_EXPORTER_OTLP_ENDPOINT=%OO_URL%"

rem 计算 Basic Auth: base64(email:password)  -- 用 PowerShell 计算
for /f "usebackq delims=" %%i in (`powershell -NoProfile -Command "[Convert]::ToBase64String([System.Text.Encoding]::UTF8.GetBytes('%OO_USERNAME%:%OO_PASSWORD%'))"`) do set "AUTH_TOKEN=%%i"
set "OTEL_EXPORTER_OTLP_HEADERS=Authorization=Basic %AUTH_TOKEN%"

set "OTEL_TRACES_EXPORTER=otlp"
set "OTEL_METRICS_EXPORTER=otlp"
set "OTEL_LOGS_EXPORTER=otlp"
set "OTEL_TRACES_SAMPLER=always_on"
set "OTEL_METRIC_EXPORT_INTERVAL=30000"
set "OTEL_RESOURCE_ATTRIBUTES=service.name=%OTEL_SERVICE_NAME%,deployment.environment=dev,service.version=2026.09.01-2.7"

rem ------------------------------ 1. 检查 / 下载 Agent ------------------------------
if not exist "%AGENT_JAR%" (
    echo [Agent] 未找到 %AGENT_JAR%，开始下载 v%AGENT_VERSION% ...
    powershell -NoProfile -Command "Invoke-WebRequest -Uri '%AGENT_URL%' -OutFile '%AGENT_JAR%' -UseBasicParsing"
    if not exist "%AGENT_JAR%" (
        echo [Error] 下载失败，请手动下载:
        echo   %AGENT_URL%
        echo   放到 %AGENT_JAR%
        exit /b 1
    )
    echo [Agent] 下载完成: %AGENT_JAR%
)

rem ------------------------------ 2. 检查应用 jar ------------------------------
if not exist "%APP_JAR%" (
    echo [Error] 未找到应用 jar: %APP_JAR%
    echo 请先运行: mvn clean package -DskipTests
    exit /b 1
)

rem ------------------------------ 3. 检查 OpenObserve 连通性 ------------------------------
echo [Agent] 检查 OpenObserve (%OO_URL%) 连通性 ...
powershell -NoProfile -Command "try { $r = Invoke-WebRequest -Uri '%OO_URL%/healthz' -UseBasicParsing -TimeoutSec 3; if ($r.StatusCode -eq 200) { Write-Host '[Agent] OpenObserve 已运行' } } catch { Write-Warning 'OpenObserve 未响应，请确认已启动: docker compose up -d' }"

rem ------------------------------ 4. 启动 ------------------------------
echo.
echo ========================  启动参数  ========================
echo   OTEL_SERVICE_NAME                = %OTEL_SERVICE_NAME%
echo   OTEL_EXPORTER_OTLP_ENDPOINT      = %OTEL_EXPORTER_OTLP_ENDPOINT%
echo   OTEL_EXPORTER_OTLP_PROTOCOL      = %OTEL_EXPORTER_OTLP_PROTOCOL%
echo   OTEL_TRACES_EXPORTER             = %OTEL_TRACES_EXPORTER%
echo   OTEL_METRICS_EXPORTER            = %OTEL_METRICS_EXPORTER%
echo   OTEL_LOGS_EXPORTER               = %OTEL_LOGS_EXPORTER%
echo   OTEL_TRACES_SAMPLER              = %OTEL_TRACES_SAMPLER%
echo   OpenObserve 组织                  = %OO_ORG%
echo ================================================================
echo.

java ^
    -javaagent:"%AGENT_JAR%" ^
    -Dlogging.file.path="%LOG_FILE_PATH%" ^
    -Dotel.service.name="%OTEL_SERVICE_NAME%" ^
    -Dotel.exporter.otlp.endpoint="%OTEL_EXPORTER_OTLP_ENDPOINT%" ^
    -Dotel.exporter.otlp.headers="%OTEL_EXPORTER_OTLP_HEADERS%" ^
    -Dotel.exporter.otlp.protocol="%OTEL_EXPORTER_OTLP_PROTOCOL%" ^
    -Dotel.traces.exporter="%OTEL_TRACES_EXPORTER%" ^
    -Dotel.metrics.exporter="%OTEL_METRICS_EXPORTER%" ^
    -Dotel.logs.exporter="%OTEL_LOGS_EXPORTER%" ^
    -Dotel.traces.sampler="%OTEL_TRACES_SAMPLER%" ^
    -Dotel.metric.export.interval="%OTEL_METRIC_EXPORT_INTERVAL%" ^
    -Dotel.resource.attributes="%OTEL_RESOURCE_ATTRIBUTES%" ^
    -jar "%APP_JAR%"

endlocal
