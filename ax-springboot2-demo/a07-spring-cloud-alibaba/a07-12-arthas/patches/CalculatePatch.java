package com.github.axinger.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Patch 2: calculate 方法热更新 - 修复 Bug（加法 → 乘法）
 *
 * 场景：线上发现 calculate 方法错误地执行了加法，实际业务要求乘法。
 * 通过 redefine 在运行时修复，无需重启服务。
 *
 * 使用方式：
 * 1. mc -d /tmp /tmp/CalculatePatch.java
 * 2. redefine /tmp/com/github/axinger/service/DynamicCodeService.class
 *
 * 验证：调用 /dynamic/calculate?a=6&b=7，热更新后应返回 42 而非 13
 */
public class DynamicCodeService {

    private static final Logger log = LoggerFactory.getLogger(DynamicCodeService.class);

    public String greet(String name) {
        return "Hello, " + name + "!";
    }

    /**
     * 热更新后的 calculate：修复 Bug，加法 → 乘法
     */
    public int calculate(int a, int b) {
        // === 修复：a + b → a * b ===
        int result = a * b;
        log.info("[热更新] calculate: {} * {} = {} (已修复 Bug)", a, b, result);
        return result;
    }

    public java.util.Map<String, Object> processOrder(String orderId, Double amount) {
        java.util.Map<String, Object> result = new java.util.HashMap<>();
        result.put("orderId", orderId);
        result.put("amount", amount);
        result.put("status", "PROCESSED");
        return result;
    }

    public double calculateDiscount(double price) {
        return price;
    }

    public String transform(String input) {
        return input.toUpperCase() + "_" + input.length();
    }
}
