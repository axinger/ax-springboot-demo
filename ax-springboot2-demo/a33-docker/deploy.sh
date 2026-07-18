#!/bin/bash
# ===========================================================================
# Spring Boot Docker 部署脚本
# 用法: ./deploy.sh [dev|prd]
# ===========================================================================

set -e

# 颜色
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m'

ENV="${1:-prd}"
TAG="${TAG:-$(date +%Y%m%d%H%M%S)}"

echo -e "${GREEN}开始部署: 环境=${ENV}, 镜像标签=${TAG}${NC}"

# 构建 JAR
echo -e "${YELLOW}步骤1: 构建应用...${NC}"
mvn clean package -DskipTests

# 构建镜像
echo -e "${YELLOW}步骤2: 构建 Docker 镜像...${NC}"
if [ "$ENV" = "dev" ]; then
    docker-compose build
else
    docker-compose -f docker-compose.yml build
fi

# 启动服务
echo -e "${YELLOW}步骤3: 启动服务...${NC}"
if [ "$ENV" = "dev" ]; then
    docker-compose up -d
else
    docker-compose -f docker-compose.yml up -d
fi

# 等待启动
echo -e "${YELLOW}步骤4: 等待服务就绪...${NC}"
for i in $(seq 1 30); do
    if curl -fsS http://localhost:13301/actuator/health >/dev/null 2>&1; then
        echo -e "${GREEN}✅ 服务启动成功!${NC}"
        echo -e "健康检查: http://localhost:13301/actuator/health"
        echo -e "应用首页: http://localhost:13301/"
        exit 0
    fi
    echo "等待中... ($i/30)"
    sleep 2
done

echo -e "${RED}❌ 服务启动超时，请检查日志:${NC}"
echo "docker-compose logs -f"
exit 1
