package com.github.axinger.jdk21.transaction;

/**
 * 06: 别在数据库事务里调用其他服务
 * <p>
 * 支付网关的接口定义。实际实现会通过 HTTP 调用外部支付服务。
 */
public interface PaymentGateway {

    /**
     * 执行扣款。
     *
     * @param orderId     订单 ID
     * @param amountMinor 金额（最小单位）
     * @return 支付结果
     */
    PaymentResult charge(String orderId, int amountMinor);

    record PaymentResult(String transactionId, String status) {
    }
}
