package com.github.axinger.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Date;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Map;

/**
 * 全量热更新补丁 - 一次性修改所有方法
 *
 * 使用方式：
 * 1. 将本文件复制到服务器: /tmp/AllInOnePatch.java
 * 2. Arthas 中执行: mc -d /tmp /tmp/AllInOnePatch.java
 * 3. Arthas 中执行: redefine /tmp/com/github/axinger/service/DynamicCodeService.class
 *
 * 验证：调用 /dynamic/all，观察所有方法的变化
 *
 * 注意：redefine 要求完整的类定义，所以本文件包含所有原始方法。
 * 使用 retransform 可以只修改单个方法（见 README）。
 */
public class DynamicCodeService {

    private static final Logger log = LoggerFactory.getLogger(DynamicCodeService.class);

    /**
     * greet: 添加时间戳 + 日志
     */
    public String greet(String name) {
        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        log.info("[热更新] greet 调用, name={}, time={}", name, timestamp);
        return "Hello, " + name + "! 当前时间: " + timestamp;
    }

    /**
     * calculate: 修复 Bug（加法 → 乘法）
     */
    public int calculate(int a, int b) {
        int result = a * b;
        log.info("[热更新] calculate: {} * {} = {}", a, b, result);
        return result;
    }

    /**
     * processOrder: 添加详细日志
     */
    public Map<String, Object> processOrder(String orderId, Double amount) {
        log.info("[热更新] 开始处理订单, orderId={}, amount={}", orderId, amount);
        Map<String, Object> result = new HashMap<>();
        result.put("orderId", orderId);
        result.put("amount", amount);
        result.put("status", "PROCESSED");
        result.put("processedAt", new Date().toString());
        log.info("[热更新] 订单处理完成, result={}", result);
        return result;
    }

    /**
     * calculateDiscount: 添加 8 折逻辑
     */
    public double calculateDiscount(double price) {
        double discountRate = 0.8;
        double finalPrice = price * discountRate;
        log.info("[热更新] 折扣: 原价={}, 折扣率={}, 最终价={}", price, discountRate, finalPrice);
        return finalPrice;
    }

    /**
     * transform: 添加空值检查
     */
    public String transform(String input) {
        if (input == null || input.isEmpty()) {
            log.warn("[热更新] transform 收到空输入");
            return "DEFAULT_0";
        }
        return input.toUpperCase() + "_" + input.length();
    }
}
