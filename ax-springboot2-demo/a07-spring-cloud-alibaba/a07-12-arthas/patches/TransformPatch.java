package com.github.axinger.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Patch 4: transform 方法热更新 - 修复空指针异常
 *
 * 场景：线上发现传入 null 时 transform 方法抛出 NullPointerException。
 * 通过 redefine 添加空值检查，无需重启。
 *
 * 使用方式：
 * 1. mc -d /tmp /tmp/TransformPatch.java
 * 2. redefine /tmp/com/github/axinger/service/DynamicCodeService.class
 *
 * 验证：调用 /dynamic/transform（不传 input），热更新后应返回友好提示而非报错
 */
public class DynamicCodeService {

    private static final Logger log = LoggerFactory.getLogger(DynamicCodeService.class);

    public String greet(String name) {
        return "Hello, " + name + "!";
    }

    public int calculate(int a, int b) {
        return a + b;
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

    /**
     * 热更新后的 transform：添加空值检查
     */
    public String transform(String input) {
        // === 新增：空值检查 ===
        if (input == null || input.isEmpty()) {
            log.warn("[热更新] transform 收到空输入，返回默认值");
            return "DEFAULT_0";
        }
        return input.toUpperCase() + "_" + input.length();
    }
}
