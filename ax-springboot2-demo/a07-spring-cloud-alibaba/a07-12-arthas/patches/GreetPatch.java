package com.github.axinger.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Date;
import java.text.SimpleDateFormat;

/**
 * Patch 1: greet 方法热更新 - 添加时间戳和详细日志
 *
 * 使用方式：
 * 1. 将本文件复制到服务器: /tmp/GreetPatch.java
 * 2. Arthas 中执行: mc -d /tmp /tmp/GreetPatch.java
 * 3. Arthas 中执行: redefine /tmp/com/github/axinger/service/DynamicCodeService.class
 *
 * 或者使用 retransform（可恢复）：
 * 1. retransform -c <classloader-hash> /tmp/com/github/axinger/service/DynamicCodeService.class
 * 2. 恢复: retransform --delete <retransform-key>
 *
 * 注意：本文件必须保持与原始类相同的包名和类名，
 * 且所有依赖的类/接口在 classpath 中可见。
 */
public class DynamicCodeService {

    private static final Logger log = LoggerFactory.getLogger(DynamicCodeService.class);

    /**
     * 热更新后的 greet：添加时间戳 + 日志
     */
    public String greet(String name) {
        // === 新增：方法入口日志 ===
        log.info("[热更新] greet 方法被调用, name={}", name);

        // === 修改：添加时间戳 ===
        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        String result = "Hello, " + name + "! 当前时间: " + timestamp;

        // === 新增：方法出口日志 ===
        log.info("[热更新] greet 方法返回: {}", result);
        return result;
    }

    // 以下方法保持不变（redefine 需要完整的类定义）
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

    public String transform(String input) {
        return input.toUpperCase() + "_" + input.length();
    }
}
