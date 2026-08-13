package com.github.axinger;

import cn.hutool.core.codec.Base32;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.crypto.digest.otp.TOTP;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TOTP（Time-based One-Time Password，基于时间的一次性密码）测试
 *
 * <p>核心思想：把当前时间变成一个会跳动的"时间片"数字，与密钥混合后，
 * 通过 HMAC 哈希算法生成一个只有 N 位的验证码。
 * 默认时间片为 30 秒，即每 30 秒密码自动变化一次。</p>
 *
 * <p>TOTP 算法流程：</p>
 * <ol>
 *   <li>获取当前时间戳，除以时间片（默认 30s），得到时间计数器 T</li>
 *   <li>将密钥 Key 与时间计数器 T 通过 HMAC-SHA1 运算得到哈希值</li>
 *   <li>对哈希值进行"动态截断"，提取出指定位数（默认 6 位）的数字</li>
 *   <li>拼接最终验证码（通常前面补零）</li>
 * </ol>
 *
 * <p>Hutool 的 {@link TOTP} 封装了上述流程，位于 {@code cn.hutool.crypto.digest.otp} 包。
 * 注意 Hutool 5.8.42 的 {@code validate} 方法签名为：</p>
 * <pre>{@code public boolean validate(Instant time, int windowSize, int code)}</pre>
 * <p>其中 {@code windowSize} 表示前后各容忍多少个时间片，{@code code} 是要验证的验证码。</p>
 *
 * @see <a href="https://datatracker.ietf.org/doc/html/rfc6238">RFC 6238 - TOTP</a>
 * @see <a href="https://hutool.cn/docs/#/crypto/TOTP%E4%B8%8EHOTP%E5%B7%A5%E5%85%B7">Hutool TOTP 文档</a>
 */
class TOTPTest {

    /** 默认验证码位数：6 位 */
    private static final int DEFAULT_DIGITS = 6;

    /**
     * 将指定位数的验证码格式化为字符串（前面补零）
     *
     * <p>Hutool 的 {@link TOTP#generate(Instant)} 返回的是 int，
     * 需要手动格式化为指定位数的字符串，例如 1234 → "001234"。</p>
     */
    private String formatCode(int code, int digits) {
        return String.format("%0" + digits + "d", code);
    }

    /**
     * 测试基本的 TOTP 生成与验证
     *
     * <p>步骤：</p>
     * <ol>
     *   <li>生成一个随机密钥（Base32 编码，160 位 / 20 字节）</li>
     *   <li>用当前时间生成 TOTP 验证码</li>
     *   <li>在同一时间片内验证该验证码应通过</li>
     * </ol>
     */
    @Test
    @DisplayName("基本 TOTP 生成与验证")
    void testGenerateAndVerify() {
        // 1. 生成随机密钥（推荐 20 字节 = 160 位，兼容 Google Authenticator）
        byte[] key = RandomUtil.randomBytes(20);
        String base32Key = Base32.encode(key);
        System.out.println("密钥 (Base32): " + base32Key);

        // 2. 创建 TOTP 实例（默认：30s 时间片，6 位数字，HMAC-SHA1）
        TOTP totp = new TOTP(key);

        // 3. 生成当前时间的验证码（返回 int，需格式化）
        Instant now = Instant.now();
        int codeInt = totp.generate(now);
        String code = formatCode(codeInt, DEFAULT_DIGITS);
        System.out.println("当前时间: " + now);
        System.out.println("TOTP 验证码 (int): " + codeInt);
        System.out.println("TOTP 验证码 (格式化): " + code);

        // 验证码必须是 6 位数字
        assertNotNull(code);
        assertEquals(6, code.length());
        assertTrue(code.matches("\\d{6}"));

        // 4. 在同一时间片内验证，应返回 true
        //    validate(Instant time, int windowSize, int code)
        //    windowSize=0 表示严格匹配当前时间片
        boolean valid = totp.validate(now, 0, codeInt);
        assertTrue(valid, "同一时间片内的验证码应当验证通过");
    }

