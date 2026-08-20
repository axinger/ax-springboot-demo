# a1502-service-auth — 服务间调用认证

> A 服务直接调用 B 服务，**一次性**完成认证 + 业务请求，无需先登录再调业务。

## 核心思路

```
┌────────────┐                          ┌────────────┐
│  A 服务     │  ── 带认证头的业务请求 ──→  │  B 服务     │
│  (调用方)   │                          │  (被调方)   │
│            │                          │            │
│ 1.生成凭证  │    Header: Xxx-Token     │ 1.拦截提取  │
│ 2.放入请求头 │  ─────────────────────→  │ 2.验证签名  │
│ 3.发送请求  │                          │ 3.执行业务  │
│            │  ←── 业务响应 ───────────  │ 4.返回结果  │
└────────────┘                          └────────────┘
```

**关键：A 每次请求时生成认证信息放入 Header，B 的拦截器在同一个请求里完成鉴权。**

---

## 三种方案对比

| 特性 | JWT 身份认证 | JWT 参数签名 | API Key + 签名 |
|------|------------|-------------|---------------|
| 复杂度 | 中 | 中 | 低 |
| 请求头数 | 1 个 | 1 个 | 3 个 |
| **防参数篡改** | ❌ | ✅ | ❌ |
| 参数传递位置 | Body/Query | JWT Payload | Body/Query |
| 防重放 | exp + jti | exp + jti | timestamp + 容差 |
| 适合场景 | 纯身份认证 | **防篡改（支付等）** | 简单内部调用 |
| mode 配置 | `identity`（默认） | `param` | — |

---

## 方案一：JWT 签名

### 原理

```
A 服务（调用方）                          B 服务（被调方）
─────────────────                        ─────────────────
1. 用共享 secret 签名 JWT                 1. 从 Header 提取 JWT
   iss: 调用方标识                          2. 用同一 secret 验证签名
   aud: 目标服务标识                        3. 校验 iss/aud/exp
   exp: 过期时间                            4. 解析调用方身份
   svc: 服务名                              5. 执行业务
2. 放入 Header: X-Service-Token
3. 发送请求
```

### A 服务配置（调用方）

```yaml
# application.yml
service:
  auth:
    jwt:
      enabled: true
      secret: "my-shared-secret-key-32bytes-long!!"  # 必须和 B 一致
      issuer: "order-service"     # 本服务标识
      audience: "user-service"    # 目标服务标识
      expire-seconds: 300
      header-name: "X-Service-Token"
```

```java
// A 服务：创建 RestTemplate 并附加 JWT 拦截器
@Configuration
public class ServiceAuthConfig {

    @Bean
    public RestTemplate internalServiceRestTemplate(
            JwtServiceAuthUtil jwtUtil,
            JwtServiceAuthProperties jwtProps) {

        return new RestTemplateBuilder()
                .additionalInterceptors(
                        new JwtServiceClientInterceptor(jwtUtil, jwtProps, "order-service", "订单服务"))
                .build();
    }
}

// 使用
@Service
public class UserServiceClient {
    @Autowired
    private RestTemplate internalServiceRestTemplate;

    public UserInfo getUser(Long userId) {
        // 自动附加 JWT Token，一次性完成认证 + 业务请求
        return internalServiceRestTemplate.getForObject(
                "http://user-service/api/internal/user-info?userId=" + userId,
                UserInfo.class);
    }
}
```

### B 服务配置（被调方）

```yaml
# application.yml
service:
  auth:
    jwt:
      enabled: true
      secret: "my-shared-secret-key-32bytes-long!!"  # 必须和 A 一致
      issuer: "order-service"     # 信任的调用方
      audience: "user-service"    # 本服务标识
      path-patterns:
        - "/api/internal/**"
```

