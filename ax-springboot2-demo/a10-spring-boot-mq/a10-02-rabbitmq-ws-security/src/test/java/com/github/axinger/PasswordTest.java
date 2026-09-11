package com.github.axinger;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class PasswordTest {

    /**
     * 1. 控制迭代次数（指数级增长）
     * BCrypt 算法在计算哈希时，并不是只计算一次，而是会进行多次迭代。strength 的值决定了具体的迭代次数，公式为
     * 2
     * s
     * t
     * r
     * e
     * n
     * g
     * t
     * h
     * 2
     * strength
     *   。
     * 当 strength = 4 时，迭代次数为
     * 2
     * 4
     * =
     * 16
     * 2
     * 4
     *  =16 次。
     * 当 strength = 10 时，迭代次数为
     * 2
     * 10
     * =
     * 1024
     * 2
     * 10
     *  =1024 次。
     * 当 strength = 12 时，迭代次数为
     * 2
     * 12
     * =
     * 4096
     * 2
     * 12
     *  =4096 次。
     * 2. 影响加密耗时与防暴力破解能力
     * strength 值越大，哈希计算所需的时间就越长。这是一种故意设计的安全机制：
     * 对于合法用户来说，登录时验证密码多花几十毫秒是无感知的。
     * 但对于黑客来说，如果他们试图通过“暴力破解”（不断猜测密码并计算哈希）来攻击，每次尝试都需要耗费大量时间。strength 值越高，黑客破解密码的成本和时间就呈指数级增加，从而有效抵御暴力破解攻击。
     * 3. 参数范围与默认值
     * 取值范围：strength 的合法取值范围是 4 到 31。
     * 默认值：如果不传参（如 new BCryptPasswordEncoder()），Spring Security 默认使用 10。
     * 4. 实际开发中的调优建议
     * 在实际业务中，需要在“安全性”和“服务器性能（用户体验）”之间取得平衡。通常建议的取值如下：
     * 4 - 8：计算极快，仅适用于本地开发或单元测试（就像你刚才写的测试，调低这个值可以大幅缩短测试时间）。
     * 10：Spring Security 的默认值，适合大多数普通业务场景，单次加密耗时通常在几十毫秒左右。
     * 12：适合高安全要求的系统（如金融、支付、涉及敏感数据的系统），单次加密耗时约几百毫秒。
     * > 14：计算极其耗时（可能达到数秒），容易导致登录接口卡顿和高并发下的 CPU 瓶颈，一般不推荐。
     */
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder(10);

    /**
     * $2a$：算法版本标识
     * 10：工作因子（迭代次数）
     * N9qo8uLOickgx2ZMRZoMye：前22个字符是随机盐值
     * IjZAgcfl7p92ldGxad68LJZdL17lhWy：后31个字符是哈希摘要
     */
    @Test
    void testBcryptSaltAndMatch() {
        String rawPassword = "123456";

        // 1. 两次加密同一个密码，结果一定不同（因为盐值不同）
        String hash1 = passwordEncoder.encode(rawPassword);
        String hash2 = passwordEncoder.encode(rawPassword);

        System.out.println("第一次加密结果: " + hash1);
        System.out.println("第二次加密结果: " + hash2);

        assertNotEquals(hash1, hash2, "两次加密的结果不应该相同");

        // 2. 但是用 matches 验证，结果都是 true
        assertTrue(passwordEncoder.matches(rawPassword, hash1), "第一次加密的哈希应该匹配");
        assertTrue(passwordEncoder.matches(rawPassword, hash2), "第二次加密的哈希也应该匹配");

        // 3. 错误的密码一定匹配失败
        assertFalse(passwordEncoder.matches("wrong_password", hash1), "错误密码不应匹配");
    }
}