# a10-02-rabbitmq-ws-security — WebSocket STOMP + JWT 认证

> **Spring Boot 作为 WebSocket 服务端**，前端连 Spring，Spring 通过 STOMP Broker Relay 连 RabbitMQ，
> 结合 **Spring Security + JWT** 实现"未登录无法连接"。

---

## 一、架构

```
┌─────────────────────────────────────────────────────────────────────────┐
│                                                                         │
│  浏览器 ──WS──▶ Spring WebSocket Server ──STOMP Broker Relay──▶ RabbitMQ   │
│         (JWT)     (握手认证)              (消息转发)                      │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## 二、核心流程

### 认证流程

```
1. POST /auth/login { username, password }
   └─ 校验成功 → 返回 { token: "eyJhbG..." }

2. 浏览器: new SockJS('/ws?token=' + token)
   └─ Spring: AuthHandshakeInterceptor.beforeHandshake()
      ├─ token 合法 → 放行，构建 Principal
      └─ token 非法 → return false → 403 拒绝

3. 连接建立 → 订阅 /topic, /user/queue
```

### 消息路由

| 方向 | 路径 |
|------|------|
| 浏览器 → Spring → RabbitMQ | `send /app/chat.broadcast` → RabbitMQ `/topic/chat` |
| RabbitMQ → Spring → 浏览器 | RabbitMQ `/topic/notice` → 浏览器订阅 |
| 点对点 | 浏览器订阅 `/user/queue/chat` |

---

## 三、目录结构

```
a10-02-rabbitmq-ws-security
├── pom.xml
├── README.md
└── src/main
    ├── java/com/github/axinger
    │   ├── A1002RabbitWsSecurityApplication.java  # 启动类
    │   ├── config
    │   │   └── WebSocketConfig.java               # WS + Broker Relay
    │   ├── security
    │   │   ├── JwtUtil.java                       # JWT 工具
    │   │   └── SecurityConfig.java                # Spring Security
    │   ├── websocket
    │   │   ├── AuthHandshakeInterceptor.java      # 握手拦截 (JWT 校验)
    │   │   └── AuthHandshakeHandler.java          # Principal 构建
    │   ├── controller
    │   │   ├── AuthController.java                # /auth/login
    │   │   ├── WsController.java                  # WS 消息处理
    │   │   └── IndexController.java               # 页面路由
    │   └── service
    │       └── NotificationService.java           # 推送服务
    └── resources
        ├── application.yml
        ├── static/js (sockjs, stomp)
        └── templates (login.html, index.html)
```

---

## 四、运行测试

```bash
# 1. 确保 RabbitMQ 开启了 STOMP 插件
docker exec rabbitmq rabbitmq-plugins enable rabbitmq_stomp
docker restart rabbitmq

# 2. 启动应用
cd a10-02-rabbitmq-ws-security
mvn spring-boot:run
# 端口: 11023
```

```bash
# 3. 浏览器打开 http://localhost:11023/login
#    使用 admin/123456 或 user1/123456 登录

# 4. 多开浏览器标签，用不同账号登录测试广播/私聊
```

---

## 五、接口文档

| 接口 | 方法 | 说明 |
|------|------|------|
| `/auth/login` | POST | 登录获取 JWT |
| `/auth/info` | GET | 验证 Token |
| `/ws?token=xxx` | WS | WebSocket 端点 |
| `/ws/admin/broadcast` | POST | 服务端广播 |
| `/ws/admin/send-to-user` | POST | 服务端推送给用户 |

---

## 六、常见问题

| 问题 | 原因 | 解决 |
|------|------|------|
| 403 拒绝握手 | token 无效或缺失 | 先登录获取 token |
| Connection refused: 61613 | STOMP 插件未开 | `rabbitmq-plugins enable rabbitmq_stomp` |
| 消息收不到 | 订阅路径不一致 | 确认 topic/queue 路径相同 |
