package com.github.axinger.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Patch 3: calculateDiscount 方法热更新 - 动态调整折扣策略
 *
 * 场景：线上需要临时调整折扣比例，无需发版。
 *
 * 使用方式：
 * 1. mc -d /tmp /tmp/DiscountPatch.java
 * 2. redefine /tmp/com/github/axinger/service/DynamicCodeService.class
 *
 * 验证：调用 /dynamic/discount?price=100，热更新后应返回 80.0（8折）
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

    /**
     * 热更新后的 calculateDiscount：添加 8 折逻辑
     */
    public double calculateDiscount(double price) {
        // === 新增：8 折优惠 ===
        double discountRate = 0.8;
        double finalPrice = price * discountRate;
        log.info("[热更新] 折扣计算: 原价={}, 折扣={}, 最终价格={}", price, discountRate, finalPrice);
        return finalPrice;
    }

    public String transform(String input) {
        return input.toUpperCase() + "_" + input.length();
    }
}
