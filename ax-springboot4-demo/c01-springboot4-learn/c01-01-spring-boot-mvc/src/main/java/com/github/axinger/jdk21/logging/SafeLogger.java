package com.github.axinger.jdk21.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 08: 出错时别记录敏感数据
 * <p>
 * 压力之下，本能是记录一切:
 * <pre>
 * log.error("failed for {}", request); // request 里包含卡号、邮箱、token！
 * </pre>
 * <p>
 * 新写法: 结构化日志，只记录调试需要的一切，不会后悔的一切。
 * 卡号、CVV、持卡人姓名、认证 token 永远不进入日志。
 */
public final class SafeLogger {

    private static final Logger log = LoggerFactory.getLogger(SafeLogger.class);

    private SafeLogger() {
    }

    /**
     * 安全地记录支付失败日志。
     * 只记录订单 ID、金额、网关代码，绝不记录卡号等敏感信息。
     *
     * @param orderId     订单 ID
     * @param amountMinor 金额（最小单位）
     * @param gatewayCode 网关返回码
     * @param ex          异常
     */
    public static void logChargeFailure(String orderId, int amountMinor, String gatewayCode, Throwable ex) {
        log.atError()
                .addKeyValue("orderId", orderId)
                .addKeyValue("amountMinor", amountMinor)
                .addKeyValue("gatewayCode", gatewayCode)
                .setCause(ex)
                .log("charge failed");
    }

    /**
     * 安全地记录客户操作日志。
     * 不记录客户姓名、邮箱等 PII，只记录 ID 和操作类型。
     *
     * @param customerId  客户 ID（非 PII）
     * @param action      操作类型
     * @param success     是否成功
     */
    public static void logCustomerAction(String customerId, String action, boolean success) {
        log.atInfo()
                .addKeyValue("customerId", customerId)
                .addKeyValue("action", action)
                .addKeyValue("success", success)
                .log("customer action");
    }

    /**
     * 安全地记录外部服务调用失败。
     * 不记录请求体（可能含敏感数据），只记录服务名、状态码、耗时。
     *
     * @param serviceName 服务名
     * @param statusCode  HTTP 状态码
     * @param durationMs  调用耗时（毫秒）
     * @param ex          异常
     */
    public static void logDownstreamFailure(String serviceName, int statusCode, long durationMs, Throwable ex) {
        log.atError()
                .addKeyValue("service", serviceName)
                .addKeyValue("statusCode", statusCode)
                .addKeyValue("durationMs", durationMs)
                .setCause(ex)
                .log("downstream call failed");
    }
}
