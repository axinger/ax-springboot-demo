# ===========================================================================
# Spring Boot Docker 生产镜像（配置外部化方案）
# 特点：非 root 运行、容器感知 JVM、curl 健康检查、配置完全外部化
# ===========================================================================
FROM eclipse-temurin:21-jre-jammy

LABEL maintainer="阿星" \
      version="1.0.0" \
      description="Spring Boot Docker 生产镜像"

# 时区 + 非 root 用户（合并为一层，减少镜像体积）
RUN ln -sf /usr/share/zoneinfo/Asia/Shanghai /etc/localtime \
    && echo 'Asia/Shanghai' > /etc/timezone \
    && groupadd -r -g 10001 appuser \
    && useradd -r -u 10001 -g appuser appuser

# 仅保留镜像内常量（运行时变量通过 docker-compose environment 注入）
ENV APP_HOME=/app
ENV SERVER_PORT=13301

WORKDIR ${APP_HOME}

# 创建目录并设置权限
RUN mkdir -p ${APP_HOME}/config /var/log/app \
    && chown -R appuser:appuser ${APP_HOME} /var/log/app

# 复制 JAR 包（--chown 避免额外 chown 层）
COPY --chown=appuser:appuser target/*.jar ./app.jar

# 切换为非 root 用户（安全底线）
USER appuser

# 健康检查（使用 curl，jre-jammy 自带）
HEALTHCHECK --interval=30s --timeout=3s --start-period=60s --retries=3 \
    CMD curl -fsS http://localhost:${SERVER_PORT}${SERVER_CONTEXT_PATH}actuator/health || exit 1

EXPOSE ${SERVER_PORT}

# 启动命令：配置优先从外部挂载目录读取
ENTRYPOINT exec java ${JAVA_OPTS} -jar ./app.jar \
    --spring.profiles.active=${SPRING_PROFILES_ACTIVE} \
    --spring.config.import=${SPRING_CONFIG_IMPORT}
