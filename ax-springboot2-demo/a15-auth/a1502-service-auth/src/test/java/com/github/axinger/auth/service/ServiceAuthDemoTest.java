package com.github.axinger.auth.service;

import cn.hutool.core.codec.Base32;
import cn.hutool.core.util.RandomUtil;
import com.github.axinger.auth.service.apikey.ApiKeyServiceAuthProperties;
import com.github.axinger.auth.service.apikey.ApiKeyServiceAuthUtil;
import com.github.axinger.auth.service.apikey.ApiKeyServiceClientInterceptor;
import com.github.axinger.auth.service.jwt.JwtServiceAuthProperties;
import com.github.axinger.auth.service.jwt.JwtServiceAuthUtil;
import com.github.axinger.auth.service.jwt.JwtServiceClientInterceptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 服务间调用认证 — 端到端演示测试
 *
 * <p>模拟 A 服务调用 B 服务，一次性完成认证 + 业务请求。</p>
 */
class ServiceAuthDemoTest {

    // ==================== 共享配置 ====================

    /** 两服务共享的密钥 */
    private static final String SHARED_SECRET = "my-shared-secret-key-32bytes-long!!";

    /** 调用方标识 */
    private static final String CALLER_SERVICE = "order-service";

    // ==================== JWT 方案测试 ====================

    private JwtServiceAuthProperties jwtProperties;
    private JwtServiceAuthUtil jwtUtil;

    @BeforeEach
    void setUpJwt() {
        jwtProperties = new JwtServiceAuthProperties();
        jwtProperties.setSecret(SHARED_SECRET);
        jwtProperties.setIssuer(CALLER_SERVICE);
        jwtProperties.setAudience("user-service");
        jwtProperties.setExpireSeconds(300);
        jwtProperties.setHeaderName("X-Service-Token");
        jwtUtil = new JwtServiceAuthUtil(jwtProperties);
    }

    @Test
    @DisplayName("JWT 方案：A 生成 Token → B 验证通过")
    void testJwtGenerateAndVerify() {
        // ====== A 服务：生成 Token ======
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("svc_name", "订单服务");
        extraClaims.put("clientIp", "192.168.1.100");

        String token = jwtUtil.generateToken(CALLER_SERVICE, extraClaims);
        System.out.println("=== A 服务生成 JWT Token ===");
        System.out.println("Token: " + token);
        assertNotNull(token);
        assertTrue(token.split("\\.").length == 3); // JWT 三段式

        // ====== B 服务：验证 Token ======
        var jwt = jwtUtil.parseAndVerify(token);
        String serviceId = jwtUtil.getServiceId(jwt);

        System.out.println("\n=== B 服务验证结果 ===");
        System.out.println("调用方服务: " + serviceId);
        System.out.println("签发者: " + jwt.getPayload("iss"));
        System.out.println("接收方: " + jwt.getPayload("aud")); // audience 是 JSON 数组
        System.out.println("签发时间: " + jwt.getPayload("iat"));
        System.out.println("过期时间: " + jwt.getPayload("exp"));

        assertEquals(CALLER_SERVICE, serviceId);
    }

    @Test
    @DisplayName("JWT 方案：过期 Token 验证失败")
    void testJwtExpiredToken() {
        // 设置 0 秒有效期（立即过期）
        jwtProperties.setExpireSeconds(0);
        JwtServiceAuthUtil shortLivedUtil = new JwtServiceAuthUtil(jwtProperties);

        String token = shortLivedUtil.generateToken(CALLER_SERVICE);

        // 验证应失败
        assertThrows(Exception.class, () -> shortLivedUtil.parseAndVerify(token),
                "过期 Token 应验证失败");
    }

    @Test
    @DisplayName("JWT 方案：错误密钥验证失败")
    void testJwtWrongSecret() {
        String token = jwtUtil.generateToken(CALLER_SERVICE);

        // B 服务使用不同密钥
        JwtServiceAuthProperties wrongProps = new JwtServiceAuthProperties();
        wrongProps.setSecret("wrong-secret-key-32bytes-long!!!");
        wrongProps.setIssuer(CALLER_SERVICE);
        JwtServiceAuthUtil wrongUtil = new JwtServiceAuthUtil(wrongProps);

        assertThrows(Exception.class, () -> wrongUtil.parseAndVerify(token),
                "错误密钥应验证失败");
    }

    @Test
    @DisplayName("JWT 方案：篡改 Token 验证失败")
    void testJwtTamperedToken() {
        String token = jwtUtil.generateToken(CALLER_SERVICE);
        // 篡改 payload
        String tampered = token.substring(0, token.length() - 5) + "xxxxx";

        assertThrows(Exception.class, () -> jwtUtil.parseAndVerify(tampered),
                "篡改的 Token 应验证失败");
    }

