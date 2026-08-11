# Agent 方案：OpenTelemetry Java Agent + OpenObserve

> 这是**方案一（OTel Java Agent）**。本方案**无需修改任何业务代码**，仅通过挂载 OpenTelemetry Java Agent，自动采集 Traces / Metrics / Logs 三大可观测性信号并导出到 OpenObserve。
>
> 另一种方案是 [`Fluent Bit`（节点级采集）](../README.md#32-方案二功能点-fluent-bit)。

---

## 1. 核心原理

普通 SDK 接入要在代码里手动 `TracerProvider.builder()...`，而 Java Agent 利用 JVM 的 `javaagent` 机制 + 字节码改写（在类加载**之前**对常用框架织入采集代码），做到**零代码侵入**。

```
无 Agent                                    带 Agent
─────────────                              ─────────────────────────
Spring MVC 请求   →  nothing               Spring MVC 请求 → 自动生成 HTTP Server Span
                                                   ↓
数据库 SQL        →  nothing               JDBC 调用     → 自动生成 SQL Client Span
                                                   ↓
 log.info("...") →  nothing               Logback 日志  → OTLP → OpenObserve (带 traceId/spanId)
                                                   ↓
JVM 指标          →  nothing               Micrometer + OTel SDK → 定时上报 queue/线程/GC
```

收集完成后，Agent 把三类信号通过 **OTLP 协议** 发往兼容 OTLP 的后端（这里是 OpenObserve）：

| 信号 | OTLP 路径 | OpenObserve 对应 |
| --- | --- | --- |
| Traces | `{endpoint}/v1/traces` | Traces UI |
| Metrics | `{endpoint}/v1/metrics` | Metrics UI（PromQL） |
| Logs | `{endpoint}/v1/logs` | Logs UI（复用 `springboot-log` stream） |

---

## 2. 与 Fluent Bit 方案对比

| 维度 | Fluent Bit（节点级） | OTel Java Agent |
| --- | --- | --- |
| **代码侵入** | 零代码 | 零代码 |
| **覆盖信号** | 仅 Logs | Logs + Traces + Metrics |
| **Trace ↔ Log 关联** | 无 Trace | 自动注入 `trace_id` / `span_id` 到 Log Record |
| **采集位置** | 节点 / 容器文件 | 应用进程内（字节码改写，100+ 框架） |
| **部署** | `docker compose` 部署 DaemonSet | 启动时加 `-javaagent:...` |
| **性能** | 极低（外部进程） | 字节码改写，约 3-5% 开销（可配采样） |
| **适合场景** | 遗留系统、多语言、容器化环境 | 快速获取完整可观测性、自动关联 Trace ↔ Log |

> 两个方案**不冲突**，可以同时用：Agent 做应用内的 Trace + Metric + 业务 Log；Fluent Bit 采集中间件 / 容器 / 遗留系统日志。最终汇入同一个 OpenObserve。

---

## 3. 快速开始

### 3.1 前提
- OpenObserve 已启动: `docker compose up -d`（默认 http://localhost:5080）
- 已打包应用: `mvn clean package -DskipTests`

### 3.2 启动

**Linux / macOS:**

```bash
cd ax-springboot2-demo/a46-openobserve
./agent/start.sh
```

**Windows (PowerShell):**

```powershell
cd ax-springboot2-demo/a46-openobserve
.\agent\start.bat
```

脚本会：
1. 自动下载 `opentelemetry-javaagent.jar`（首次运行，约 20MB，放到 `agent/` 目录）
2. 自动算出 OpenObserve 的 `Authorization: Basic ...` 头
3. 通过 `java -javaagent:...` 拉起应用

### 3.3 验证

启动后访问演示接口：

```bash
curl http://localhost:8080/openobserve/emit
curl http://localhost:8080/openobserve/ping
```

稍等片刻，打开 OpenObserve UI：
- **Logs** → 选择 `springboot-log` stream → 看到每条日志自动附带 `trace_id` 和 `span_id`
- **Traces** → 看到 `/openobserve/emit` 请求链路（含 Controller → Service → 下游 SQL / HTTP 调用子 Span）
- **Metrics** → 可执行 PromQL 如 `jvm_memory_used_bytes`、`http_server_requests_seconds_count`

---

## 4. 自定义配置

所有配置都可以通过**环境变量**或 **`-D` 系统属性**覆盖：

```bash
# 更换 OpenObserve 地址
export OO_URL=http://oo.example.com:5080
export OO_USERNAME=admin@qq.com
export OO_PASSWORD=Abcd#1234

# 采样策略 (生产建议 parentbased_traceid_ratio + 采样率)
export OTEL_TRACES_SAMPLER=parentbased_traceid_ratio
export OTEL_TRACES_SAMPLER_ARG=0.1       # 10% 采样

# 指标上报间隔
export OTEL_METRIC_EXPORT_INTERVAL=60000  # 60s

# 关闭某种信号
export OTEL_METRICS_EXPORTER=none         # 不发指标

./agent/start.sh
```

常用配置项速查：

| 环境变量 | 默认值 | 说明 |
| --- | --- | --- |
| `OTEL_SERVICE_NAME` | `a46-openobserve-demo` | 服务名（在 Traces/Metrics UI 用来标识） |
| `OTEL_EXPORTER_OTLP_ENDPOINT` | `http://localhost:5080` | OpenObserve 地址 |
| `OTEL_EXPORTER_OTLP_PROTOCOL` | `http/protobuf` | 传输协议（http/protobuf 或 grpc） |
| `OTEL_EXPORTER_OTLP_HEADERS` | 自动生成 | 鉴权头（含 Basic Auth） |
| `OTEL_TRACES_EXPORTER` | `otlp` | Traces 导出器（otlp / none / logging） |
| `OTEL_METRICS_EXPORTER` | `otlp` | Metrics 导出器 |
| `OTEL_LOGS_EXPORTER` | `otlp` | Logs 导出器 |
| `OTEL_TRACES_SAMPLER` | `always_on` | 采样策略 |
| `OTEL_METRIC_EXPORT_INTERVAL` | `30000` | 指标导出间隔（ms） |
| `OTEL_RESOURCE_ATTRIBUTES` | `service.name=...,deployment.environment=dev` | 资源属性（会被当作所有信号的标签） |
| `OTEL_AGENT_VERSION` | `1.30.0` | Java Agent 版本 |
| `OTEL_AGENT_DIR` | `./agent` | Agent jar 存放目录 |

> 完整文档: https://opentelemetry.io/docs/zero-code/java/agent/configuration/

---

## 5. 项目结构

```
a46-openobserve/
├── agent/
│   ├── README.md              # 当前文件
│   ├── start.sh               # Linux/macOS 启动脚本
│   ├── start.bat              # Windows 启动脚本
│   └── opentelemetry-javaagent.jar   # 自动下载（首次启动）
└── ...
```

---

## 6. 常见问题

**Q: 为什么不把 Agent jar 直接放进仓库？**
A: Agent jar 约 20MB，不适合进源码仓库。让它运行时自动下载，并加到 `.gitignore`。

**Q: Agent 和 Fluent Bit 可以同时开吗？**
A: 可以，但日志会**双份**。常见组合是：
   - 只在应用内用 Agent（Trace + Metric + 业务 Log）
   - Fluent Bit 采集中间件/容器/遗留系统日志
   - 两者汇入同一个 OpenObserve，但 stream 分开；或者用其中一种采集业务日志，另一种只采中层

**Q: OpenObserve 的 OTLP 端口不是 5080 吗？**
A: 5080 是 O2 统一的 HTTP 端口（Web UI + REST + OTLP/HTTP）。OTLP gRPC 走 5081，本脚本默认用 `http/protobuf` 走 5080，刚好和 REST 共用端口。

**Q: 生产环境必须全量采样吗？**
A: 绝不建议。生产用 `parentbased_traceid_ratio` + `0.1`（10%）即可，关键链路（如支付）再通过 SDK 手动补 `always_on`。
