# SpringBoot + Prometheus 监控集成

> SpringBoot 应用通过 actuator + micrometer 暴露指标,由 Prometheus 主动 pull 采集。

---

## 一、核心概念

### 1.1 Prometheus 是什么?

**Prometheus** 是时序数据库,专门存数字指标(CPU%、QPS、JVM 堆内存、响应时间...),不是存日志的(日志给 Loki)。

### 1.2 数据模型 Pull vs Push

```
                    Pull 模型 (本题/主流)
                    ─────────────────
Prometheus  ──主动拉取──→  各应用的 /actuator/prometheus 端点
(监控机)        HTTP GET       (每 15 秒一次)
                    │
                    └── 应用不需要知道 Prometheus 在哪
                    └── 应用只需暴露一个 HTTP 端口
                    └── Prometheus 集中管"谁来采集"
```

### 1.3 数据流转全图

```
SpringBoot 应用 (指标生产者)
    │
    ├─ 请求进来 → micrometer 自动记录 (请求数/响应时间/JVM...)
    │
    └─ 暴露 GET /actuator/prometheus  ← Prometheus 会来拉
                    │
                    │ (HTTP GET,每 15s)
                    ▼
            ┌─────────────────┐
            │   Prometheus    │ (拉取 + 存储 + 告警判断)
            │   时序数据库     │
            └────────┬────────┘
                     │
                     │ 查询
                     ▼
            ┌─────────────────┐
            │    Grafana      │ (展示:折线图/仪表盘/曲线)
            └─────────────────┘
```

---

## 二、SpringBoot 集成步骤 (3 步)

### 2.1 加依赖

```xml
<!-- SpringBoot Actuator: 提供监控端点框架 -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>

<!-- Micrometer Prometheus: 把指标转成 Prometheus 能读的格式 -->
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
    <scope>runtime</scope>
</dependency>
```

### 2.2 配 application.yml

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health, info, prometheus   # 暴露 3 个端点,多一个都可能成攻击面
  endpoint:
    health:
      show-details: always
  metrics:
    tags:
      application: ${spring.application.name}  # 自动给所有指标打 app 标签
    distribution:
      percentiles:                             # HTTP 延迟分位线
        http.server.requests: 0.5, 0.9, 0.95, 0.99
```

启动后访问 `http://localhost:12601/actuator/prometheus` 能看到原始指标:

```
# HELP jvm_memory_used_bytes The amount of used memory
# TYPE jvm_memory_used_bytes gauge
jvm_memory_used_bytes{area="nonheap",id="Metaspace",} 8.234567E7
jvm_memory_used_bytes{area="heap",id="G1 Eden Space",} 2.345678E8

# HELP http_server_requests_seconds Duration of HTTP request handling
# TYPE http_server_requests_seconds summary
http_server_requests_seconds_count{method="GET",status="200",uri="/api/orders",} 1234.0
http_server_requests_seconds_sum{method="GET",status="200",uri="/api/orders",} 45.67
```

### 2.3 Prometheus 配 scrape (在 Prometheus 所在机器)

```yaml
scrape_configs:
  - job_name: 'springboot-app'
    metrics_path: '/actuator/prometheus'      # 拉哪个端点
    scrape_interval: 15s                      # 每 15 秒拉一次
    scrape_timeout: 10s                       # 单次拉取超时
    static_configs:
      - targets: ['192.168.1.10:8080']       # SpringBoot 运行在哪个机器:端口
        labels:
          app: 'order-service'                # 额外标签(可选)
          env: 'production'
```

---

## 三、4 大指标类型 (Micrometer)

### 3.1 Counter (计数器)

只能**递增**(重启归零),适合计数类场景。

```java
Counter.builder("order.created.total")
    .description("订单创建总计数器")
    .tag("application", "order-service")     // 打标签,查询时可过滤
    .register(registry);

// 业务代码里调用
counter.increment();                // +1
counter.increment(5.0);             // +5
```

**PromQL**: `rate(order.created_total[5m])` → 每秒订单创建速率

### 3.2 Gauge (仪表盘)

**当前值**,可上可下,适合"快照"(当前内存/在线人数)。

```java
Gauge.builder("order.pending.count", pendingOrdersMap, map -> map.size())
    .description("当前挂起订单数")
    .register(registry);
```