```java
// B 服务：注册拦截器（自动配置已注册，只需配置路径）
@Configuration
public class WebConfig implements WebMvcConfigurer {
    // JwtServiceAuthAutoConfiguration 已自动注册拦截器
    // 只需确保配置了 service.auth.jwt.path-patterns
}

// 受保护的业务接口
@RestController
@RequestMapping("/api/internal")
public class InternalApiController {

    @GetMapping("/user-info")
    public UserInfo getUserInfo(@RequestParam Long userId) {
        // 拦截器已验证，可直接获取调用方身份
        String caller = ServiceAuthContext.getCallerService();
        log.info("服务 {} 在调用我", caller);

        // 执行业务...
        return userService.getUserInfo(userId);
    }
}
```

---

## 方案二：API Key + 签名

### 原理

```
A 服务（调用方）                          B 服务（被调方）
─────────────────                        ─────────────────
1. 读取 apiKey + apiSecret               1. 从 Header 提取三个字段
2. 生成 timestamp                        2. 根据 apiKey 查找对应 secret
3. 计算签名:                             3. 校验 timestamp 在容差内
   HMAC-SHA256(secret, key+timestamp)     4. 重新计算签名并比对
4. 放入三个 Header:                      5. 执行业务
   X-Api-Key: key
   X-Timestamp: timestamp
   X-Signature: signature
5. 发送请求
```

### A 服务配置（调用方）

```yaml
# application.yml
internal-service:
  api-key: "order-key-001"
  api-secret: "order-secret-001"
```

```java
@Configuration
public class ServiceAuthConfig {

    @Value("${internal-service.api-key}")
    private String apiKey;

    @Value("${internal-service.api-secret}")
    private String apiSecret;

    @Bean
    public RestTemplate internalServiceRestTemplate(
            ApiKeyServiceAuthUtil authUtil,
            ApiKeyServiceAuthProperties props) {

        return new RestTemplateBuilder()
                .additionalInterceptors(
                        new ApiKeyServiceClientInterceptor(authUtil, props, apiKey, apiSecret))
                .build();
    }
}
```

### B 服务配置（被调方）

```yaml
# application.yml
service:
  auth:
    api-key:
      enabled: true
      header-api-key: "X-Api-Key"
      header-timestamp: "X-Timestamp"
      header-signature: "X-Signature"
      timestamp-tolerance: 300    # 5 分钟容差
      trusted-services:
        - key: "order-key-001"
          secret: "order-secret-001"
          name: "订单服务"
        - key: "inventory-key-001"
          secret: "inventory-secret-001"
          name: "库存服务"
      path-patterns:
        - "/api/internal/**"
```

---

## 密钥管理

### 生成随机密钥

```java
// JWT secret（32 字节）
byte[] jwtSecret = RandomUtil.randomBytes(32);
String secret = Base32.encode(jwtSecret);

// API Key / Secret
String apiKey = "srv_" + Base32.encode(RandomUtil.randomBytes(16)).substring(0, 20);
String apiSecret = Base32.encode(RandomUtil.randomBytes(32));
```

### 生产环境建议

| 存储方式 | 适用场景 |
|---------|---------|
| **配置中心**（Nacos/Apollo） | 密钥加密存储，两服务订阅同一配置 |
| **Vault / K8s Secret** | 最安全，密钥不落地 |
| **数据库** | API Key 方案，支持动态增删调用方 |
| **环境变量** | 简单部署，CI/CD 注入 |

---

## 方案三：JWT 参数签名（防篡改）

> 将业务参数放入 JWT Payload，签名覆盖参数，等价于 Sa-Token Sign 的效果。

### 原理

```
A 服务（调用方）                              B 服务（被调方）
─────────────────                            ─────────────────
1. 准备业务参数 Map                           1. 拦截器从 Header 提取 JWT
2. jwtParamUtil.generateToken(service, params) 2. parseAndVerify(token)
   → params 放入 JWT Payload                   → 验证签名（篡改则失败）
   → 签名覆盖 params                           3. getParams(jwt) 提取参数
3. 拦截器自动：                                4. 放入 request.getAttribute
   - 清空 URL Query                           5. 业务方法从 Request 获取参数
   - 清空 Body
   - JWT 放入 Header
4. 发送请求（无参数，参数在 JWT 中）
```

### 配置

