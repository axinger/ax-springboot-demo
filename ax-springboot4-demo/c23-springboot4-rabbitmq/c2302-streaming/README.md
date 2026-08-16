# c2302-streaming — RabbitMQ Stream (流式消息)

> RabbitMQ Stream 是 RabbitMQ 3.9+ 引入的**只追加日志**消息模型，
> 适用于大数据日志、高吞吐流处理、事件溯源等场景，**Kafka 的替代方案**。

---

## 一、Stream vs 传统队列

| 维度 | 传统队列 (AMQP) | Stream (流) |
|------|----------------|-------------|
| **模型** | 消费即删除 | 只追加，不删除 |
| **重复消费** | 不支持 | ✅ 任意 offset 回溯 |
| **吞吐量** | 中等 | 极高 (百万级/秒) |
| **持久化** | 可选 | 默认持久化 (磁盘) |
| **分区** | 无 | 支持 (Super Stream) |
| **典型场景** | 任务队列、RPC | 日志收集、事件溯源、CDC |
| **端口** | 5672 | 5552 |

---

## 二、依赖 (pom.xml)

```xml
<!-- Spring RabbitMQ Stream 支持 (封装 stream-client) -->
<dependency>
    <groupId>org.springframework.amqp</groupId>
    <artifactId>spring-rabbit-stream</artifactId>
</dependency>
```

**底层依赖：** `spring-rabbit-stream` → `com.rabbitmq:stream-client:0.x`

---

## 三、docker-compose 配置

```yaml
rabbitmq:
  image: rabbitmq:3.9.20-management-alpine
  ports:
    - "5672:5672"      # AMQP
    - "15672:15672"    # 管理界面
    - "5552:5552"      # Stream (新增)
  environment:
    RABBITMQ_DEFAULT_VHOST: my_vhost
    RABBITMQ_DEFAULT_USER: admin
    RABBITMQ_DEFAULT_PASS: 123456
  command: >
    sh -c "rabbitmq-plugins enable --offline rabbitmq_stream
           && rabbitmq-server"
```

---

## 四、核心代码

### 配置 (StreamConfig.java)

```java
@Configuration
public class StreamConfig {

    /**
     * Stream 连接环境
     */
    @Bean(destroyMethod = "close")
    public Environment streamEnvironment() {
        return Environment.builder()
                .host("localhost")
                .port(5552)              // Stream 专用端口
                .username("admin")
                .password("123456")
                .virtualHost("my_vhost")
                .build();
    }

    /**
     * 流管理 (自动创建流)
     */
    @Bean
    public StreamAdmin streamAdmin(Environment environment) {
        Consumer<StreamCreator> creator = streamCreator ->
                streamCreator.name("my-stream")
                        .maxLengthBytes(ByteCapacity.GB(10))   // 最大 10GB
                        .maxAge(Duration.ofDays(7));          // 保留 7 天
        return new StreamAdmin(environment, creator);
    }

    /**
     * 消息发送模板
     */
    @Bean
    public RabbitStreamTemplate rabbitStreamTemplate(Environment environment) {
        return new RabbitStreamTemplate(environment, "my-stream");
    }

    /**
     * 消费者容器工厂
     */
    @Bean
    public StreamRabbitListenerContainerFactory streamListenerContainerFactory(Environment environment) {
        StreamRabbitListenerContainerFactory factory = new StreamRabbitListenerContainerFactory(environment);
        factory.setNativeListener(true);  // 原生 Stream 监听
        return factory;
    }
}
```

### 发送消息 (StreamService.java)

```java
@Service
public class StreamService {

    private final RabbitStreamTemplate rabbitStreamTemplate;

    public void send(String content) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "log");
        message.put("content", content);
        message.put("time", LocalDateTime.now().toString());

        rabbitStreamTemplate.convertAndSend(message)
                .thenAccept(success -> {
                    if (success) {
                        log.info("📤📤📤[Stream 发送成功]");
                    }
                });
    }
}
```

### 消费消息 (StreamConsumer.java)

```java
@Component
public class StreamConsumer implements StreamMessageListener {

    @Override
    public void onStreamMessage(Message message, MessageHandler.Context context) {
        String body = new String(message.getBodyAsBinary(), StandardCharsets.UTF_8);
        log.info("📩📩📩[Stream 收到] stream = {}, offset = {}, body = {}",
                context.stream(), context.offset(), body);
    }

    @Override
    public void onMessage(org.springframework.amqp.core.Message message) {
        // Spring AMQP 通用回调
    }
}
```

---

## 五、核心 API 对照

| RabbitMQ Stream 原生客户端 | Spring AMQP 4.1 (spring-rabbit-stream) | 说明 |
|---------------------------|--------------------------------------|------|
| `Environment` | `Environment` | 连接环境 |
| `Producer` | `RabbitStreamTemplate` | 发送消息 |
| `Consumer` | `StreamRabbitListenerContainerFactory` | 消费消息 |
| - | `StreamAdmin` | 流管理 (创建/删除) |
| `Consumer.messageHandler()` | `StreamMessageListener` | 消息监听 |
| `OffsetSpecification.first()` | `@RabbitListener` (container factory) | 消费位置 |

---

## 六、目录结构

```
c2302-streaming
├── pom.xml
├── README.md
└── src/main
    ├── java/com/github/axinger
    │   ├── C2302StreamingApplication.java  # 启动类
    │   ├── config
    │   │   └── StreamConfig.java           # Stream 环境配置
    │   ├── service
    │   │   └── StreamService.java          # 消息发送
    │   ├── consumer
    │   │   └── StreamConsumer.java         # 消息消费
    │   └── controller
    │       └── StreamController.java       # REST 测试接口
    └── resources
        └── application.yml                 # 配置
```

---

## 五、运行测试

```bash
# 1. 确保 RabbitMQ 开启了 Stream 插件
docker exec rabbitmq rabbitmq-plugins enable rabbitmq_stream
docker restart rabbitmq

# 2. 启动应用
cd c2302-streaming
mvn spring-boot:run
# 端口: 11032
```

```bash
# 3. 发送消息
curl -X POST "http://localhost:11032/stream/send?content=hello-stream"
```

---

## 六、Offset 策略

```java
// 从第一条开始消费 (重复消费所有)
.offset(OffsetSpecification.first())

// 从最新开始 (只消费新消息)
.offset(OffsetSpecification.next())

// 从指定 offset 开始
.offset(OffsetSpecification.offset(100))

// 从指定时间开始
.offset(OffsetSpecification.timestamp(
    System.currentTimeMillis() - 3600000))  // 1小时前
```

---

## 七、常见问题

| 问题 | 原因 | 解决 |
|------|------|------|
| Connection refused: 5552 | Stream 插件未开 | `rabbitmq-plugins enable rabbitmq_stream` |
| Stream 不存在 | 未创建 | 管理界面 → Streams → Add stream |
| 消费不到消息 | offset 不对 | 检查 OffsetSpecification 设置 |
| 内存占用大 | 流数据积压 | 设置流的 retention 策略 (max_age / max_length) |