    /**
     * 测试 TOTP 的时间片特性：同一时间片内验证码相同，跨时间片后不同
     */
    @Test
    @DisplayName("TOTP 时间片特性验证")
    void testTimeStepBehavior() {
        byte[] key = RandomUtil.randomBytes(20);
        // 自定义时间片为 30 秒（默认值）
        TOTP totp = new TOTP(Duration.ofSeconds(30), key);

        Instant now = Instant.now();

        // 同一时间片内生成两次，验证码应相同
        int code1 = totp.generate(now);
        int code2 = totp.generate(now);
        System.out.println("code1 = " + formatCode(code1, DEFAULT_DIGITS)
                + ", code2 = " + formatCode(code2, DEFAULT_DIGITS));
        assertEquals(code1, code2, "同一时间片内生成的验证码应一致");

        // 模拟跨时间片（31 秒后），验证码大概率不同
        Instant nextStep = now.plusSeconds(31);
        int code3 = totp.generate(nextStep);
        System.out.println("nextStep code = " + formatCode(code3, DEFAULT_DIGITS));
        // 注意：理论上存在相同概率（1/10^6），但实际几乎不可能
        assertNotEquals(code1, code3, "跨时间片后验证码通常应不同");
    }

    /**
     * 测试验证失败的场景：
     * - 错误的验证码
     * - 超出时间片范围（windowSize 控制容差）
     */
    @Test
    @DisplayName("TOTP 验证失败场景")
    void testVerifyFailure() {
        byte[] key = RandomUtil.randomBytes(20);
        TOTP totp = new TOTP(key);
        Instant now = Instant.now();

        // 错误的验证码应验证失败（windowSize=0 严格匹配当前时间片）
        boolean wrongCode = totp.validate(now, 0, 0);
        assertFalse(wrongCode, "错误的验证码应当验证失败");

        // 超出容差范围的时间应验证失败
        Instant tooOld = now.minusSeconds(120);
        int oldCode = totp.generate(tooOld);
        // windowSize=0 严格匹配当前时间片，旧时间片的验证码应失败
        boolean expired = totp.validate(now, 0, oldCode);
        assertFalse(expired, "超出容差的过期验证码应当验证失败");
    }

    /**
     * 测试容差窗口（windowSize）的作用
     *
     * <p>在实际应用中，考虑到客户端和服务端的时间可能不同步，
     * 通常允许前后各 1 个时间片的容差（windowSize=1）。</p>
     */
    @Test
    @DisplayName("容差窗口 windowSize 验证")
    void testWindowSize() {
        byte[] key = RandomUtil.randomBytes(20);
        TOTP totp = new TOTP(Duration.ofSeconds(30), key);

        Instant now = Instant.now();
        int currentCode = totp.generate(now);

        // 前一时间片的验证码
        Instant prevStep = now.minusSeconds(30);
        int prevCode = totp.generate(prevStep);

        // windowSize=0：严格匹配，前一时间片的验证码应失败
        assertFalse(totp.validate(now, 0, prevCode),
                "windowSize=0 时，前一时间片验证码应失败");

        // windowSize=1：允许前后各 1 个时间片容差，前一时间片的验证码应通过
        assertTrue(totp.validate(now, 1, prevCode),
                "windowSize=1 时，前一时间片验证码应通过");

        // 当前验证码在 windowSize=1 时当然也应通过
        assertTrue(totp.validate(now, 1, currentCode),
                "windowSize=1 时，当前时间片验证码应通过");
    }

