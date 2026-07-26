package com.github.axinger.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 支付服务 - 演示业务日志分级输出（INFO/WARN/ERROR）
 *
 * @author xing
 */
@Service
public class PaymentService {

    private static final Logger paymentLog = LoggerFactory.getLogger("PAYMENT_LOG");

    public void processPayment(String payNo, String orderNo, Double amount) {
        paymentLog.info("[PaymentService] 校验支付参数 | payNo={} | orderNo={}", payNo, orderNo);

        if (amount == null || amount <= 0) {
            paymentLog.error("[PaymentService] 支付金额无效 | payNo={} | amount={}", payNo, amount);
            throw new IllegalArgumentException("支付金额必须大于0");
        }

        // 模拟大额支付警告
        if (amount > 50000) {
            paymentLog.warn("[PaymentService] 大额支付预警 | payNo={} | amount={}", payNo, amount);
        }

        paymentLog.info("[PaymentService] 调用支付渠道 | payNo={} | amount={}", payNo, amount);
        paymentLog.info("[PaymentService] 支付成功 | payNo={} | orderNo={}", payNo, orderNo);
        paymentLog.info("[PaymentService] 支付处理完成 | payNo={}", payNo);
    }
}
