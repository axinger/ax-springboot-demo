package com.github.axinger.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 订单服务 - 用于演示 Arthas trace 多层调用链、watch 返回值/异常、tt 时光隧道
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    @Autowired
    private UserService userService;

    /**
     * 模拟订单数据存储
     */
    private static final Map<String, Map<String, Object>> ORDER_DB = new ConcurrentHashMap<>();

    /**
     * 创建订单 - 多层调用，适合 trace 命令观察调用链和耗时
     */
    public Map<String, Object> createOrder(Long userId, String product, Integer quantity, BigDecimal price) {
        // 第一层调用：查询用户
        String userName = userService.getUserById(userId);

        // 模拟业务计算
        BigDecimal total = price.multiply(BigDecimal.valueOf(quantity));

        String orderId = "ORD-" + System.currentTimeMillis();
        Map<String, Object> order = new HashMap<>();
        order.put("orderId", orderId);
        order.put("userId", userId);
        order.put("userName", userName);
        order.put("product", product);
        order.put("quantity", quantity);
        order.put("total", total);
        order.put("createTime", new Date());

        ORDER_DB.put(orderId, order);

        log.info("创建订单成功，orderId={}, user={}, total={}", orderId, userName, total);
        return order;
    }

    /**
     * 查询订单
     */
    public Map<String, Object> getOrder(String orderId) {
        Map<String, Object> order = ORDER_DB.get(orderId);
        if (order == null) {
            throw new RuntimeException("订单不存在: " + orderId);
        }
        return order;
    }

    /**
     * 获取所有订单
     */
    public List<Map<String, Object>> listOrders() {
        return new ArrayList<>(ORDER_DB.values());
    }

    /**
     * 模拟慢查询 - 用于 Arthas trace 性能分析
     */
    public List<Map<String, Object>> slowQuery() {
        try {
            // 模拟慢 SQL / 慢接口
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return listOrders();
    }
}
