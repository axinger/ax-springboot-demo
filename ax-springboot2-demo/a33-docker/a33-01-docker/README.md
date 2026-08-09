# a33-docker — Spring Boot Docker 生产级部署 Demo

> 合并原 a33-docker-jar 和 a33-docker-package，去冗余、修问题、符合生产要求。

## 快速开始

```bash
# 1. 构建
cd ax-springboot2-demo/a33-docker
mvn clean package -DskipTests

# 2. 启动（生产）
docker-compose -f docker-compose.yml up -d

# 3. 验证
curl http://localhost:13301/
curl http://localhost:13301/actuator/health

# 4. 查看日志
docker-compose logs -f

# 5. 停止
docker-compose down
```

## 目录结构

```
a33-docker/
├── Dockerfile                      # 生产镜像（jre、非 root、curl 健康检查）
├── docker-compose.yml              # 生产编排（资源限制、安全配置）
├── docker-compose.override.yml     # 开发覆盖（自动加载）
├── deploy.sh                       # 一键部署脚本
├── Jenkinsfile                     # CI/CD 流水线
├── bin/
│   ├── start.sh                    # 宿主机启动
│   ├── stop.sh                     # 优雅停机
│   └── app.service                 # systemd 服务
├── docker/config/
│   └── application-prd.yml         # 外部生产配置（挂载）
└── src/
```

## 部署方式

### 方式一：Docker Compose（推荐）

```bash
docker-compose up -d              # 开发（自动加载 override）
docker-compose -f docker-compose.yml up -d  # 生产
```

### 方式二：Docker 原生命令

```bash
docker build -t a33-docker:latest .
docker run -d \
  --name a33-docker \
  -p 13301:13301 \
  -v $(pwd)/docker/config:/app/config:ro \
  --memory=1g \
  --cpus=1 \
  --restart=unless-stopped \
  --security-opt=no-new-privileges \
  a33-docker:latest
```

### 方式三：宿主机 systemd

```bash
# 1. 复制 JAR 和脚本到 /opt/app
cp target/a33-docker.jar /opt/app/
cp -r bin /opt/app/
cp -r docker/config /opt/app/

# 2. 创建用户
groupadd -g 10001 appuser
useradd -u 10001 -g appuser appuser
chown -R appuser:appuser /opt/app /var/log/app

# 3. 安装 systemd 服务
cp bin/app.service /etc/systemd/system/a33-docker.service
systemctl daemon-reload
systemctl enable a33-docker
systemctl start a33-docker
```

## 生产要点

| 要点 | 实现 |
|------|------|
| 非 root 运行 | USER appuser (UID 10001) |
| 小镜像 | jre（非 jdk），体积减半 |
| 健康检查 | curl（jre-jammy 自带） |
| 容器感知 JVM | MaxRAMPercentage=75% |
| 配置外部化 | 挂载 docker/config，镜像不含配置 |
| 资源限制 | docker-compose deploy.resources |
| 禁止提权 | security_opt: no-new-privileges |
| 优雅停机 | stop.sh SIGTERM → SIGKILL |
| 日志持久化 | docker volume app-logs |

## 构建命令

```bash
# 构建 JAR
mvn clean package -DskipTests

# 构建镜像
docker build -t a33-docker:latest .

# 指定标签
TAG=v1.0.0 docker-compose build
```
