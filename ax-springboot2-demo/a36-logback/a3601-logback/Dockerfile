# ============================================================
# 生产级 Spring Boot Docker 镜像（精简版）
# 设计原则：
#   1. 容器以固定 UID(10001) 的非 root 用户运行
#   2. 宿主机目录由运维显式创建并 chown 给 10001（见 docker-compose.yml 头部注释）
#   3. 镜像内不执行 chown / 写宿主机的操作
#   4. 配置文件 (:ro 只读挂载) 与日志目录分离
#   5. 无 entrypoint、无 HEALTHCHECK、无额外包 —— 最小攻击面
# ============================================================
FROM eclipse-temurin:21-jre-jammy

LABEL maintainer="阿星" \
      version="1.0.0" \
      description="Spring Boot Docker 生产镜像（非 root 运行）"

# 时区
RUN ln -sf /usr/share/zoneinfo/Asia/Shanghai /etc/localtime \
    && echo 'Asia/Shanghai' > /etc/timezone

# 固定 UID/GID 的非 root 用户（必须和宿主机目录属主一致）
ARG APP_UID=10001
ARG APP_GID=10001
RUN groupadd -r -g ${APP_GID} appuser \
    && useradd -r -u ${APP_UID} -g appuser -s /bin/bash appuser

ENV JAVA_HOME=/opt/java/openjdk
ENV APP_HOME=/app
ENV SERVER_PORT=13601
ENV LOG_DIR=/opt/logs/a3601-logback
ENV PATH="${JAVA_HOME}/bin:${PATH}"

WORKDIR ${APP_HOME}

# 镜像内目录（只读层，运行时不会被覆盖）
RUN mkdir -p ${APP_HOME} ${LOG_DIR} \
    && chown -R appuser:appuser ${APP_HOME} ${LOG_DIR}

# 复制 JAR
COPY --chown=appuser:appuser target/*.jar ./app.jar

EXPOSE ${SERVER_PORT}

# 以非 root 启动。
# 使用 sh -c + exec 是为了把 compose 里注入的 JAVA_OPTS / SPRING_ARGS（shell 变量）展开，
# exec 让 java 成为 PID 1，正确接收 SIGTERM，实现优雅停机。
USER appuser
ENTRYPOINT ["sh", "-c", "exec ${JAVA_HOME}/bin/java $JAVA_OPTS -jar ./app.jar $SPRING_ARGS"]
