# a10-02-rabbitmq-ws — WebSocket STOMP 直连 RabbitMQ

> **前端浏览器**与 **Java 后端**都作为 STOMP 客户端，**直接连接 RabbitMQ**，
> 无需经过 Spring WebSocket 服务端中转。
> RabbitMQ 作为消息 Broker 负责消息路由与分发。

---

## 一、架构

```
浏览器 ──STOMP──▶ ┌─────────────────┐
                  │    RabbitMQ     │
Java 客户端 ──STOMP──▶ │  (消息 Broker)  │
                  └─────────────────┘
```

---

## 二、RabbitMQ STOMP 插件配置

### ⚠️ 核心注意：SockJS 不支持

**RabbitMQ 的 `rabbitmq_web_stomp` 插件只支持标准 WebSocket 协议，不支持 SockJS。**

因此：
- ❌ 浏览器不能用 `new SockJS()` + `Stomp.over(socket)`
- ✅ 浏览器用原生 `Stomp.client('ws://...')`
- ✅ Java 用 `StandardWebSocketClient`（不能用 `SockJsClient`）

### docker-compose

```yaml
rabbitmq:
  image: rabbitmq:3.9.20-management-alpine
  ports:
    - "5672:5672"      # AMQP
    - "15672:15672"    # 管理界面
    - "61613:61613"    # STOMP (TCP)
    - "15674:15674"    # STOMP over WebSocket (浏览器)
  environment:
    RABBITMQ_DEFAULT_VHOST: my_vhost
    RABBITMQ_DEFAULT_USER: admin
    RABBITMQ_DEFAULT_PASS: 123456
  command: >
    sh -c "rabbitmq-plugins enable --offline rabbitmq_stomp rabbitmq_web_stomp
           && rabbitmq-server"
```

### 端口说明

| 端口 | 协议 | 用途 |
|------|------|------|
| 61613 | STOMP (TCP) | Java 可选 |
| **15674** | **STOMP over WebSocket** | **浏览器 + Java 都用这个 (标准 WebSocket，非 SockJS)** |

---

## 三、连接配置

```yaml
axinger:
  stomp:
    url: ws://localhost:15674/ws      # WebSocket STOMP 地址
    login: admin
    passcode: 123456
    virtual-host: /my_vhost
    subscriptions:
      - /topic/chat                  # 订阅广播
      - /topic/notice                # 订阅系统通知
```

---

## 四、消息路由

| 目的地 | 用途 |
|--------|------|
| `/topic/xxx` | 广播 (所有订阅者收到) |
| `/queue/xxx` | 点对点 (一个消费者收到) |

---

## 五、核心代码

### Java STOMP 客户端 (StompClient.java)

```java
// ✅ 正确：用 StandardWebSocketClient (原生 WebSocket)
StandardWebSocketClient webSocketClient = new StandardWebSocketClient();
WebSocketStompClient stompClient = new WebSocketStompClient(webSocketClient);
stompClient.setMessageConverter(new MappingJackson2MessageConverter());

// ❌ 错误：不能用 SockJsClient (RabbitMQ 不支持)
// SockJsClient sockJsClient = new SockJsClient(transports);
// WebSocketStompClient stompClient = new WebSocketStompClient(sockJsClient);

// 2. 连接 (带登录头)
StompHeaders headers = new StompHeaders();
headers.setLogin("admin");
headers.setPasscode("123456");
headers.setHost("my_vhost");  // vhost 不要加 / 前缀
stompClient.connect("ws://localhost:15674/ws", new WebSocketHttpHeaders(), headers, sessionHandler);

// 3. 订阅 (负载类型用 Object，兼容 String 和 JSON 对象)
stompSession.subscribe("/topic/notice", new StompFrameHandler() {
    @Override
    public Type getPayloadType(StompHeaders headers) {
        return Object.class;  // ❌ 不能写 String.class，否则 JSON 对象会报错
    }

    @Override
    public void handleFrame(StompHeaders headers, Object payload) {
        // payload 可能是 String 或 LinkedHashMap (JSON 对象)
    }
});

// 4. 发送
stompSession.send("/topic/chat", payload);
```

### 浏览器端 (index.html)

```javascript
// ✅ 正确：用原生 WebSocket (Stomp.client)
stompClient = Stomp.client('ws://localhost:15674/ws');

// ❌ 错误：不能用 SockJS (RabbitMQ 不支持)
// const socket = new SockJS('http://localhost:15674/stomp');
// stompClient = Stomp.over(socket);

stompClient.connect({
    login: 'admin',
    passcode: '123456',
    host: 'my_vhost'           // vhost 不带 / 前缀
}, function(frame) {
    // 订阅系统通知
    stompClient.subscribe('/topic/notice', function(msg) {
        const data = JSON.parse(msg.body);
        console.log('收到:', data);
    });
    // 发送广播
    stompClient.send('/topic/chat', {}, 'hello');
});
```

---

## 六、常见错误

### 错误 1：SockJS 404 Not Found

```
Initial SockJS "Info" request to server failed, url=ws://localhost:15674/ws
org.springframework.web.client.HttpClientErrorException$NotFound: 404 Not Found
```

**原因**：用了 `SockJsClient` / `new SockJS()`，RabbitMQ 不支持 SockJS 协议。

**解决**：改用 `StandardWebSocketClient` / `Stomp.client()`。

### 错误 2：JSON 反序列化失败

```
Could not read JSON: Cannot deserialize value of type `java.lang.String` from Object value (token `JsonToken.START_OBJECT`)
```

**原因**：`getPayloadType` 返回 `String.class`，但收到的是 JSON 对象。

**解决**：改为 `return Object.class;`

### 错误 3：Connection refused

**原因**：STOMP 插件未启用。

**解决**：
```bash
docker exec rabbitmq rabbitmq-plugins enable rabbitmq_stomp rabbitmq_web_stomp
docker restart rabbitmq
```

---

## 七、系统推送模拟

`SystemPushSimulator` 每 5 秒自动推送一条系统通知到 `/topic/notice`：

```json
{
  "type": "system",
  "from": "运维监控",
  "content": "CPU 使用率超过 80%，请注意",
  "level": "warning",
  "time": "2026-08-16T10:30:15"
}
```

---

## 八、运行测试

```bash
# 1. 启动 RabbitMQ (确保 STOMP 插件已开启)
docker-compose up -d rabbitmq

# 2. 启动应用
cd a10-02-rabbitmq-ws
mvn spring-boot:run

# 3. 打开浏览器 http://localhost:11022/
#    点击「连接」，每 5 秒自动收到系统推送
```

```bash
# 4. Java 端手动发消息
curl -X POST "http://localhost:11022/test/broadcast?content=hello"
curl -X POST "http://localhost:11022/test/private?to=user2&content=hi"
```