**PromQL**: `order_pending_count` → 就能看到当前排队数

### 3.3 Timer (计时器)

记录**耗时**,自动算 count/sum/percentile。

```java
Timer.builder("api.request.duration")
    .description("API 请求处理耗时")
    .publishPercentiles(0.5, 0.95, 0.99)   // P50/P95/P99
    .register(registry);

// 用法 1: 包装 Runnable/Callable
timer.record(() -> doSomething());

// 用法 2: 手动开始/结束(参照 RequestMetrics.java)
Timer.Sample sample = Timer.start(registry);
// ... 执行业务 ...
sample.stop(timer);
```

**PromQL**:
- `rate(api_request_duration_seconds_count[5m])` → QPS
- `histogram_quantile(0.95, rate(api_request_duration_seconds_bucket[5m]))` → P95 延迟

### 3.4 DistributionSummary (分布摘要)

记录**数值分布**(不一定是耗时,比如订单金额)。

```java
DistributionSummary.builder("order.amount.summary")
    .description("订单金额分布")
    .baseUnit("yuan")
    .publishPercentiles(0.5, 0.95)
    .register(registry);

summary.record(199.0);   // 记录一笔 199 元订单
```

### 4 类对比速查

| 类型 | 走势 | 适合场景 | PromQL 典型用法 |
|------|------|---------|----------------|
| **Counter** | 只能涨 | 请求数/错误数/订单创建 | `rate(x[5m])` |
| **Gauge** | 可升可降 | 内存/在线数/队列长度 | 直接查看 `x` |
| **Timer** | 每次记录时长 | API 耗时/DB 查询耗时 | `rate(x_count[5m])` |
| **Summary** | 每次记录数值 | 订单金额/响应体大小 | `histogram_quantile(0.95, x)` |

---

## 四、SpringBoot 自动采集的指标 (开箱即用)

以上两个依赖加完,不用写任何代码就能拿到:

| 指标前缀 | 内容 |
|---------|------|
| `jvm_*` | 堆内存/非堆/GC 次数/线程数/加载类数 |
| `http_server_requests_*` | 每个 HTTP 接口的 QPS/成功率/延迟分布 |
| `process_*` | 进程 CPU/启动时间/打开文件描述符 |
| `system_*` | 系统 CPU 可用核数/负载 |
| `hikaricp_*` | 数据库连接池(活跃/空闲/等待数) -- spring-boot-starter-jdbc 自动配 |
| `logback_*` | 各级别日志输出频次 |

---

## 五、自定义业务指标示例(本项目)

### OrderMetrics.java - 订单域

```java
// 订单创建计数
orderCreatedCounter.increment();

// 订单金额分布(看 P50/P95 客单价)
orderAmountSummary.record(199.0);

// 订单状态 Gauge:当前各状态有多少单
orderStatusGauge.updateOrderStatusGauge("PENDING");
```

### RequestMetrics.java - 请求域

```java
// API 耗时
Timer.Sample sample = requestMetrics.startApiRequestTimer();
doOrderLogic();
requestMetrics.stopApiRequestTimer(sample, "/api/orders");

// DB 查询耗时
requestMetrics.recordDbQueryTime(() -> userMapper.findById(id));
```

### MeterFilter - 过滤/重命名 (MetricsConfig.java)

```java
// 1. 重命名某个 tag
MeterFilter.renameTag("order.service", "region", "location");

// 2. 禁用不需要的指标(减少存储)
MeterFilter.deny(id -> id.getName().startsWith("jvm.threads"));
```

---

## 六、Grafana 可视化

### 6.1 配 Grafana 数据源指向 Prometheus

Grafana → Connections → Add data source → Prometheus
- URL: `http://prometheus:9090` (同 Docker 网络)或 `http://hadoop102:19090`

之后面板用 **PromQL** 查询:

