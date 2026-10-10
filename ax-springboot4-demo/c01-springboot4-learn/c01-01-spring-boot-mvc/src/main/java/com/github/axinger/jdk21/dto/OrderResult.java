package com.github.axinger.jdk21.dto;

/**
 * 03: 用 record 表达不可变的订单结果。
 *
 * @param orderId     订单 ID
 * @param totalAmount 总金额
 * @param status      订单状态
 */
public record OrderResult(String orderId, int totalAmount, String status) {
}
