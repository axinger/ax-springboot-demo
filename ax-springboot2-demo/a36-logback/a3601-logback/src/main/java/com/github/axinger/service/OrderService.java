package com.github.axinger.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 订单服务 - 演示业务日志分级输出（INFO/WARN/ERROR）
 *
 * @author xing
 */
@Service
public class OrderService {

    private static final Logger orderLog = LoggerFactory.getLogger("ORDER_LOG");

    public void processOrder(String orderNo, String productName, Double amount) {
        orderLog.info("[OrderService] 校验订单参数 | orderNo={}", orderNo);

        if (amount == null || amount <= 0) {
            orderLog.error("[OrderService] 订单金额无效 | orderNo={} | amount={}", orderNo, amount);
            throw new IllegalArgumentException("订单金额必须大于0");
        }

        orderLog.info("[OrderService] 扣减库存 | orderNo={} | productName={}", orderNo, productName);

        // 模拟库存不足警告
        if (amount > 10000) {
            orderLog.warn("[OrderService] 大额订单预警 | orderNo={} | amount={}", orderNo, amount);
        }

        orderLog.info("[OrderService] 生成订单记录 | orderNo={} | amount={}", orderNo, amount);
        orderLog.info("[OrderService] 订单处理完成 | orderNo={}", orderNo);
    }
}