```promql
# QPS:近 5 分钟每秒请求数
rate(http_server_requests_seconds_count{app="oa26-prometheus"}[5m])

# P95 响应时间:
histogram_quantile(0.95,
  sum(rate(http_server_requests_seconds_bucket{app="oa26-prometheus"}[5m]))
  by (le, uri)
)

# 错误率:4xx+5xx 占总请求的比例
sum(rate(http_server_requests_seconds_count{status=~"4..|5.."}[5m]))
/
sum(rate(http_server_requests_seconds_count[5m]))

# JVM 堆内存使用率
jvm_memory_used_bytes{area="heap"}
/
jvm_memory_max_bytes{area="heap"}

# 自定义业务:订单创建速率
rate(order_created_total[5m])
```

### 6.2 配告警 (Grafana Alerting)

当 PromQL 查询超阈值就触发:

```promql
# 告警条件:HTTP 错误率超过 5%
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
/
sum(rate(http_server_requests_seconds_count[5m])) > 0.05
```

通知渠道:邮件 / 钉钉 / Slack / 企业微信。

---

## 七、生产要点

### 7.1 跨机器采集

| 机器 | 部署 | Prometheus 配 targets |
|------|------|----------------------|
| 应用机 A (:8080) | SpringBoot | `targets: ['A:8080']` |
| 应用机 B (:8080) | SpringBoot | `targets: ['B:8080']` |
| 数据库机 (:3306) | mysqld-exporter :9104 | `targets: ['db:9104']` |
| 任意宿主机 | node-exporter :9100 | `targets: ['any:9100']` |

应用不需要配 Prometheus 地址,只要在防火墙上放 Prometheus 机 IP 进来即可。

### 7.2 高可用与联邦

```
多个 Prometheus 实例 (分片/冗余)
        │
        ▼
   长期存储 (Thanos / Cortex / Mimir)
        │
        ▼
   全局 Grafana
```

### 7.3 安全

```yaml
# 1. 端点鉴权 (Spring Security 保护 actuator)
@Bean
SecurityFilterChain security(HttpSecurity http) {
    http.requestMatchers(EndpointRequest.to("prometheus"))
        .authenticated();   // 需要登录才能看指标
}

# 2. Prometheus → 应用 走 mTLS (双向证书,防伪造)
# 3. 防火墙:只允许 Prometheus 机 IP 访问应用的 actuator 端口
```

### 7.4 性能注意

| 坑 | 解法 |
|----|------|
| 指标太多撑爆 Prometheus | 用 `MeterFilter.deny()` 过滤不需要的 |
| 高基数标签(用户 ID/订单 ID 当 tag) | tag 只放低基数值(status/uri/method) |
| scrape 超时 | 调大 `scrape_timeout` 或减少单次返回量 |

---

## 八、Prometheus vs Loki 分工

| 维度 | Prometheus | Loki |
|------|-----------|------|
| 存什么 | 数字指标 | 文本日志 |
| 查询语言 | PromQL | LogQL |
| 看什么 | "QPS 多少?CPU 高吗?" | "报错了没?堆栈是什么?" |
| 类比 | 汽车仪表盘 | 黑匣子 |

**生产最佳实践 = Prometheus + Loki + Grafana 三件套**,指标/日志/可视化全覆盖。

---

## 九、中文指标快速验证 (核对采集是否正确)

> 为方便识别采集是否正确,本项目提供**全中文指标**,调用接口后可直接在 Grafana 看到中文名称。

### 9.1 中文指标一览

| 指标名 | 类型 | 含义 | 怎么验证 |
|--------|------|------|---------|
| `订单总数` | Counter | 累计下单数 (只增不减) | 每调一次 /order +1 |
| `接口调用总次数` | Counter | HTTP 接口被调总次数 | 调任意接口 +1 |
| `登录总次数` | Counter | 用户登录总次数 | /login +1 |
| `错误总次数` | Counter | 接口报错累计次数 | /error +1 |
| `在线用户数` | Gauge | 当前在线人数 | /login +1, /logout -1 |
| `库存数量` | Gauge | 剩余库存 | /stock?count=10&increase=false -10 |
| `待处理订单数` | Gauge | 当前排队订单数 | 可手动调整 |
| `接口响应耗时` | Timer | 接口耗时 P50/P95/P99 | 自动记录 |
| `数据库查询耗时` | Timer | DB 查询耗时 | /db 触发 |
| `订单金额分布` | Summary | 每笔订单金额分布 | /order?amount=199 |
| `响应体大小分布` | Summary | HTTP 响应体大小 | 自动记录 |