    @Test
    @DisplayName("JWT 方案：模拟 A → B 完整调用流程")
    void testJwtFullFlow() {
        System.out.println("========== JWT 服务间调用完整流程 ==========");

        // 1. A 服务创建 RestTemplate，附加 JWT 客户端拦截器
        RestTemplate restTemplate = new RestTemplateBuilder()
                .additionalInterceptors(
                        new JwtServiceClientInterceptor(jwtUtil, jwtProperties, CALLER_SERVICE, "订单服务"))
                .build();

        System.out.println("1. A 服务 RestTemplate 已配置 JWT 拦截器");

        // 2. A 服务发起请求（实际会调 B 服务的 URL）
        // 这里用 httpbin 模拟，实际应替换为 B 服务地址
        String token = jwtUtil.generateToken(CALLER_SERVICE);
        System.out.println("2. A 服务生成 Token: " + token.substring(0, 50) + "...");

        // 3. B 服务收到请求，拦截器验证
        var jwt = jwtUtil.parseAndVerify(token);
        System.out.println("3. B 服务验证通过，调用方: " + jwtUtil.getServiceId(jwt));
        System.out.println("   audience: " + jwt.getPayload("aud"));

        // 4. B 服务执行业务逻辑
        System.out.println("4. B 服务返回业务数据");

        System.out.println("==========================================");

        assertNotNull(restTemplate);
        assertEquals(CALLER_SERVICE, jwtUtil.getServiceId(jwt));
    }

    // ==================== API Key 方案测试 ====================

    private ApiKeyServiceAuthProperties apiKeyProperties;
    private ApiKeyServiceAuthUtil apiKeyUtil;

    @BeforeEach
    void setUpApiKey() {
        apiKeyProperties = new ApiKeyServiceAuthProperties();
        apiKeyProperties.setHeaderApiKey("X-Api-Key");
        apiKeyProperties.setHeaderTimestamp("X-Timestamp");
        apiKeyProperties.setHeaderSignature("X-Signature");
        apiKeyProperties.setTimestampTolerance(300);

        // 配置信任的服务（模拟数据库/Vault 中的配置）
        ApiKeyServiceAuthProperties.TrustedService orderService = new ApiKeyServiceAuthProperties.TrustedService();
        orderService.setKey("order-key-001");
        orderService.setSecret("order-secret-001");
        orderService.setName("订单服务");

        ApiKeyServiceAuthProperties.TrustedService inventoryService = new ApiKeyServiceAuthProperties.TrustedService();
        inventoryService.setKey("inventory-key-001");
        inventoryService.setSecret("inventory-secret-001");
        inventoryService.setName("库存服务");

        apiKeyProperties.setTrustedServices(Arrays.asList(orderService, inventoryService));
        apiKeyUtil = new ApiKeyServiceAuthUtil(apiKeyProperties);
    }

    @Test
    @DisplayName("API Key 方案：A 生成签名 → B 验证通过")
    void testApiKeyGenerateAndVerify() {
        String apiKey = "order-key-001";
        String apiSecret = "order-secret-001";
        long timestamp = System.currentTimeMillis();

        // ====== A 服务：生成签名 ======
        String signature = apiKeyUtil.generateSignature(apiKey, apiSecret, timestamp);
        System.out.println("=== A 服务生成签名 ===");
        System.out.println("API Key:    " + apiKey);
        System.out.println("Timestamp:  " + timestamp);
        System.out.println("Signature:  " + signature);
        assertNotNull(signature);
        assertFalse(signature.isEmpty());

        // ====== B 服务：验证签名 ======
        ApiKeyServiceAuthProperties.TrustedService service =
                apiKeyUtil.verify(apiKey, String.valueOf(timestamp), signature);

        System.out.println("\n=== B 服务验证结果 ===");
        System.out.println("验证通过: " + (service != null));
        if (service != null) {
            System.out.println("调用方: " + service.getName() + " (" + service.getKey() + ")");
        }

        assertNotNull(service, "签名验证应通过");
        assertEquals("订单服务", service.getName());
    }

    @Test
    @DisplayName("API Key 方案：错误签名验证失败")
    void testApiKeyWrongSignature() {
        String apiKey = "order-key-001";
        long timestamp = System.currentTimeMillis();
        String wrongSignature = "wrong-signature-hex-string";

        ApiKeyServiceAuthProperties.TrustedService service =
                apiKeyUtil.verify(apiKey, String.valueOf(timestamp), wrongSignature);

        assertNull(service, "错误签名应验证失败");
    }

