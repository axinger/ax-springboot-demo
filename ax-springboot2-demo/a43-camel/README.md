# a43-camel — Apache Camel 集成示例

基于 Spring Boot 2.7 + Apache Camel 3.22 的企业集成模式演示项目，涵盖文件传输、REST API、Bean 调用、MQTT 消息等常见集成场景。

## 技术栈

- Spring Boot 2.7.18
- Apache Camel 3.22.4
  - `camel-file` / `camel-file-watch` — 文件传输与监控
  - `camel-servlet` — REST HTTP 消费
  - `camel-jackson` — JSON 序列化
  - `camel-paho-mqtt5` — MQTT 5.0 消息
- Java 21
- Maven

## 快速开始

```bash
# 编译运行
cd a43-camel
mvn spring-boot:run
```

应用启动后监听端口 `10430`。

## 路由说明

### 1. FileRoute — 文件传输

| 项目 | 说明 |
|------|------|
| 输入 | `file:input?noop=true`（监控 `./input` 目录，保留原文件） |
| 输出 | `file:output1` |
| 功能 | 读取 input 目录文件，打印日志后写入 output1 |

**测试**：放入任意文件到 `./input` 目录，观察 `./output1` 目录。

### 2. FileChangeRoute — 文件变更监控

| 项目 | 说明 |
|------|------|
| 输入 | `file-watch:input?events=CREATE,MODIFY,DELETE` |
| 输出 | `file:output2` |
| 功能 | 监控目录文件变更事件，过滤临时文件（`~` 结尾），幂等去重后写入 output2 |

**特点**：使用 `idempotentConsumer` 避免 MODIFY 事件重复处理。

### 3. BeanRoute — Bean 调用

| 项目 | 说明 |
|------|------|
| 输入 | `direct:processData` |
| 处理 | 调用 `DataProcessor.process()` 转大写 |
| 输出 | `log:processedData` |

### 4. RestRoute — REST API

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/hello` | 返回 `"Hello from Camel!"` |

**测试**：`curl http://localhost:10430/api/hello`

### 5. Mqtt5Route — MQTT 订阅

| 项目 | 说明 |
|------|------|
| 主题 | `testTopic2`（QoS 1） |
| 功能 | 订阅 MQTT 消息并打印日志 |
| 异常处理 | `onException(Exception.class).handled(true)` 兜底 |

### 6. HTTP → Camel 桥接

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/test` | 通过 `ProducerTemplate` 向 `direct:processData` 发消息，返回处理结果 |
| GET | `/send-mqtt?message=xxx` | 向 `testTopic2` 发布 MQTT 消息 |

**测试**：
```bash
curl http://localhost:10430/test
curl "http://localhost:10430/send-mqtt?message=hello"
```

## 配置说明

关键配置位于 `src/main/resources/application.properties`：

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `server.port` | `10430` | 应用端口 |
| `camel.component.paho-mqtt5.broker-url` | `tcp://192.168.101.130:1883` | MQTT Broker 地址 |
| `camel.component.paho-mqtt5.username` | `admin` | MQTT 用户名 |
| `camel.component.paho-mqtt5.password` | `public` | MQTT 密码 |
| `camel.component.file.auto-create` | `true` | 自动创建文件目录 |

> Kafka、ActiveMQ 配置已注释备用，取消注释即可启用。

## 项目结构

```
src/main/java/com/github/axinger/
├── A43CamelApplication.java     # Spring Boot 启动类
├── FileRoute.java               # 文件传输路由
├── FileChangeRoute.java         # 文件变更监控路由
├── BeanRoute.java               # Bean 调用路由
├── RestRoute.java               # REST API 路由
├── DataProcessor.java           # 数据处理 Bean
├── TestController.java          # HTTP → Camel 桥接（direct）
└── mqtt/
    ├── Mqtt5Route.java          # MQTT 订阅路由
    └── MqttTestController.java  # MQTT 发布测试接口
```

## 注意事项

- **文件路由**使用相对路径（`./input`、`./output1`），基于应用启动目录
- **MQTT** 需外部 Broker 运行（默认 `192.168.101.130:1883`），请按实际环境修改
- **幂等去重**：`FileChangeRoute` 使用内存级 `MemoryIdempotentRepository`（容量 200），重启后清空；生产环境建议替换为 Redis/数据库实现