### 9.2 验证步骤 (从 Windows 端到 Grafana 全流程)

```bash
# ============ Step 1: 调接口产生指标 (Windows cmd) ============

# 1.1 产生 5 笔订单
curl -X GET "http://localhost:12601/metrics-chinese/order"
curl -X GET "http://localhost:12601/metrics-chinese/order?amount=299"
curl -X GET "http://localhost:12601/metrics-chinese/order?amount=1580"

# 1.2 用户登录 / 登出
curl -X GET "http://localhost:12601/metrics-chinese/login"
curl -X GET "http://localhost:12601/metrics-chinese/login"
curl -X GET "http://localhost:12601/metrics-chinese/logout"

# 1.3 模拟报错
curl -X GET "http://localhost:12601/metrics-chinese/error"

# 1.4 库存变动
curl -X GET "http://localhost:12601/metrics-chinese/stock?count=50&increase=false"
curl -X GET "http://localhost:12601/metrics-chinese/stock?count=200&increase=true"

# 1.5 DB 查询耗时
curl -X GET "http://localhost:12601/metrics-chinese/db"

# 1.6 一键批量演示 (订单+5, 登录+2, 报错+1, 库存-3, 接口调用+8)
curl -X GET "http://localhost:12601/metrics-chinese/all"
```

```bash
# ============ Step 2: Windows 本地核对 Prometheus 格式 ============
# 浏览器打开能看到原始 Prometheus 文本指标:
http://localhost:12601/actuator/prometheus

# 页面内搜索 "订单总数",应看到:
# 订单总数{类型="业务指标",单位="笔",} 8.0
```

```bash
# ============ Step 3: 在 Prometheus Web UI 核对 ============
# 浏览器打开 (hadoop102 的 Prometheus 端口):
http://hadoop102:19090

# 3.1 搜索框输入中文指标名: 订单总数
# 3.2 应看到: 订单总数{app="oa26-prometheus", env="dev", instance="192.168.10.1:12601", job="springboot-a26"}
# 3.3 点 Execute → Graph 看折线图
```

```bash
# ============ Step 4: 在 Grafana 画中文指标 (最终展示) ============
# 浏览器打开:
http://hadoop102:13000

# 新建 Dashboard → Add Panel → 选择 Prometheus 数据源:
```

```promql
# 订单总数 (Counter → 用 rate 看每秒速率)
rate(订单总数{instance="192.168.10.1:12601"}[5m])

# 在线用户数 (Gauge → 直接看)
在线用户数{instance="192.168.10.1:12601"}

# 库存数量 (Gauge)
库存数量{instance="192.168.10.1:12601"}

# 接口调用总次数 (Counter)
接口调用总次数{instance="192.168.10.1:12601"}

# 接口响应耗时 P95
histogram_quantile(0.95, rate(接口响应耗时_seconds_bucket{instance="192.168.10.1:12601"}[5m]))

# 错误率
rate(错误总次数{instance="192.168.10.1:12601"}[5m])
/
rate(接口调用总次数{instance="192.168.10.1:12601"}[5m])
```

### 9.3 核对 checklist (确认采集正确)

| 验证项 | 预期结果 | 实际 | ✓ |
|--------|---------|------|---|
| 调 `/order` 3 次 | 订单总数=3 | | ☐ |
| 调 `/login` 2 次 + `/logout` 1 次 | 在线用户数=1 | | ☐ |
| 调 `/error` 1 次 | 错误总次数=1 | | ☐ |
| 调 `/stock?count=50&increase=false` | 库存数量=-50 | | ☐ |
| `/all` 批量后 | 订单总数 +5,登录 +2,库存 -3 | | ☐ |
| Prometheus targets 显示 springboot-a26 | Health: **up** | | ☐ |
| Grafana PromQL 能查到中文指标名 | 有折线/数值显示 | | ☐ |

### 9.4 Grafana 中文面板 Title 建议

新建 Panel 时 Title 写中文, Dashboard 立刻可读:

```
Panel 标题                   PromQL
─────────────────────────────────────────────────────────
订单创建速率 /秒        → rate(订单总数[5m])
当前在线用户数          → 在线用户数
库存剩余数量            → 库存数量
接口 QPS               → rate(接口调用总次数[5m])
接口 P95 响应耗时 (ms)  → histogram_quantile(0.95, rate(接口响应耗时_seconds_bucket[5m])) * 1000
接口错误率 (%)          → rate(错误总次数[5m]) / rate(接口调用总次数[5m]) * 100
```

---

## 十、业务采集场景与数据格式 (指标设计的思考过程)

> 本章不写代码, 只讨论**业务场景 → 指标结构**的映射。
> 代码本身很简单(几行 `Counter.builder`), 难的是决定: 哪些字段做标签、哪些拆指标名、哪些不采。

### 10.1 从一段真实指标文本反推业务

先看 4 行指标数据:

```
purchase_total{store_id="STORE_001",type=amount,status="completed"} 15000.0
purchase_total{store_id="STORE_001",type=count} 1
purchase_total{store_id="STORE_001",type=xx} 100
purchase_total{store_id="STORE_001",type=yy} 300
```

**读懂它, 就读懂了 Prometheus 的数据模型:**

```
指标名                          标签(维度)                                      值
purchase_total   +   {store_id, type, status}   →   15000.0   ← 一条时间序列
```

一条时间序列 = **1 个指标名 + 1 组唯一标签 = 只能存 1 个数值**。

所以上面 4 行其实是 **4 条完全独立的时间序列**, 只是共用了一个指标名 `purchase_total`。
它们的值互不相干, 不会相加、不会覆盖。

### 10.2 这 4 行分别代表什么业务场景

| 行 | 标签组合 | 业务含义 | 值 |
|----|---------|---------|-----|
| 1 | `type=amount, status=completed` | 已完成采购的**金额**累计 | 15000 元 |
| 2 | `type=count` | 采购**笔数**累计 | 1 笔 |
| 3 | `type=xx` | 某个业务维度 xx 的累计 | 100 |
| 4 | `type=yy` | 某个业务维度 yy 的累计 | 300 |

**关键观察: 第 1 行的 `status=completed` 只出现在金额上, `type=count` 那行没有 status。**

这是设计上的一个**必须做决策**的点, 见 10.5。

### 10.3 用标签表达维度, 而不是新建指标名

上面 4 行的写法是**对的**, 因为它把"门店""类型""状态"都放进了标签:

```
✅ 用标签 (推荐)
purchase_total{store_id="STORE_001", type="amount"}
purchase_total{store_id="STORE_002", type="amount"}

❌ 用指标名 (反模式)
store_001_purchase_amount
store_002_purchase_amount
```

为什么必须用标签? 因为 PromQL 的聚合能力全靠标签:

```promql
sum by (store_id) (purchase_total{type="amount"})   # 各门店金额对比 —— 一次查出
```

如果门店写在指标名里, 这个查询**根本写不出来**, 只能手写 N 条查询再拼。

### 10.4 单位不同 → 必须拆指标名的边界在哪

你的例子里 `type=amount` 和 `type=count` 共用了 `purchase_total` 一个指标名。

这里要**分清楚两种设计, 适用场景不同**:

| 设计 | 写法 | 什么时候可以用 |
|------|------|--------------|
| A. 单指标名 + `type` 标签 | `purchase_total{type="amount"\|"count"}` | 场景简单、查询时**总会带 type 过滤** |
| B. 拆成两个指标名 | `purchase_amount_total` / `purchase_count_total` | 报表/告警**频繁单独用**其中一个 |

**A 的隐患**(接手你代码的人很容易踩):

```promql
sum(purchase_total)                    # ❌ 把"元"和"笔"相加, 得 15101, 毫无意义
rate(purchase_total[5m])               # ❌ "每秒 N 元又 N 笔", 单位混乱
sum(purchase_total{type="amount"})     # ✅ 这才是正确用法
```

Grafana 上还要注意: 一个 Panel 只能设一个单位。`type=amount` 是「元」, `type=count` 是「次」,
两者画在同一张图上, 纵坐标必然有一个是错的。

**判断标准: 这两类值将来会不会被放在一起看?**
- 会(如"金额"和"笔数"做双轴图) → 拆成 B, 单位各自独立
- 不会、且查询总会带过滤 → A 也够用

