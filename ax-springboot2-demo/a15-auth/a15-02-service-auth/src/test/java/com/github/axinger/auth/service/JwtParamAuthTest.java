package com.github.axinger.auth.service;

import cn.hutool.json.JSONUtil;
import com.github.axinger.auth.service.jwt.JwtParamAuthUtil;
import com.github.axinger.auth.service.jwt.JwtServiceAuthProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JWT 参数签名方案测试 — 参数放入 JWT Payload，防篡改
 *
 * <p>核心验证：参数被放入 JWT，签名覆盖参数，篡改则验证失败。</p>
 */
class JwtParamAuthTest {

    private static final String SHARED_SECRET = "test-shared-secret-key-32bytes-long!";
    private JwtServiceAuthProperties properties;
    private JwtParamAuthUtil jwtParamUtil;

    @BeforeEach
    void setUp() {
        properties = new JwtServiceAuthProperties();
        properties.setSecret(SHARED_SECRET);
        properties.setIssuer("order-service");
        properties.setAudience("payment-service");
        properties.setExpireSeconds(300);
        properties.setHeaderName("X-Service-Token");
        jwtParamUtil = new JwtParamAuthUtil(properties);
    }

    @Test
    @DisplayName("参数放入 JWT → 验证通过 → 提取参数一致")
    void testParamInJwtRoundTrip() {
        // ====== A 服务：将业务参数放入 JWT ======
        Map<String, Object> params = new HashMap<>();
        params.put("orderId", "ORD-20260814-001");
        params.put("amount", 99.00);
        params.put("userId", 10001);
        params.put("reason", "退款");

        String token = jwtParamUtil.generateToken("order-service", params);

        System.out.println("=== A 服务：参数放入 JWT ===");
        System.out.println("原始参数: " + JSONUtil.toJsonStr(params));
        System.out.println("生成 Token: " + token.substring(0, 60) + "...");

        assertNotNull(token);

        // ====== B 服务：验证 JWT + 提取参数 ======
        var jwt = jwtParamUtil.parseAndVerify(token);
        Map<String, Object> extractedParams = jwtParamUtil.getParams(jwt);

        System.out.println("\n=== B 服务：验证并提取参数 ===");
        System.out.println("提取参数: " + JSONUtil.toJsonStr(extractedParams));
        System.out.println("调用方: " + jwtParamUtil.getServiceId(jwt));

        // 验证参数完整无误
        assertEquals("ORD-20260814-001", extractedParams.get("orderId"));
        assertEquals(99.00, ((Number) extractedParams.get("amount")).doubleValue(), 0.001);
        assertEquals(10001, ((Number) extractedParams.get("userId")).intValue());
        assertEquals("退款", extractedParams.get("reason"));
        assertEquals("order-service", jwtParamUtil.getServiceId(jwt));
    }

    @Test
    @DisplayName("参数被篡改 → 签名验证失败（模拟中间人攻击）")
    void testTamperedParamsFailVerification() {
        // A 服务生成原始 Token
        Map<String, Object> params = new HashMap<>();
        params.put("orderId", "ORD-001");
        params.put("amount", 100);

        String token = jwtParamUtil.generateToken("order-service", params);

        // 攻击者尝试篡改 Token（修改 payload 中的 amount 从 100 → 10000）
        // JWT 格式: header.payload.signature
        String[] parts = token.split("\\.");
        assertEquals(3, parts.length);

        // 篡改 payload（Base64 解码 → 修改 → 编码回去）
        String originalPayload = new String(java.util.Base64.getUrlDecoder().decode(parts[1]));
        String tamperedPayload = originalPayload.replace("\"amount\":100", "\"amount\":10000");
        String tamperedPayloadBase64 = java.util.Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(tamperedPayload.getBytes());

        String tamperedToken = parts[0] + "." + tamperedPayloadBase64 + "." + parts[2];

        System.out.println("=== 模拟参数篡改攻击 ===");
        System.out.println("原始 amount: 100");
        System.out.println("篡改后 amount: 10000");

        // B 服务验证应失败
        assertThrows(Exception.class, () -> jwtParamUtil.parseAndVerify(tamperedToken),
                "参数被篡改，签名验证应失败");
    }

    @Test
    @DisplayName("签名被篡改 → 验证失败")
    void testTamperedSignatureFails() {
        Map<String, Object> params = new HashMap<>();
        params.put("orderId", "ORD-001");
        params.put("amount", 100);

        String token = jwtParamUtil.generateToken("order-service", params);

        // 篡改签名最后几位
        String tamperedToken = token.substring(0, token.length() - 4) + "XXXX";

        assertThrows(Exception.class, () -> jwtParamUtil.parseAndVerify(tamperedToken),
                "签名被篡改，验证应失败");
    }

    @Test
    @DisplayName("错误密钥 → 验证失败")
    void testWrongSecretFails() {
        Map<String, Object> params = new HashMap<>();
        params.put("orderId", "ORD-001");

        String token = jwtParamUtil.generateToken("order-service", params);

        // B 服务使用错误密钥
        JwtServiceAuthProperties wrongProps = new JwtServiceAuthProperties();
        wrongProps.setSecret("wrong-secret-key-32bytes-long!!");
        wrongProps.setIssuer("order-service");
        wrongProps.setAudience("payment-service");
        JwtParamAuthUtil wrongUtil = new JwtParamAuthUtil(wrongProps);

        assertThrows(Exception.class, () -> wrongUtil.parseAndVerify(token),
                "错误密钥应验证失败");
    }

