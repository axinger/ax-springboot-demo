package com.axing.payment.service;

/**
 * 支付服务接口
 * 保持纯净，不依赖 Spring 注解
 * <p>
 * 使用者可以实现此接口，提供支付宝、微信等不同支付方式的实现，
 * 并通过 @Bean 覆盖默认实现。
 */
public interface PaymentService {

    /**
     * 创建支付订单
     *
     * @param orderId   订单号
     * @param amount    金额（分）
     * @param subject   订单标题
     * @return 支付结果
     */
    String pay(String orderId, long amount, String subject);

    /**
     * 查询订单状态
     *
     * @param orderId 订单号
     * @return 订单状态
     */
    String query(String orderId);

    /**
     * 退款
     *
     * @param orderId 订单号
     * @return 退款结果
     */
    String refund(String orderId);

}
