# Logback 生产级日志方案 - a3601-logback

## 项目概述

本项目是 a3601-logback（基础日志）和 a3602-logback（MDC + 业务日志）的合并升级版，
提供一套**生产就绪**的 Spring Boot Logback 日志解决方案。

## 功能特性

### 1. 通用日志（按级别分离）
| 文件 | 级别 | 说明 |
|------|------|------|
| `debug.log` | DEBUG | 仅 DEBUG 级别 |
| `info.log` | INFO | 仅 INFO 级别 |
| `warn.log` | WARN | 仅 WARN 级别 |
| `error.log` | ERROR | 仅 ERROR 级别 |
| `all.log` | ALL | 所有级别（不过滤） |

### 2. 业务日志（按业务分离）
| Logger | 文件 | 级别策略 |
|--------|------|----------|
| `ORDER_LOG` | `order_info.log` + `order_error.log` | INFO 及以上 + ERROR 单独 |
| `PAYMENT_LOG` | `payment_info.log` + `payment_error.log` | INFO 及以上 + ERROR 单独 |

### 3. MDC 链路追踪
- `traceId`: 请求唯一标识，支持上游传入（`X-Trace-Id` 请求头）
- `userId`: 用户标识，从 `X-User-Id` 请求头获取
- 异步线程池自动传递 MDC 上下文

### 4. 异步日志
- 使用 `AsyncAppender` 减少日志 IO 对业务线程的阻塞
- 队列大小 2048，`neverBlock=true` 避免日志堆积影响性能

## 项目结构

```
src/main/
├── java/com/github/axinger/
│   ├── A36LogbackApplication.java    # 启动类
│   ├── config/
│   │   ├── AsyncConfig.java          # 异步线程池（支持 MDC 传递）
│   │   ├── GlobalExceptionHandler.java # 全局异常处理
│   │   ├── MdcInterceptor.java       # MDC 拦截器
│   │   ├── MdcTaskDecorator.java     # MDC 异步传递装饰器
│   │   └── WebMvcConfig.java         # Web 配置
│   ├── controller/
│   │   ├── DemoController.java       # MDC 链路追踪测试
│   │   └── LogDemoController.java    # 业务日志测试
│   └── service/
│       ├── OrderService.java         # 订单业务
│       └── PaymentService.java       # 支付业务
└── resources/
    ├── application.yml               # 主配置
    ├── application-dev.yml           # 开发环境
    ├── application-prd.yml           # 生产环境
    ├── logback-spring.xml            # 日志主配置
    ├── logback-base.xml              # 基础日志配置
    └── logback-business.xml          # 业务日志配置
```

## API 接口

### 通用日志测试
```bash
curl http://localhost:13601/log/common
```

### MDC 链路追踪测试
```bash
# 同步请求
curl http://localhost:13601/demo/test1

# 异步请求（验证 MDC 传递）
curl http://localhost:13601/demo/async-test

# 带 traceId 和 userId
curl -H "X-Trace-Id: my-trace-123" -H "X-User-Id: user001" http://localhost:13601/demo/test1
```

### 业务日志测试
```bash
# 创建订单
curl -X POST "http://localhost:13601/log/order/create?orderNo=ORD001&productName=iPhone&amount=5999"

# 支付
curl -X POST "http://localhost:13601/log/payment/pay?payNo=PAY001&orderNo=ORD001&amount=5999"

# 完整流程
curl -X POST "http://localhost:13601/log/full-process?orderNo=ORD002&productName=iPad&amount=3999"

# 异常测试
curl -X POST "http://localhost:13601/log/order/error?orderNo=ORD003"
```

## 日志文件位置

| 环境 | 路径 |
|------|------|
| 开发 | `./logs/a3601-logback/` |
| 生产 | `/opt/logs/a3601-logback/` |

## 日志格式

```
%d{yyyy-MM-dd HH:mm:ss.SSS}  %-5level  ${PID} --- [%t] [%X{traceId}] [%X{userId}] %logger{80} : %msg%n

示例：
2026-07-26 14:30:25.123  INFO  12345 --- [http-nio-13601-exec-1] [abc-123-def] [user001] c.g.a.c.LogDemoController : 订单创建开始
```

## 生产环境部署建议

### 1. Docker 容器化
```dockerfile
FROM openjdk:17-jre-slim
VOLUME /opt/logs          # 日志持久化
COPY target/a3601-logback.jar app.jar
ENTRYPOINT ["java", "-jar", "/app.jar", "--spring.profiles.active=prd"]
```

```yaml
# docker-compose.yml
services:
  app:
    image: a3601-logback:latest
    environment:
      - SPRING_PROFILES_ACTIVE=prd
      - LOG_PATH=/opt/logs/a3601-logback
    volumes:
      - /data/logs:/opt/logs  # 挂载日志目录
```

### 2. Kubernetes
```yaml
apiVersion: v1
kind: Pod
spec:
  containers:
    - name: app
      image: a3601-logback:latest
      env:
        - name: SPRING_PROFILES_ACTIVE
          value: "prd"
      volumeMounts:
        - name: logs
          mountPath: /opt/logs
  volumes:
    - name: logs
      persistentVolumeClaim:
        claimName: app-logs-pvc
```

### 3. 日志采集（ELK / Loki）
```xml
<!-- 生产环境可添加 Logstash encoder 输出 JSON 格式 -->
<dependency>
    <groupId>net.logstash.logback</groupId>
    <artifactId>logstash-logback-encoder</artifactId>
    <version>7.4</version>
</dependency>
```

```xml
<!-- logback-spring.xml 中添加 -->
<appender name="LOGSTASH" class="net.logstash.logback.appender.LogstashTcpSocketAppender">
    <destination>logstash:5000</destination>
    <encoder class="net.logstash.logback.encoder.LogstashEncoder"/>
</appender>
```

### 4. 关键监控指标
| 指标 | 告警阈值 |
|------|----------|
| error.log 增长速率 | > 100条/分钟 |
| 日志目录磁盘使用 | > 80% |
| all.log 文件大小 | 单日 > 5GB |

## 构建运行

```bash
# 开发环境
mvn spring-boot:run

# 生产环境打包
mvn clean package -Pmy-prd -DskipTests

# 生产运行
java -jar target/a3601-logback.jar --spring.profiles.active=prd
```