    @Test
    @DisplayName("过期 Token → 验证失败")
    void testExpiredTokenFails() {
        properties.setExpireSeconds(0); // 立即过期
        JwtParamAuthUtil expiredUtil = new JwtParamAuthUtil(properties);

        Map<String, Object> params = new HashMap<>();
        params.put("orderId", "ORD-001");
        String token = expiredUtil.generateToken("order-service", params);

        assertThrows(Exception.class, () -> expiredUtil.parseAndVerify(token),
                "过期 Token 应验证失败");
    }

    @Test
    @DisplayName("空参数 → 正常生成和验证")
    void testEmptyParams() {
        String token = jwtParamUtil.generateToken("order-service", new HashMap<>());

        var jwt = jwtParamUtil.parseAndVerify(token);
        Map<String, Object> extracted = jwtParamUtil.getParams(jwt);

        assertNotNull(extracted);
        assertTrue(extracted.isEmpty());
    }

    @Test
    @DisplayName("复杂嵌套参数 → 正常生成和验证")
    void testComplexNestedParams() {
        Map<String, Object> params = new HashMap<>();
        params.put("orderId", "ORD-001");

        // 嵌套对象
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("userId", 10001);
        userInfo.put("userName", "张三");
        params.put("userInfo", userInfo);

        // 数组
        params.put("itemIds", java.util.Arrays.asList("item1", "item2", "item3"));

        String token = jwtParamUtil.generateToken("order-service", params);

        var jwt = jwtParamUtil.parseAndVerify(token);
        Map<String, Object> extracted = jwtParamUtil.getParams(jwt);

        assertEquals("ORD-001", extracted.get("orderId"));
        assertNotNull(extracted.get("userInfo"));
        assertNotNull(extracted.get("itemIds"));
    }

    @Test
    @DisplayName("完整 A → B 调用流程模拟")
    void testFullFlowSimulation() {
        System.out.println("========== JWT 参数签名 完整调用流程 ==========");
        System.out.println();

        // ===== A 服务 =====
        System.out.println("【A 服务 - 调用方 order-service】");
        System.out.println("1. 准备业务参数:");
        Map<String, Object> params = new HashMap<>();
        params.put("orderId", "ORD-20260814-001");
        params.put("amount", 99.00);
        params.put("reason", "用户退款");
        System.out.println("   " + JSONUtil.toJsonStr(params));

        // 拦截器自动：提取参数 → 放入 JWT → 清空 Body/Query → 放入 Header
        String token = jwtParamUtil.generateToken("order-service", params);
        System.out.println("2. 拦截器将参数放入 JWT:");
        System.out.println("   Token: " + token.substring(0, 50) + "...");
        System.out.println("3. 发送请求: POST /api/internal/refund");
        System.out.println("   Header: X-Service-Token = <JWT>");
        System.out.println("   Body: (空)");
        System.out.println();

        // ===== 网络传输（模拟篡改检测）=====
        System.out.println("【网络传输】");
        System.out.println("   如果有人篡改 JWT 中的 amount: 99 → 9999");
        System.out.println("   → B 服务验证签名会发现不匹配！");
        System.out.println();

        // ===== B 服务 =====
        System.out.println("【B 服务 - 被调方 payment-service】");
        var jwt = jwtParamUtil.parseAndVerify(token);
        System.out.println("1. 拦截器提取 JWT，验证签名: ✓ 通过");

        Map<String, Object> receivedParams = jwtParamUtil.getParams(jwt);
        System.out.println("2. 从 JWT 提取参数:");
        System.out.println("   " + JSONUtil.toJsonStr(receivedParams));

        String caller = jwtParamUtil.getServiceId(jwt);
        System.out.println("3. 调用方身份: " + caller);

        // 执行业务逻辑
        System.out.println("4. 执行业务: 退款 " + receivedParams.get("amount") + " 元");
        System.out.println();

        // 验证
        assertEquals("ORD-20260814-001", receivedParams.get("orderId"));
        assertEquals(99.00, ((Number) receivedParams.get("amount")).doubleValue(), 0.001);
        assertEquals("order-service", caller);

        System.out.println("==============================================");
    }

    @Test
    @DisplayName("对比：JWT 参数签名 vs Sa-Token Sign 等价性")
    void testComparisonWithSaTokenSign() {
        System.out.println("========== 方案对比 ==========");
        System.out.println();
        System.out.println("Sa-Token Sign 方式:");
        System.out.println("  请求: POST /refund?orderId=ORD-001&amount=99&timestamp=xxx&nonce=xxx&sign=xxx");
        System.out.println("  签名 = hash(所有参数 + secret)");
        System.out.println("  参数在 URL 中，签名也在 URL 中");
        System.out.println();
        System.out.println("JWT 参数签名方式:");
        System.out.println("  请求: POST /refund");
        System.out.println("        Header: X-Service-Token: JWT({params:{orderId,amount}, iss, aud, exp})");
        System.out.println("  签名 = HMAC-SHA256(header.payload, secret)");
        System.out.println("  参数在 JWT Payload 中，签名覆盖参数");
        System.out.println();
        System.out.println("结论: 两者都实现「参数防篡改 + 身份认证」");
        System.out.println("      JWT 更标准（RFC 7519），Sa-Token 更轻量");
        System.out.println("==============================");

        // 验证 JWT 参数签名的核心能力
        Map<String, Object> params = new HashMap<>();
        params.put("orderId", "ORD-001");
        params.put("amount", 99);

        String token = jwtParamUtil.generateToken("order-service", params);
        assertNotNull(token);

        // 验证通过
        var jwt = jwtParamUtil.parseAndVerify(token);
        assertNotNull(jwt);

        // 篡改检测
        String tampered = token.substring(0, token.length() - 3) + "xxx";
        assertThrows(Exception.class, () -> jwtParamUtil.parseAndVerify(tampered));
    }
}
