package com.github.axinger.payment;

import com.axing.payment.service.PaymentService;
import lombok.extern.slf4j.Slf4j;

/**
 * 微信支付实现
 * 演示使用者自定义 PaymentService 实现，覆盖 Starter 默认的 Mock 实现
 */
@Slf4j
public class WechatPaymentServiceImpl implements PaymentService {

    @Override
    public String pay(String orderId, long amount, String subject) {
        log.info("[微信支付] 创建订单 -> orderId={}, amount={}, subject={}", orderId, amount, subject);
        // 实际会调用微信支付 SDK
        return String.format("微信支付成功[orderId=%s, amount=%d, subject=%s]", orderId, amount, subject);
    }

    @Override
    public String query(String orderId) {
        log.info("[微信支付] 查询订单 -> orderId={}", orderId);
        return String.format("微信订单[%s]状态: 已支付", orderId);
    }

    @Override
    public String refund(String orderId) {
        log.info("[微信支付] 退款 -> orderId={}", orderId);
        return String.format("微信订单[%s]退款成功", orderId);
    }

}