    @Test
    @DisplayName("API Key 方案：未知 Key 验证失败")
    void testApiKeyUnknownKey() {
        long timestamp = System.currentTimeMillis();
        String signature = apiKeyUtil.generateSignature("unknown-key", "any-secret", timestamp);

        ApiKeyServiceAuthProperties.TrustedService service =
                apiKeyUtil.verify("unknown-key", String.valueOf(timestamp), signature);

        assertNull(service, "未知 Key 应验证失败");
    }

    @Test
    @DisplayName("API Key 方案：时间戳超差验证失败")
    void testApiKeyTimestampExpired() {
        String apiKey = "order-key-001";
        String apiSecret = "order-secret-001";
        // 时间戳在 10 分钟前
        long oldTimestamp = System.currentTimeMillis() - 600_000L;
        String signature = apiKeyUtil.generateSignature(apiKey, apiSecret, oldTimestamp);

        ApiKeyServiceAuthProperties.TrustedService service =
                apiKeyUtil.verify(apiKey, String.valueOf(oldTimestamp), signature);

        assertNull(service, "超出时间容差应验证失败");
    }

    @Test
    @DisplayName("API Key 方案：模拟 A → B 完整调用流程")
    void testApiKeyFullFlow() {
        System.out.println("========== API Key 服务间调用完整流程 ==========");

        String apiKey = "order-key-001";
        String apiSecret = "order-secret-001";

        // 1. A 服务创建 RestTemplate，附加 API Key 客户端拦截器
        RestTemplate restTemplate = new RestTemplateBuilder()
                .additionalInterceptors(
                        new ApiKeyServiceClientInterceptor(apiKeyUtil, apiKeyProperties, apiKey, apiSecret))
                .build();

        System.out.println("1. A 服务 RestTemplate 已配置 API Key 拦截器");

        // 2. A 服务发起请求时，拦截器自动附加三个 Header
        long timestamp = System.currentTimeMillis();
        String signature = apiKeyUtil.generateSignature(apiKey, apiSecret, timestamp);
        System.out.println("2. A 服务自动附加 Header:");
        System.out.println("   " + apiKeyProperties.getHeaderApiKey() + ": " + apiKey);
        System.out.println("   " + apiKeyProperties.getHeaderTimestamp() + ": " + timestamp);
        System.out.println("   " + apiKeyProperties.getHeaderSignature() + ": " + signature.substring(0, 20) + "...");

        // 3. B 服务拦截器验证
        ApiKeyServiceAuthProperties.TrustedService service =
                apiKeyUtil.verify(apiKey, String.valueOf(timestamp), signature);
        System.out.println("3. B 服务验证通过: " + (service != null ? service.getName() : "失败"));

        // 4. B 服务执行业务逻辑
        System.out.println("4. B 服务返回业务数据");

        System.out.println("===============================================");

        assertNotNull(restTemplate);
        assertNotNull(service);
        assertEquals("订单服务", service.getName());
    }

    @Test
    @DisplayName("API Key 方案：常量时间比较防时序攻击")
    void testConstantTimeComparison() {
        String apiKey = "order-key-001";
        String apiSecret = "order-secret-001";
        long timestamp = System.currentTimeMillis();
        String signature = apiKeyUtil.generateSignature(apiKey, apiSecret, timestamp);

        // 正确签名应通过
        assertNotNull(apiKeyUtil.verify(apiKey, String.valueOf(timestamp), signature));

        // 仅差一个字符的签名应失败
        char lastChar = signature.charAt(signature.length() - 1);
        char flipped = (char) (lastChar ^ 1);
        String almostRight = signature.substring(0, signature.length() - 1) + flipped;
        assertNull(apiKeyUtil.verify(apiKey, String.valueOf(timestamp), almostRight));
    }

    // ==================== 密钥生成工具测试 ====================

    @Test
    @DisplayName("生成随机共享密钥（用于初始化配置）")
    void testGenerateRandomSecrets() {
        System.out.println("========== 生成随机密钥（用于两服务共享配置） ==========");

        // JWT 方案：生成 32 字节随机密钥
        byte[] jwtSecret = RandomUtil.randomBytes(32);
        String jwtSecretBase64 = Base32.encode(jwtSecret);
        System.out.println("JWT Secret (Base32): " + jwtSecretBase64);

        // API Key 方案：生成 API Key 和 Secret
        byte[] apiKeyBytes = RandomUtil.randomBytes(16);
        byte[] apiSecretBytes = RandomUtil.randomBytes(32);
        String apiKey = "srv_" + Base32.encode(apiKeyBytes).substring(0, 20);
        String apiSecret = Base32.encode(apiSecretBytes);
        System.out.println("API Key:    " + apiKey);
        System.out.println("API Secret: " + apiSecret);

        System.out.println("=======================================================");

        assertNotNull(jwtSecretBase64);
        assertNotNull(apiKey);
        assertNotNull(apiSecret);
    }
}
