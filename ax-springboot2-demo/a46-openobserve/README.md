# a46-openobserve — Spring Boot 2.7 + OpenObserve 可观测性集成 Demo

[OpenObserve](https://openobserve.ai/)（简称 O2）是一个用 Rust 编写的开源云原生可观测性平台，定位为 Elasticsearch / Splunk / Datadog 的替代品，核心卖点是：

* **Elasticsearch 兼容**：支持 ES 风格的 `_bulk` / `_json` ingestion API 与 SQL 查询
* **一体化**：日志 (Logs)、指标 (Metrics)、链路 (Traces) 统一存储
* **资源占用低**：比 ELK 低一个数量级
* **Rust 实现**：高性能 + S3/本地存储

---

## 1. 技术栈

| 组件 | 版本 |
| --- | --- |
| Spring Boot | 2.7.18 |
| Java | 21 |
| OpenObserve | docker 最新版 |
| OpenTelemetry Java Agent | 1.30.0（方案一） |
| Fluent Bit | 3.0（方案二） |

---

## 2. OpenObserve 快速部署

```bash
# docker-compose.yml
version: "3"
services:
  openobserve:
    image: openobserve/openobserve:latest
    container_name: openobserve
    restart: unless-stopped
    ports:
      - "5080:5080"
    volumes:
      - data:/data
    environment:
      ZO_ROOT_USER_EMAIL: "admin@qq.com"
      ZO_ROOT_USER_PASSWORD: "Abcd#1234"
volumes:
  data:
```

启动后访问 **http://localhost:5080**，账号 `admin@qq.com` / `Abcd#1234`。

---

## 3. 两种集成方案

本模块提供两套对接 OpenObserve 的方式，按需选用：

| | 方案一: OTel Java Agent（零代码） | 方案二: Fluent Bit（节点级） |
| --- | --- | --- |
| **信号** | Traces / Metrics / Logs | Logs |
| **侵入** | 零代码 | 零代码 |
| **Trace ↔ Log 关联** | 自动在 Log 中注入 `trace_id` / `span_id` | 无 Trace，仅 Log |
| **采集位置** | 应用进程内（字节码改写） | 节点 / 容器（tail 文件） |
| **适合场景** | 快速获取完整可观测性 | 遗留系统、多语言、容器化环境 |
| **详情** | [`agent/README.md`](agent/README.md) | 本章下方 |

> 两种方案**不冲突**，可以同时使用。常见组合：
> - 应用内：OTel Agent 做 Trace + Metric + 业务 Log
> - 节点级：Fluent Bit 采集容器 stdout、Nginx/Redis 等中间件日志
> - 最终都汇入 OpenObserve 统一查询

---

### 3.1 方案一功能点（OTel Java Agent）

工作原理: 通过 `javaagent` 在类加载前修改字节码，自动拦截 Spring MVC / JDBC / Logback 等 100+ 框架，生成 Span / Metric / Log 并通过 OTLP 发往 OpenObserve。

| 文件 | 职责 |
| --- | --- |
| `agent/start.sh` | Linux/macOS 启动脚本（自动下载 Agent、设置 OTLP、拉起应用） |
| `agent/start.bat` | Windows 启动脚本 |
| `agent/README.md` | 方案一详细文档 |

```bash
# Linux / macOS
./agent/start.sh

# Windows (PowerShell)
.\agent\start.bat
```

详见 → [`agent/README.md`](agent/README.md)

### 3.2 方案二功能点（Fluent Bit）

**特点**: 与应用完全解耦，通过 tail 采集日志文件 → 解析 → HTTP POST 发到 OpenObserve。

**项目文件:**

| 文件 | 职责 |
| --- | --- |
| `docker-compose.yml` | 编排 OpenObserve + Fluent Bit（端口 5080 / 2020） |
| `fluent-bit.conf` | Fluent Bit 配置（tail 采集 + HTTP 输出到 O2） |
| `parsers.conf` | Spring Boot 默认日志格式的正则解析器 |
| `.env.example` | 环境变量模板（OpenObserve 连接 + 鉴权） |
| `.gitignore` | 忽略 `.env`（含密码）和 `logs/`（生成的日志） |

**Fluent Bit 管道:**

```
./logs/*.log (logback FILE appender 写出)
    ↓ tail 采集
    ↓ springboot regex 解析 (时间/线程/级别/logger/消息)
    ↓ record_modifier 加字段 (source/collector/env)
    ↓ HTTP POST /api/{org}/{stream}/_json (gzip)  →  OpenObserve
```

**快速开始:**

```bash
# 1. 复制环境变量模板并编辑真实值
cp .env.example .env

# 2. 启动 OpenObserve + Fluent Bit
docker compose up -d

# 3. 启动 Spring Boot 应用
mvn spring-boot:run

# 4. 触发日志
curl http://localhost:8080/openobserve/emit

# 5. 查看
#    OpenObserve UI:  http://localhost:5080        -> Logs -> springboot-log
#    Fluent Bit 监控: http://localhost:2020/api/v1/metrics
```

---

## 4. 应用配置

`application.yml`:

```yaml
server:
  port: 8080

spring:
  application:
    name: a46-openobserve-demo

logging:
  config: classpath:logback-spring.xml
  level:
    root: INFO
```

`logback-spring.xml` 保留 CONSOLE + FILE appender（Fluent Bit tail `logs/*.log`），不再内含 OpenObserve 直连。

---

## 5. 运行与测试

### 5.1 演示接口

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/openobserve/ping` | 健康检查，触发 INFO 日志 |
| GET | `/openobserve/emit` | 触发 trace / debug / info / warn / error 五级日志（含异常堆栈） |

```bash
curl http://localhost:8080/openobserve/ping
curl http://localhost:8080/openobserve/emit
```

### 5.2 方案一实操：OTel Agent

```bash
./agent/start.sh
# 触发日志
curl http://localhost:8080/openobserve/emit
# 打开 OpenObserve UI: http://localhost:5080
#   - Logs 页面看到 trace_id / span_id 自动出现在每条日志里
#   - Traces 页面看到完整请求链路
#   - Metrics 页面执行 PromQL 如 jvm_memory_used_bytes
```

详见 → [`agent/README.md`](agent/README.md)

### 5.3 方案二实操：Fluent Bit

```bash
cp .env.example .env
docker compose up -d

mvn spring-boot:run
curl http://localhost:8080/openobserve/emit

# 验证
#   OpenObserve UI:  http://localhost:5080        -> Logs -> springboot-log
#   Fluent Bit 监控: http://localhost:2020/api/v1/metrics
#   Fluent Bit 日志: docker logs -f fluent-bit

# 停止
docker compose down
```

---

## 6. 常见问题

**Q: 两种方案可以同时开吗？**
A: 可以，但日志会双份。建议二选一，或者 Agent + Fluent Bit 采集不同来源（Agent 采集应用自身，Fluent Bit 采集中间件/遗留系统日志）。

**Q: OpenObserve 的 OTLP 端口不是 5080 吗？**
A: 5080 是 O2 统一的 HTTP 端口（Web UI + REST + OTLP/HTTP）。OTLP gRPC 走 5081，Agent 默认用 `http/protobuf` 走 5080。

**Q: Fluent Bit 怎么换 OpenObserve 的地址？**
A: 编辑 `.env` 里 `OO_HOST` / `OO_PORT`，或者直接改 `docker-compose.yml` 里的 environment。`OO_AUTH` 用 `printf '%s:%s' "邮箱" "密码" | base64` 生成。

**Q: 生产采样策略怎么配？**
A: 在 `agent/start.sh` 里把 `OTEL_TRACES_SAMPLER` 改成 `parentbased_traceid_ratio` 并设 `OTEL_TRACES_SAMPLER_ARG=0.1`（10% 采样）。

---

## 7. 目录结构

```
a46-openobserve/
├── pom.xml
├── README.md
├── .env.example                           # 方案二: Fluent Bit 环境变量模板
├── .gitignore
├── docker-compose.yml                     # 方案二: OpenObserve + Fluent Bit 编排
├── fluent-bit.conf                        # 方案二: Fluent Bit 配置
├── parsers.conf                           # 方案二: Spring Boot 日志正则解析器
├── agent/                                 # 方案一: OTel Java Agent
│   ├── README.md                          # Agent 方案详细文档
│   ├── .gitignore
│   ├── start.sh                           # Linux/macOS 启动脚本
│   └── start.bat                          # Windows 启动脚本
└── src/
    ├── main/
    │   ├── java/com/github/axinger/openobserve/
    │   │   ├── OpenObserveApplication.java
    │   │   └── controller/OpenObserveController.java
    │   └── resources/
    │       ├── application.yml
    │       └── logback-spring.xml
    └── test/java/com/github/axinger/openobserve/
```

---

## 8. 参考

* OpenObserve 文档: https://openobserve.ai/docs/
* OpenTelemetry Java Agent: https://opentelemetry.io/docs/zero-code/java/agent/
* Fluent Bit 文档: https://docs.fluentbit.io/
* Fluent Bit + OpenObserve: https://openobserve.ai/docs/ingestion/fluentbit/