> 注意 `type` 这个标签名太通用, 业务一多样容易和别的语义撞车。
> 建议改成更明确的 `metric_kind` / `biz_type`, 或按 10.6 拆开。

### 10.5 标签的"对齐"原则: status 该不该加到 count 上

回看第 1 行有 `status="completed"`, 第 2 行没有。这引出标签设计的一条硬规则:

> **同一个指标名下, 所有序列的标签集应该尽量一致(对齐)。**

不对齐会导致 PromQL 运算报错或静默丢数据:

```promql
# 假设 count 也带上 status, 两边就能直接相除算"客单价"
purchase_total{type="amount", status="completed"}
/
purchase_total{type="count",  status="completed"}    # ✅ 标签对齐, 算得出客单价

# 但你的例子里 count 没有 status, 上面这个查询会返回空
# 只能显式忽略不一致的标签:
purchase_total{type="amount", status="completed"}
/ ignoring(status) purchase_total{type="count"}      # ⚠️ 能跑, 但语义变糊
```

**推荐做法: 该有的标签, 每个序列都带上。** 即使某些组合当前没数据,
Prometheus 也只是少一条序列, 不会报错; 而标签不对齐, 运算时才暴露问题。

具体到你的场景, 建议:

```
purchase_total{store_id="STORE_001", type="amount", status="completed"} 15000.0
purchase_total{store_id="STORE_001", type="count",  status="completed"} 1
```

要么两边都加 `status`, 要么两边都别加 —— 别只加一边。

### 10.6 完整场景举例: 门店采购/销售

把上面的原则套用到「不同门店、月度、采购次数/金额、销售次数/金额」这个需求。

**方案一: 全部用标签 (指标名最少)**

```
purchase_total{store_id="STORE_001", type="count",  month="2026-09"} 12
purchase_total{store_id="STORE_001", type="amount", month="2026-09"} 36000.0
sales_total{store_id="STORE_001",    type="count",  month="2026-09"} 30
sales_total{store_id="STORE_001",    type="amount", month="2026-09"} 15200.0
```

2 个指标名 × (门店 × 2 type × 月份) 条序列。

查询:

```promql
# 各门店本月采购金额
sum by (store_id) (purchase_total{type="amount", month="2026-09"})

# 各门店本月毛利 (销售 - 采购)
sum by (store_id) (sales_total{type="amount",   month="2026-09"})
-
sum by (store_id) (purchase_total{type="amount", month="2026-09"})
```

**方案二: 次数/金额拆开 (指标名多, 但单位清晰)**

```
purchase_count_total{store_id="STORE_001", month="2026-09"} 12
purchase_amount_yuan_total{store_id="STORE_001", month="2026-09"} 36000.0
sales_count_total{store_id="STORE_001", month="2026-09"} 30
sales_amount_yuan_total{store_id="STORE_001", month="2026-09"} 15200.0
```

**两方案对比:**

| | 方案一 (type 标签) | 方案二 (拆指标名) |
|---|---|---|
| 指标名数量 | 2 | 4 |
| 查询 | 必须带 `{type="..."}` | 直接抄指标名 |
| 漏写过滤 | 金额和笔数被相加, 数字错但不报错 | 不会发生 |
| Grafana 单位 | 一个 Panel 只能一个单位, 双轴麻烦 | 各自独立, 清爽 |
| 加新类型(退货/调拨) | 加个标签值即可 | 加个新指标名 |
| 采购销售对比 | `sum by(type)` 一次出 | 两条查询拼 |

> 报表场景里"金额"和"笔数"几乎总是分开看的, 所以更推荐方案二。
> 如果你们系统更看重"加一个新业务类型不用改代码", 方案一更灵活。

### 10.7 月度: 日期类标签的基数警示

`month` 做标签在门店量级下是安全的, 但换成**天**就会出事:

| 时间标签 | 取值/年 | 序列数 (500 店 × 4 指标) |
|---------|--------|------------------------|
| `month="2026-09"` | 12 | 24,000 ✅ |
| `date="2026-09-19"` | **365** | **730,000** ❌ |

**月度标签可用, 日期标签慎用。** 需要日粒度时, 让**采集时刻**表达日期
(定时任务每天写当天的值), 时间轴自动保留历史, 不必把日期写进标签。

