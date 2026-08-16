# c2301-amqp10 — AMQP 1.0 (Spring AMQP 4.1 - spring-amqp-client)

> AMQP 1.0 是高级消息队列协议的最新版本。
> **Spring AMQP 4.1 通过 `spring-amqp-client` 模块原生支持 AMQP 1.0**，
> 基于 Apache Qpid ProtonJ2 客户端，通用 AMQP 1.0 协议 (可跨 broker)。

---

## 一、AMQP 1.0 vs AMQP 0.9.1

| 维度 | AMQP 0.9.1 (RabbitMQ 原生) | AMQP 1.0 (标准协议) |
|------|---------------------------|-------------------|
| **标准化** | 私有协议 | ISO/IEC 国际标准 |
| **Spring Boot** | 2/3/4 都支持 (`spring-boot-starter-amqp`) | **4 only** (`spring-amqp-client`) |
| **客户端** | RabbitMQ Java Client | Apache Qpid ProtonJ2 |
| **互操作性** | 仅限 RabbitMQ | 跨 broker (ActiveMQ, Solace, Azure) |
| **类型系统** | 二进制 | 标准类型系统 (强类型) |
| **流控** | 基于 channel | 基于 link (更精细) |
| **典型场景** | 微服务间消息 | 金融、跨系统互操作 |

---

## 二、docker-compose 配置

```yaml
rabbitmq:
  image: rabbitmq:3.9.20-management-alpine
  ports:
    - "5672:5672"      # AMQP 0.9.1 + AMQP 1.0 (共用)
    - "15672:15672"    # 管理界面
  environment:
    RABBITMQ_DEFAULT_VHOST: my_vhost
    RABBITMQ_DEFAULT_USER: admin
    RABBITMQ_DEFAULT_PASS: 123456
  command: >
    sh -c "rabbitmq-plugins enable --offline rabbitmq_amqp10
           && rabbitmq-server"
```

**注意**：AMQP 1.0 与 AMQP 0.9.1 **共用 5672 端口**，RabbitMQ 自动识别协议版本。

---

## 三、依赖 (pom.xml)

```xml
<!-- Spring AMQP 4.1 通用 AMQP 1.0 支持 (基于 Apache Qpid ProtonJ2) -->
<dependency>
    <groupId>org.springframework.amqp</groupId>
    <artifactId>spring-amqp-client</artifactId>
</dependency>
```

**底层依赖链：**
- `spring-amqp-client` → `org.apache.qpid:protonj2-client` (通用 AMQP 1.0 客户端)
- 可跨 broker: RabbitMQ, ActiveMQ, Solace, Azure Service Bus

**两个 AMQP 1.0 模块对比：**

| 模块 | 底层客户端 | 适用场景 |
|------|-----------|---------|
| `spring-amqp-client` ✅ | Apache Qpid ProtonJ2 | **通用 AMQP 1.0** (跨 broker) |
| `spring-rabbitmq-client` | RabbitMQ amqp-client | RabbitMQ 专用 |

---

## 四、核心 API (AmqpClient 流式 API)

| 操作 | API | 说明 |
|------|-----|------|
| **发送** | `amqpClient.to(address).body(msg).send()` | 流式发送 |
| **接收** | `amqpClient.from(address).timeout(d).receive()` | 流式接收 |
| **连接** | `Client.connect(host, port, options)` | Qpid ProtonJ2 |

---

## 五、核心代码

### 配置 (Amqp10Config.java)

```java
@Configuration
public class Amqp10Config {

    /**
     * AMQP 1.0 连接工厂 (基于 Qpid ProtonJ2 Client)
     */
    @Bean
    public AmqpConnectionFactory amqpConnectionFactory() {
        return new AmqpConnectionFactory() {
            private final Connection connection;

            {
                Client client = Client.create();
                ConnectionOptions options = new ConnectionOptions();
                options.user(username);
                options.password(password);
                // 连接: client.connect(host, port, options)
                connection = client.connect(host, port, options);
            }

            @Override
            public org.apache.qpid.protonj2.client.Connection getConnection() {
                return connection;
            }
        };
    }
}
```

### 发送消息 (Amqp10Service.java)

```java
@Service
public class Amqp10Service {

    private final AmqpClient amqpClient;

    /**
     * 流式发送: amqpClient.to(address).body(message).send()
     */
    public void send(String address, String content) {
        Map<String, Object> message = new HashMap<>();
        message.put("content", content);
        message.put("time", LocalDateTime.now().toString());

        amqpClient.to(address)
                .body(message)
                .send()
                .whenComplete((success, error) -> {
                    log.info("📤📤📤[AMQP 1.0 发送] address = {}, success = {}", address, success);
                });
    }
}
```

### 消费消息 (Amqp10Consumer.java)

```java
@Component
public class Amqp10Consumer implements CommandLineRunner {

    private final AmqpClient amqpClient;

    @Override
    public void run(String... args) {
        consumeLoop();
    }

    /**
     * 持续消费循环
     * 流式接收: amqpClient.from(address).timeout(Duration).receive()
     */
    private void consumeLoop() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                var message = amqpClient.from(queueName)
                        .timeout(Duration.ofSeconds(5))
                        .receive()
                        .get();

                if (message != null) {
                    log.info("📩📩📩[AMQP 1.0 收到] body = {}", message.getBody());
                }
            } catch (Exception e) {
                if (!Thread.currentThread().isInterrupted()) {
                    log.error("❌ AMQP 1.0 消费异常: {}", e.getMessage());
                }
            }
        }
    }
}
```

---

## 六、目录结构

```
c2301-amqp10
├── pom.xml
├── README.md
└── src/main
    ├── java/com/github/axinger
    │   ├── C2301Amqp10Application.java   # 启动类
    │   ├── config
    │   │   └── Amqp10Config.java         # 连接工厂配置
    │   ├── service
    │   │   └── Amqp10Service.java        # 消息发送
    │   └── controller
    │       └── Amqp10Controller.java      # REST 测试接口
    └── resources
        └── application.yml                # 配置
```

---

## 七、运行测试

```bash
# 1. 确保 RabbitMQ 开启了 AMQP 1.0 插件
docker exec rabbitmq rabbitmq-plugins enable rabbitmq_amqp10
docker restart rabbitmq

# 2. 启动应用
cd c2301-amqp10
mvn spring-boot:run
# 端口: 11031
```

```bash
# 3. 发送消息
curl -X POST "http://localhost:11031/amqp10/send?address=test-queue&content=hello-amqp10"
```

---

## 八、常见问题

| 问题 | 原因 | 解决 |
|------|------|------|
| `spring-amqp-client` not found | Spring Boot 版本 < 4.0 | 必须用 Spring Boot 4.1+ |
| Connection refused | AMQP 1.0 插件未开 | `rabbitmq-plugins enable rabbitmq_amqp10` |
| 协议版本不匹配 | 端口冲突 | AMQP 1.0 与 0.9.1 共用 5672，RabbitMQ 自动识别 |
