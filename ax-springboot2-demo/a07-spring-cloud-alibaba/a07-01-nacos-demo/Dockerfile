# ===========================================================================
# a07-01-nacos-demo Docker 镜像
# 构建：docker build -t a07-01-nacos-demo .
# ===========================================================================
FROM eclipse-temurin:17-jre-jammy

LABEL maintainer="axinger" \
      version="1.0.0" \
      description="Nacos Config Demo"

# 时区 + 非 root 用户
RUN ln -sf /usr/share/zoneinfo/Asia/Shanghai /etc/localtime \
    && echo 'Asia/Shanghai' > /etc/timezone \
    && groupadd -r -g 10001 appuser \
    && useradd -r -u 10001 -g appuser appuser

ENV APP_HOME=/app \
    SERVER_PORT=10801

WORKDIR ${APP_HOME}

RUN mkdir -p /var/log/app \
    && chown -R appuser:appuser ${APP_HOME} /var/log/app

COPY --chown=appuser:appuser target/*.jar ./app.jar

USER appuser

EXPOSE ${SERVER_PORT}

ENTRYPOINT exec java ${JAVA_OPTS} -jar ./app.jar \
    --spring.profiles.active=${SPRING_PROFILES_ACTIVE:dev} \
    --server.port=${SERVER_PORT}
