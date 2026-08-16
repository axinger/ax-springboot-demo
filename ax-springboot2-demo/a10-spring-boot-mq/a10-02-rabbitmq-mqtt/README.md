# a10-02-rabbitmq-mqtt — MQTT over RabbitMQ

> 使用 **Spring Integration MQTT (Eclipse Paho)** 连接 RabbitMQ 的 `rabbitmq_mqtt` 插件，
> 以标准 MQTT 协议接入，复用 RabbitMQ 已有的 vhost / 账号体系，实现 IoT 设备遥测、状态上报等场景。

---

## 一、核心知识点

### 1. RabbitMQ MQTT 插件

RabbitMQ 通过 `rabbitmq_mqtt` 插件支持标准 MQTT 协议（默认端口 1883），
MQTT 的 topic 会自动映射为 RabbitMQ 的 routing key，**复用 vhost 与账号体系**。

```bash
# 开启插件
rabbitmq-plugins enable rabbitmq_mqtt

# 可选：开启 WebSocket MQTT (15670 端口，浏览器直连)
rabbitmq-plugins enable rabbitmq_web_mqtt
```

**docker-compose 需补充端口与插件启用**（原 compose 未暴露 1883）：

```yaml
rabbitmq:
  image: rabbitmq:3.9.20-management-alpine
  ports:
    - "5672:5672"
    - "15672:15672"
    - "1883:1883"      # MQTT
    - "15675:15675"    # MQTT over WebSocket (可选)
  environment:
    RABBITMQ_DEFAULT_VHOST: my_vhost
    RABBITMQ_DEFAULT_USER: admin
    RABBITMQ_DEFAULT_PASS: 123456
```

### 2. MQTT 关键概念

| 概念 | 说明 |
|------|------|
| **QoS 0** | 至多一次 (At most once)，不确认，可能丢失 |
| **QoS 1** | 至少一次 (At least once)，需确认，可能重复 |
| **QoS 2** | 恰好一次 (Exactly once)，四步握手，最可靠 |
| **Retained** | 保留消息，新订阅者连接后立即收到最后一条 |
| **Clean Session = false** | 持久会话，离线期间消息不丢失（需固定 clientId） |
| **Topic 通配符** | `+` 单层，`#` 多层，如 `iot/telemetry/+`、`iot/#` |

### 3. Spring Integration MQTT 核心组件

```
┌──────────────┐     ┌─────────────────────┐     ┌──────────────────────┐
│ MqttGateway  │────▶│ DirectChannel       │────▶│ MqttPahoMessageHandler│──▶ Broker
│ (@Messaging  │     │ (mqtt_outbound)     │     │ (出站/发布)            │
│  Gateway)    │     └─────────────────────┘     └──────────────────────┘
└──────────────┘

┌──────────────┐     ┌─────────────────────┐     ┌──────────────────────────┐
│ 处理逻辑     │◀────│ DirectChannel       │◀────│ MqttPahoMessageDriven    │◀── Broker
│ (@Service    │     │ (mqtt_inbound)      │     │ ChannelAdapter (入站/订阅)│
│  Activator)  │     └─────────────────────┘     └──────────────────────────┘
└──────────────┘
```

| 组件 | 作用 |
|------|------|
| `MqttPahoClientFactory` | 创建 MQTT 连接的工厂，封装 `MqttConnectOptions` |
| `MqttPahoMessageHandler` | 出站处理器，把通道消息发布到 broker |
| `MqttPahoMessageDrivenChannelAdapter` | 入站适配器，订阅主题并驱动消息流入通道 |
| `@MessagingGateway` | 声明式网关接口，方法调用自动转消息发送到通道 |
| `MqttHeaders.TOPIC / QOS / RECEIVED_TOPIC` | 消息头中的主题、QOS、接收主题 |

### 4. 关键配置项 (`axinger.mqtt.*`)

```yaml
axinger:
  mqtt:
    url: tcp://localhost:1883
    username: admin
    password: 123456
    client-id: ${spring.application.name}
    qos: 1
    retained: false
    completion-timeout: 3000
    consumer-topics:
      - iot/telemetry/+
      - iot/status/+
      - iot/#
```

---

## 二、目录结构

```
a10-02-rabbitmq-mqtt
├── pom.xml
└── src/main
    ├── java/com/github/axinger
    │   ├── A1002RabbitMqttApplication.java    # 启动类
    │   ├── config
    │   │   ├── MqttProperties.java            # 配置绑定
    │   │   ├── MqttConfig.java                # 连接工厂
    │   │   ├── MqttProviderConfig.java        # 出站(生产者)
    │   │   └── MqttConsumerConfig.java        # 入站(消费者)
    │   ├── mqtt
    │   │   ├── MqttGateway.java               # 消息发送网关
    │   │   └── MqttService.java               # 业务服务
    │   └── controller
    │       └── MqttController.java            # REST 测试接口
    └── resources
        └── application.yml                    # 配置
```

---

## 三、运行与测试

### 启动前准备

确保 RabbitMQ 已开启 MQTT 插件并监听 1883 端口。

### 启动应用

```bash
cd a10-02-rabbitmq-mqtt
mvn spring-boot:run
# 默认端口: 11021
```

### 接口测试

```bash
# 1. 发送遥测数据
curl -X POST "http://localhost:11021/mqtt/telemetry?deviceId=dev-001&data=temp:25.6,humidity:60"

# 2. 发布设备状态
curl -X POST "http://localhost:11021/mqtt/status?deviceId=dev-001&online=true"

# 3. 发布自定义消息
curl -X POST "http://localhost:11021/mqtt/publish?topic=iot/test&qos=1&payload=hello"
```

### 用 mosquitto 客户端测试

```bash
# 订阅
mosquitto_sub -h localhost -p 1883 -u admin -P 123456 -V mqttv311 -t "iot/#" -v

# 发布
mosquitto_pub -h localhost -p 1883 -u admin -P 123456 -V mqttv311 -t "iot/telemetry/dev-002" -m '{"temp":22.5}'
```

---

## 四、MQTT 与 AMQP 对比（选型参考）

| 维度 | MQTT | AMQP (RabbitMQ 原生) |
|------|------|----------------------|
| **设计目标** | IoT、移动设备、低带宽 | 企业级消息、复杂路由 |
| **协议开销** | 极小 (2 字节固定头) | 较大 |
| **QoS** | 0/1/2 三种 | 手动确认 + 持久化 |
| **拓扑** | Pub/Sub (Topic) | Exchange + Queue 灵活绑定 |
| **保留消息** | 支持 Retained | 不支持 (需插件/变通) |
| **会话** | Clean Session 控制 | 无状态 |
| **典型场景** | 设备遥测、推送、车联网 | 订单、任务队列、事件驱动 |

---

## 五、常见问题

| 问题 | 原因 | 解决 |
|------|------|------|
| `Connection refused: 1883` | MQTT 插件未开启 | `rabbitmq-plugins enable rabbitmq_mqtt` |
| `ACCESS_REFUSED` | 账号无 vhost 权限 | `rabbitmqctl set_permissions -p my_vhost admin ".*" ".*" ".*"` |
| 消息重复消费 | QoS 1 网络抖动 | 业务层做幂等去重 |
| 订阅收不到历史消息 | Clean Session=true | 设为 false + 固定 clientId |
| 中文乱码 | 默认编码 | 发/收统一 UTF-8 |