另外 PromQL 的 range selector **没有 `[1M]` 单位**(只有 `s/m/h/d/w/y`),
所以"自然月"要么靠 `month` 标签, 要么靠 Grafana 时间范围, 二者选一:

```promql
# 靠 month 标签 —— 口径精确
sum by (store_id) (purchase_total{type="amount", month="2026-09"})

# 靠 Grafana 时间范围 (面板时间设为"本月1号→现在")
sum by (store_id) (increase(purchase_total{type="amount"}[$__range]))
```

### 10.8 哪些字段不该采集: 派生值

如果业务表里有这样一行:

| 日期 | 门店 | 标准 | 排除 | 应该 | 实际 | 差异 |
|------|------|------|------|------|------|------|
| 2026-09-19 | STORE_001 | 100 | 10 | 90 | 80 | 10 |

只有 **标准 / 排除 / 实际** 该采, `应该` 和 `差异` 都是算出来的:

```
应该 = 标准 - 排除
差异 = 应该 - 实际 = 标准 - 排除 - 实际
```

**为什么派生值不该采?** 采集时算出 `100-10-80=10` 写进去; 下午源表重算成 `105-10-80`,
那个已存的 `10` 就**永久错了**, 且没有任何机制能修正它。查询时现算则永远和数据源一致:

```promql
# 现算差异 —— 推荐
store_daily_standard{store_id="STORE_001"}
- store_daily_excluded{store_id="STORE_001"}
- store_daily_actual{store_id="STORE_001"}
```

例外: 如果派生值计算复杂、查询频繁、且能接受"采集时刻的口径",
可以采下来作为**性能优化**, 但要清楚它是快照不是真值。

### 10.9 指标类型怎么选 (速查)

| 业务语义 | 类型 | 例子 |
|---------|------|------|
| 事件流, 发生一笔加一笔 | **Counter** | 采购次数、销售金额累计 |
| 每天/每月被**覆盖**的报表值 | **Gauge** | 库存、对账标准值、在线人数 |
| 每次都记一个耗时 | **Timer** | 接口响应、SQL 查询 |
| 需要看单笔数值的分布(P50/P95) | **Summary** | 单笔订单金额分布 |

⚠️ **最容易踩的坑**: 「本月采购总金额」是**累计求和** → Counter;
「单笔采购金额的 P95」是**分布** → Summary。
两者很像但不是一回事, 用 Summary 算不出总金额。

### 10.10 标签设计 checklist

新增一个业务指标前, 对照过一遍:

- [ ] **指标名只用 ASCII** —— 中文会被 Micrometer 归一化成 `m______`, 多个中文名冲突报错。中文放 `description` 和标签里
- [ ] **指标名带单位后缀** —— `_yuan_total` / `_seconds` / `_bytes`, 避免单位混乱
- [ ] **值用标签, 不用指标名** —— 门店、状态、类型都做标签, 否则无法 `sum by`
- [ ] **同指标名的序列单位必须一致** —— 单位不同就拆指标名
- [ ] **标签在序列间对齐** —— 要么都带 `status`, 要么都不带
- [ ] **标签基数可控** —— 时间粒度选月不选天; 城市级(几十)可以, 门店级要评估, `order_id`/`user_id` 绝对不行
- [ ] **派生值不采** —— 差异、比率、同比查询时现算
- [ ] **标签名别太通用** —— 避免 `type` / `name` / `value`, 用 `biz_type` / `store_id`
- [ ] **Counter 名以 `_total` 结尾** —— Prometheus 约定, 便于识别该用 `rate()`/`increase()`

---

## 十一、常见问题

| 问题 | 原因 | 解法 |
|------|------|------|
| Grafana 查不到中文指标 | Prometheus 名是 UTF-8,Grafana 搜索框也要用中文搜 | 搜 "订单" 而非 "order" |
| 中文指标名显示乱码 | 系统/浏览器字体不支持中文 | 装中文字体,Grafana 设置 UTF-8 |
| `rate(订单总数[5m])` 没数据 | Counter 至少需要 2 个采集点才能算速率 | 等 30s(2个采集周期) 后就有数 |
| Prometheus target 显示 down | 网络不通 / 防火墙 | 从 VM 测 `curl http://192.168.10.1:12601/actuator/prometheus` |