```yaml
# B 服务 application.yml
service:
  auth:
    jwt:
      enabled: true
      mode: param                    # 关键：param 模式
      secret: "shared-secret-32bytes-key-for-both"
      issuer: "order-service"        # 信任的调用方
      audience: "payment-service"    # 本服务
      expire-seconds: 300
      path-patterns:
        - "/api/internal/**"
```

### A 服务（调用方）

```java
@Bean
public RestTemplate internalRestTemplate(
        JwtParamAuthUtil jwtParamUtil,
        JwtServiceAuthProperties props) {

    return new RestTemplateBuilder()
            .additionalInterceptors(
                    new JwtParamClientInterceptor(jwtParamUtil, props, "order-service", "订单服务"))
            .build();
}

// 使用：正常传参，拦截器自动提取并放入 JWT
restTemplate.postForObject(
    "http://payment-service/api/internal/transfer",
    Map.of("from", "A", "to", "B", "amount", 100),  // 拦截器会提取这些参数
    String.class);
```

### B 服务（被调方）

```java
@RestController
@RequestMapping("/api/internal")
public class TransferController {

    @PostMapping("/transfer")
    public Result transfer(HttpServletRequest request) {
        // 从 JWT Payload 提取参数（防篡改）
        Map<String, Object> params = (Map<String, Object>)
                request.getAttribute(JwtParamInterceptor.PARAMS_ATTR_KEY);

        String from = (String) params.get("from");
        String to = (String) params.get("to");
        BigDecimal amount = new BigDecimal(params.get("amount").toString());

        // 执行业务...
        return Result.success();
    }
}
```

### 安全效果

| 攻击方式 | 结果 |
|---------|------|
| 篡改参数（amount 100→10000） | ❌ 签名验证失败，请求被拒 |
| 篡改签名 | ❌ 验证失败 |
| 重放过期 Token | ❌ exp 校验失败 |
| 重放相同 jti | ❌ 可扩展 jti 去重 |
| 伪造 Token | ❌ 无正确 secret 无法签名 |

---

## 类结构

```
com.github.axinger.auth.service
├── common/
│   ├── ServiceAuthContext.java      — ThreadLocal 认证上下文
│   └── ServiceAuthException.java    — 认证异常
├── jwt/
│   ├── JwtServiceAuthProperties.java         — JWT 配置项（含 mode 字段）
│   ├── JwtServiceAuthUtil.java               — JWT 身份认证工具（mode=identity）
│   ├── JwtParamAuthUtil.java                 — JWT 参数签名工具（mode=param）
│   ├── JwtServiceInterceptor.java            — 身份认证拦截器（B 用）
│   ├── JwtParamInterceptor.java              — 参数签名拦截器（B 用）
│   ├── JwtServiceClientInterceptor.java      — 身份认证客户端拦截器（A 用）
│   ├── JwtParamClientInterceptor.java        — 参数签名客户端拦截器（A 用）
│   ├── JwtServiceAuthAutoConfiguration.java  — 自动配置（identity 模式）
│   └── JwtParamAuthAutoConfiguration.java    — 自动配置（param 模式）
├── apikey/
│   ├── ApiKeyServiceAuthProperties.java         — API Key 配置项
│   ├── ApiKeyServiceAuthUtil.java               — 签名生成/验证工具
│   ├── ApiKeyServiceInterceptor.java            — 服务端拦截器（B 用）
│   ├── ApiKeyServiceClientInterceptor.java      — 客户端拦截器（A 用）
│   └── ApiKeyServiceAuthAutoConfiguration.java  — 自动配置
├── demo/
│   └── InternalApiController.java     — 受保护的接口示例
└── config/
    └── ServiceAuthGlobalExceptionHandler.java  — 全局异常处理
```

---

## 测试

```bash
cd a15-auth/a1502-service-auth
mvn test -Dtest=ServiceAuthDemoTest -Dskip.tests.override=false
```

12 个测试用例覆盖：
- JWT 生成/验证、过期、错误密钥、篡改检测
- API Key 签名/验证、错误签名、未知 Key、时间戳超差、时序攻击防护
- 两种方案的完整 A → B 调用流程
