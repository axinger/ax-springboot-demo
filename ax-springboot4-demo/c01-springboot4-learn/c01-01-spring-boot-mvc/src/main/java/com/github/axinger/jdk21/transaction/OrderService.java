package com.github.axinger.jdk21.transaction;

import com.github.axinger.jdk21.dto.OrderResult;
import com.github.axinger.jdk21.logging.SafeLogger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 06: 别在数据库事务里调用其他服务
 * <p>
 * 旧写法: 在 @Transactional 里发 HTTP 调用，为整个网络往返持有数据库连接和行锁。
 * 300ms 的支付调用 = 300ms 的连接干坐着。虚拟线程 + 20 连接池，几乎立刻就会耗尽。
 * <p>
 * 新写法: 碰数据库，放手，做慢事，再碰一次。
 * TX1 10ms → 连接释放 → 支付 API 350ms → TX2 10ms。连接池健康。
 */
@Service
public class OrderService {

    private final PaymentGateway paymentGateway;

    public OrderService(PaymentGateway paymentGateway) {
        this.paymentGateway = paymentGateway;
    }

    /**
     * 新写法: 拆分事务边界，外部服务调用在事务外执行。
     */
    public OrderResult checkout(String orderId, int amountMinor) {
        // 事务1: 快速保存待支付订单（几毫秒）
        OrderResult order = savePendingOrder(orderId, amountMinor);

        // 无事务: 执行慢速的外部支付调用（不持有数据库连接）
        PaymentGateway.PaymentResult result = paymentGateway.charge(orderId, amountMinor);

        // 事务2: 快速更新订单状态（几毫秒）
        return markPaid(orderId, result);
    }

    @Transactional
    public OrderResult savePendingOrder(String orderId, int amountMinor) {
        // 模拟: INSERT INTO orders ...
        SafeLogger.logCustomerAction(orderId, "savePendingOrder", true);
        return new OrderResult(orderId, amountMinor, "PENDING");
    }

    @Transactional
    public OrderResult markPaid(String orderId, PaymentGateway.PaymentResult result) {
        // 模拟: UPDATE orders SET status='PAID' WHERE id=...
        SafeLogger.logChargeFailure(orderId, 0, result.status(), null);
        return new OrderResult(orderId, 0, "PAID");
    }
}