    /**
     * 测试自定义参数：8 位数字 + 60 秒时间片
     *
     * <p>适用于更高安全要求的场景，如银行交易验证。</p>
     */
    @Test
    @DisplayName("自定义参数 TOTP（8位、60s）")
    void testCustomParameters() {
        byte[] key = RandomUtil.randomBytes(32);
        int customDigits = 8;
        Duration timeStep = Duration.ofSeconds(60);
        TOTP totp = new TOTP(timeStep, customDigits, key);

        Instant now = Instant.now();
        int codeInt = totp.generate(now);
        String code = formatCode(codeInt, customDigits);
        System.out.println("自定义 8 位 TOTP: " + code);

        assertEquals(8, code.length(), "应生成 8 位验证码");
        assertTrue(code.matches("\\d{8}"));
        assertTrue(totp.validate(now, 0, codeInt));
    }

    /**
     * 模拟 Google Authenticator 的典型使用流程
     *
     * <p>Google Authenticator 参数：</p>
     * <ul>
     *   <li>算法：HMAC-SHA1</li>
     *   <li>时间片：30 秒</li>
     *   <li>位数：6 位</li>
     *   <li>密钥编码：Base32</li>
     * </ul>
     */
    @Test
    @DisplayName("模拟 Google Authenticator 流程")
    void testGoogleAuthenticatorFlow() {
        // 服务端生成密钥并与用户绑定
        byte[] key = RandomUtil.randomBytes(20);
        String base32Key = Base32.encode(key);
        System.out.println("=== 服务端生成密钥 ===");
        System.out.println("密钥 (Base32): " + base32Key);
        System.out.println("OTP Auth URL: otpauth://totp/Example:user@example.com?secret="
                + base32Key + "&issuer=Example&algorithm=SHA1&digits=6&period=30");

        // 服务端和客户端使用相同密钥
        TOTP serverTotp = new TOTP(key);
        TOTP clientTotp = new TOTP(key);

        // 客户端生成验证码展示给用户
        Instant now = Instant.now();
        int clientCodeInt = clientTotp.generate(now);
        String clientCode = formatCode(clientCodeInt, DEFAULT_DIGITS);
        System.out.println("\n=== 客户端生成验证码 ===");
        System.out.println("验证码: " + clientCode);

        // 用户输入验证码，服务端验证（允许 ±1 时间片容差）
        boolean success = serverTotp.validate(now, 1, clientCodeInt);
        System.out.println("\n=== 服务端验证 ===");
        System.out.println("验证结果: " + (success ? "通过 ✓" : "失败 ✗"));
        assertTrue(success);
    }

    /**
     * 测试 Google 密钥生成工具方法
     *
     * <p>Hutool 提供了 {@link TOTP#generateGoogleSecretKey(String, int)} 静态方法，
     * 用于生成符合 Google Authenticator 格式的密钥。</p>
     */
    @Test
    @DisplayName("Google 密钥生成工具")
    void testGoogleSecretKeyGeneration() {
        // 生成 160 位（20 字节）的 Base32 编码密钥
        String secretKey = TOTP.generateGoogleSecretKey("axinger-demo", 160);
        System.out.println("Google Secret Key (160bit): " + secretKey);
        assertNotNull(secretKey);
        assertFalse(secretKey.isEmpty());

        // 生成 320 位（40 字节）的密钥
        String secretKey320 = TOTP.generateGoogleSecretKey("axinger-demo", 320);
        System.out.println("Google Secret Key (320bit): " + secretKey320);
        assertTrue(secretKey320.length() > secretKey.length(),
                "320 位密钥应比 160 位密钥更长");
    }

    /**
     * 打印 TOTP 实例的参数信息
     */
    @Test
    @DisplayName("TOTP 参数信息")
    void testTOTPParameters() {
        byte[] key = RandomUtil.randomBytes(20);
        TOTP totp = new TOTP(key);

        System.out.println("========== TOTP 参数 ==========");
        System.out.println("时间片 (Time Step): " + totp.getTimeStep().toMillis() + " ms");
        System.out.println("默认时间片:          " + TOTP.DEFAULT_TIME_STEP.toMillis() + " ms");
        System.out.println("================================");
    }
}