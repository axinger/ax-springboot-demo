package com.axing.payment.service.impl;

import com.axing.payment.bean.PaymentProperties;
import com.axing.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * PaymentService 默认实现（模拟支付）
 * 保持纯净，不依赖 Spring 注解
 * <p>
 * 使用者可自定义实现类（如 AlipayPaymentServiceImpl、WechatPaymentServiceImpl）覆盖此默认实现。
 */
@Slf4j
@RequiredArgsConstructor
public class MockPaymentServiceImpl implements PaymentService {

    private final PaymentProperties paymentProperties;

    @Override
    public String pay(String orderId, long amount, String subject) {
        log.info("[模拟支付] 创建订单 -> orderId={}, amount={}, subject={}, timeout={}s",
                orderId, amount, subject, paymentProperties.getTimeout());
        return String.format("模拟支付成功[orderId=%s, amount=%d]", orderId, amount);
    }

    @Override
    public String query(String orderId) {
        log.info("[模拟支付] 查询订单 -> orderId={}", orderId);
        return String.format("订单[%s]支付状态: 已支付", orderId);
    }

    @Override
    public String refund(String orderId) {
        log.info("[模拟支付] 退款 -> orderId={}", orderId);
        return String.format("订单[%s]退款成功", orderId);
    }

}
