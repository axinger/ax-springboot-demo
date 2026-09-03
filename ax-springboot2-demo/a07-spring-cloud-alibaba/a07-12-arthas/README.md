# a07-12-arthas — Arthas Spring Boot 诊断演示

## 模块介绍

本模块演示如何在 **Spring Boot 2.7.x** 中集成 [Arthas](https://arthas.aliyun.com/)（阿里开源的 Java 诊断工具），通过 `arthas-spring-boot-starter` 实现零配置接入，并提供一系列诊断端点，方便在线排查以下问题：

| 排查场景 | Arthas 命令 | 对应端点 |
|---------|------------|---------|
| 观察方法返回值 | `watch` | `/arthas/watchReturn` |
| 观察方法入参 | `watch` | `/arthas/watchParams` |
| 追踪调用链路与耗时 | `trace` | `/arthas/traceCall` |
| 定位慢调用 | `trace` | `/arthas/slowQuery` |
| 观察异常抛出 | `watch` / `stack` | `/arthas/exceptionDemo` |
| 分析线程阻塞 | `thread` | `/arthas/threadBlocking` |
| CPU 性能分析 / 火焰图 | `profiler` | `/arthas/cpuDemo` |
| 内存泄漏分析 | `heapdump` / `memory` | `/arthas/memoryLeak` |
| 时光隧道录制回放 | `tt` | `/arthas/ttDemo` |
| 类加载器分析 | `classloader` / `sc` / `jad` | `/arthas/classloaderDemo` |
| Spring 上下文探索 | `ognl` | `/arthas/ognlDemo` |
| **动态修改代码（热更新）** | `jad` / `mc` / `redefine` / `retransform` | `/dynamic/*` |

## 技术栈

- Spring Boot 2.7.18
- Java 17
- arthas-spring-boot-starter 4.3.4

## 快速开始

### 1. 启动应用

```bash
cd ax-springboot2-demo/a07-spring-cloud-alibaba/a07-12-arthas
mvn spring-boot:run
```

启动成功后，控制台会输出 Arthas 连接信息：

```
Arthas server already bind port 3658
Arthas Web Console: http://127.0.0.1:8563/
```

### 2. 连接 Arthas

**方式一：Telnet 连接**

```bash
# 本地连接
telnet 127.0.0.1 3658

# 或使用 arthas-cli（推荐）
curl -O https://arthas.aliyun.com/arthas-boot.jar
java -jar arthas-boot.jar
```

**方式二：Web Console**

浏览器访问 <http://127.0.0.1:8563/>，直接在 Web 终端输入 Arthas 命令。

### 3. 调用诊断端点

```bash
# 基础返回值观察
curl http://localhost:8080/arthas/watchReturn

# 参数观察
curl "http://localhost:8080/arthas/watchParams?name=Alice&age=25"

# 调用链追踪
curl "http://localhost:8080/arthas/traceCall?userId=1&product=iPhone&quantity=2&price=9999"

# 慢查询
curl http://localhost:8080/arthas/slowQuery

# 异常演示
curl http://localhost:8080/arthas/exceptionDemo

# CPU 密集计算
curl "http://localhost:8080/arthas/cpuDemo?iterations=1000000"

# 内存泄漏
curl "http://localhost:8080/arthas/memoryLeak?sizeMB=10"

# 时光隧道
curl "http://localhost:8080/arthas/ttDemo?value=hello"

# 线程阻塞
curl http://localhost:8080/arthas/threadBlocking

# 类加载器
curl http://localhost:8080/arthas/classloaderDemo

# 健康检查
curl http://localhost:8080/arthas/health
```

## 动态代码修改（热更新）

Arthas 最强大的功能 —— **无需重启 JVM 即可修改运行中的代码**。核心工作流：`jad`（反编译）→ 修改源码 → `mc`（内存编译）→ `redefine`/`retransform`（加载新字节码）。

### 演示端点

所有动态修改演示位于 `/dynamic/*`，调用这些端点可观察方法在热更新前后的行为变化：

```bash
# 综合对比（推荐先调用一次，记录原始行为）
curl http://localhost:8080/dynamic/all

# Demo 1: greet 方法 - 添加时间戳和日志
curl "http://localhost:8080/dynamic/greet?name=Arthas"
# 原始输出: "Hello, Arthas!"
# 热更新后: "Hello, Arthas! 当前时间: 2026-09-04 10:30:00"

# Demo 2: calculate 方法 - 修复 Bug（加法 → 乘法）
curl "http://localhost:8080/dynamic/calculate?a=6&b=7"
# 原始输出: 13 (6+7)
# 热更新后: 42 (6*7)

# Demo 3: processOrder 方法 - 添加日志
curl "http://localhost:8080/dynamic/processOrder?orderId=ORD-001&amount=199.99"
# 热更新后控制台可见新增日志输出

# Demo 4: calculateDiscount 方法 - 添加折扣逻辑
curl "http://localhost:8080/dynamic/discount?price=100"
# 原始输出: 100.0 (无折扣)
# 热更新后: 80.0 (8折)

# Demo 5: transform 方法 - 修复空指针
curl "http://localhost:8080/dynamic/transform"
# 原始行为: 抛出 NullPointerException
# 热更新后: 返回 "DEFAULT_0"
```

### 三种修改方式

#### 方式一：手动编辑（vim）

修改内容较多、逻辑较复杂时使用：

```bash
# 1. 反编译获取源码
jad --source-only com.github.axinger.service.DynamicCodeService > /tmp/DynamicCodeService.java

# 2. 手动编辑（以 calculate 加法→乘法 为例）
vim /tmp/DynamicCodeService.java
# 将: return a + b;
# 改为: return a * b;

# 3. 编译
mc -d /tmp /tmp/DynamicCodeService.java

# 4. 加载
redefine /tmp/com/github/axinger/service/DynamicCodeService.class

# 5. 验证
curl "http://localhost:8080/dynamic/calculate?a=6&b=7"
```

#### 方式二：sed 自动替换（无需打开编辑器）

简单修改时使用，一条命令完成替换：

```bash
# 1. 反编译
jad --source-only com.github.axinger.service.DynamicCodeService > /tmp/DynamicCodeService.java

# 2. sed 替换（以 calculate 加法→乘法 为例）
sed -i 's/return a + b;/return a * b;/' /tmp/DynamicCodeService.java

# 3. 编译
mc -d /tmp /tmp/DynamicCodeService.java

# 4. 加载
redefine /tmp/com/github/axinger/service/DynamicCodeService.class

# 5. 验证
curl "http://localhost:8080/dynamic/calculate?a=6&b=7"
```

**常用 sed 用法速查：**

```bash
# 单行替换
sed -i 's/return a + b;/return a * b;/' /tmp/DynamicCodeService.java

# 在匹配行后插入（如在方法入口插入日志）
sed -i '/public Map.*processOrder/a\        log.info("开始处理订单");' /tmp/DynamicCodeService.java

# 在匹配行前插入（如在 return 前插入）
sed -i '/return result;/i\        log.info("处理完成");' /tmp/DynamicCodeService.java

# 替换整个方法块
sed -i '/public double calculateDiscount/,/^    }/c\
    public double calculateDiscount(double price) {\
        return price * 0.8;\
    }' /tmp/DynamicCodeService.java
```

#### 方式三：使用预置补丁（最方便）

跳过反编译和修改步骤，直接使用 `patches/` 目录中写好的文件：

```bash
# 编译预置补丁
mc -d /tmp /tmp/CalculatePatch.java

# 加载
redefine /tmp/com/github/axinger/service/DynamicCodeService.class

# 验证
curl "http://localhost:8080/dynamic/calculate?a=6&b=7"
```

### redefine vs retransform 对比

`redefine` 和 `retransform` 是加载新字节码的两种方式：

| 特性 | `redefine` | `retransform` |
|-----|-----------|--------------|
| 原理 | 直接替换类定义 | 通过 Java Instrumentation |
| 可恢复性 | 不可自动恢复（需重新 redefine 原始类） | 可删除记录恢复原始类 |
| 叠加修改 | 不支持（再次 redefine 会覆盖） | 支持多次叠加 |
| 限制 | 不能改类名、增减方法/字段 | 不能改类名、增减方法/字段 |
| 适用场景 | 一次性修复 | 临时调试、需要回滚 |

**retransform 完整用法（可恢复）：**

```bash
# 1. 编译补丁
mc -d /tmp /tmp/GreetPatch.java

# 2. 查看目标类的 classloader hash
sc -d com.github.axinger.service.DynamicCodeService

# 3. 使用 retransform 加载（-c 指定 classloader hash）
retransform -c 3d4e5f6d /tmp/com/github/axinger/service/DynamicCodeService.class

# 4. 查看 retransform 记录
retransform -l

# 5. 恢复原始类
retransform --delete <retransform-key>    # 恢复指定记录
retransform --reset                       # 恢复所有 retransform 修改
```

> **注意**：两种方式都只能修改方法体内部逻辑，不能改变类的结构（增删方法/字段）。

### 各方法热更新示例一览

| 方法 | vim 修改 | sed 替换 | 预置补丁 |
|-----|---------|---------|---------|
| `greet` | 添加时间戳+日志 | `sed` 替换方法体 | - |
| `calculate` | 加法→乘法 | `s/return a + b;/return a * b;/` | `CalculatePatch.java` |
| `processOrder` | 添加日志 | `sed` 插入日志行 | `AllInOnePatch.java` |
| `calculateDiscount` | 添加折扣 | `sed` 替换方法体 | `DiscountPatch.java` |
| `transform` | 空值检查 | `sed` 插入空值检查 | `TransformPatch.java` |

### 补丁文件说明

`patches/` 目录提供了 5 个预置补丁，每个都是完整的类定义：

| 补丁 | 修改内容 |
|-----|---------|
| `GreetPatch.java` | greet 添加时间戳和日志 |
| `CalculatePatch.java` | calculate 修复 Bug（加法→乘法） |
| `DiscountPatch.java` | calculateDiscount 添加 8 折 |
| `TransformPatch.java` | transform 添加空值检查 |
| `AllInOnePatch.java` | 一次性修改所有方法 |

详细使用说明见 [`patches/README.md`](patches/README.md)。

## 核心 Arthas 命令速查

### watch — 观察方法数据

```bash
# 观察返回值
watch com.github.axinger.controller.ArthasDemoController watchReturn '{params, returnObj, throwExp}' -x 2

# 观察入参和返回值
watch com.github.axinger.controller.ArthasDemoController watchParams '{params, returnObj}' -x 2

# 观察异常（-e 表示抛出异常时触发）
watch com.github.axinger.controller.ArthasDemoController exceptionDemo '{params, throwExp}' -x 2 -e

# 按条件过滤（耗时超过 100ms）
watch com.github.axinger.service.OrderService createOrder '{params, returnObj}' '#cost > 100000000'
```

### trace — 追踪调用链路

```bash
# 追踪完整调用链
trace com.github.axinger.controller.ArthasDemoController traceCall

# 追踪服务层
trace com.github.axinger.service.OrderService createOrder

# 按耗时过滤
trace com.github.axinger.service.OrderService slowQuery '#cost > 100'
```

### thread — 线程分析

```bash
# 查看所有线程
thread

# 查看最忙的前 3 个线程
thread -n 3

# 查看指定线程栈
thread 1

# 查看死锁 / 阻塞
thread -b
```

### tt — 时光隧道

```bash
# 开始录制
tt -t com.github.axinger.controller.ArthasDemoController ttDemo

# 查看录制列表
tt -l

# 查看录制详情
tt -i 1000

# 回放
tt -i 1000 -p
```

### profiler — CPU 性能分析

```bash
# 开始采样（默认采集 CPU）
profiler start

# 停止并生成 HTML 火焰图
profiler stop --format html

# 查看状态
profiler status
```

### memory / heapdump — 内存分析

```bash
# 查看 JVM 内存概览
memory

# 导出 heap dump
heapdump /tmp/heap.hprof
```

### sc / jad / classloader — 类信息

```bash
# 搜索类
sc *ArthasDemo*

# 查看类详情
sc -d com.github.axinger.controller.ArthasDemoController

# 反编译
jad com.github.axinger.controller.ArthasDemoController

# 查看类加载器
classloader -t
classloader -a
```

### ognl — 执行表达式

```bash
# 获取静态属性
ognl '@java.lang.System@getProperty("java.version")'

# 调用 Spring Bean
ognl '#bean=@com.github.axinger.A0712ArthasApplication@context, #bean'
```

### dashboard — 实时监控

```bash
# 实时查看线程、内存、GC、运行时信息
dashboard
```

## 项目结构

```
a07-12-arthas/
├── pom.xml
├── README.md
├── patches/                                # 热更新补丁源文件
│   ├── README.md                           # 补丁使用说明
│   ├── GreetPatch.java                     # greet 方法补丁（添加时间戳）
│   ├── CalculatePatch.java                 # calculate 方法补丁（修复 Bug）
│   ├── DiscountPatch.java                  # discount 方法补丁（添加折扣）
│   ├── TransformPatch.java                 # transform 方法补丁（空值检查）
│   └── AllInOnePatch.java                  # 全量补丁（修改所有方法）
└── src/main/
    ├── java/com/github/axinger/
    │   ├── A0712ArthasApplication.java    # 启动类
    │   ├── controller/
    │   │   ├── ArthasDemoController.java   # 诊断演示端点（watch/trace/thread 等）
    │   │   └── DynamicCodeDemoController.java  # 动态代码修改演示端点
    │   └── service/
    │       ├── OrderService.java           # 订单服务（调用链演示）
    │       ├── UserService.java            # 用户服务
    │       └── DynamicCodeService.java     # 动态代码修改目标服务
    └── resources/
        └── application.yml                 # 应用 + Arthas 配置
```

## 配置说明

`application.yml` 中的 Arthas 配置项：

| 属性 | 默认值 | 说明 |
|-----|-------|------|
| `arthas.enabled` | `true` | 是否启用 Arthas |
| `arthas.ip` | `127.0.0.1` | 监听 IP，`0.0.0.0` 允许远程连接 |
| `arthas.telnet-port` | `3658` | Telnet 端口 |
| `arthas.http-port` | `8563` | HTTP 端口（Web Console） |
| `arthas.session-timeout` | `1800` | 会话超时（秒） |

> **生产环境建议**：将 `arthas.ip` 设为 `127.0.0.1` 限制本地访问，并通过 `arthas.disabled-commands` 禁用 `stop` 等危险命令。

## 依赖

```xml
<dependency>
    <groupId>com.taobao.arthas</groupId>
    <artifactId>arthas-spring-boot-starter</artifactId>
    <version>4.3.4</version>
</dependency>
```

## 参考资料

- [Arthas 官方文档](https://arthas.aliyun.com/doc/)
- [Arthas Spring Boot Starter](https://arthas.aliyun.com/doc/spring-boot-starter.html)
- [Arthas 命令列表](https://arthas.aliyun.com/doc/commands.html)
- [Arthas GitHub](https://github.com/alibaba/arthas)
