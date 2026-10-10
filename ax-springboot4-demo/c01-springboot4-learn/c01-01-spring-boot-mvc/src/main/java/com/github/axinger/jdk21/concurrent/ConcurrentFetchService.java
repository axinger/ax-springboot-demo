package com.github.axinger.jdk21.concurrent;

import com.github.axinger.jdk21.dto.CustomerDto;
import com.github.axinger.jdk21.dto.OrderResult;
import com.github.axinger.jdk21.dto.Tier;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.StructuredTaskScope;

/**
 * 02: 别再搭很深的 CompletableFuture 链
 * <p>
 * 旧写法: thenCompose 套 thenCombine，再套 exceptionally，散在三个方法里。
 * 一个失败时，其他任务还在开开心心跑，占着连接，等一个没人会看的结果。
 * <p>
 * 新写法: StructuredTaskScope，所有东西同生共死。
 * 任意一个失败，或时间用完，所有任务都会被取消。
 */
@Service
public class ConcurrentFetchService {

    /**
     * 新写法: 使用 StructuredTaskScope 并行获取客户和订单信息。
     * 任意一个失败或超时，两个任务都会被取消。
     * <p>
     * Java 21 API: ShutdownOnFailure — 任意一个子任务失败就取消所有。
     */
    public AggregatedResult fetchAll(String customerId, String orderId) throws Exception {
        try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {

            StructuredTaskScope.Subtask<CustomerDto> customerTask =
                    scope.fork(() -> loadCustomer(customerId));
            StructuredTaskScope.Subtask<OrderResult> orderTask =
                    scope.fork(() -> loadOrder(orderId));

            scope.join();
            scope.throwIfFailed(); // 任意一个失败就抛出异常

            return new AggregatedResult(customerTask.get(), orderTask.get());
        }
    }

    /**
     * 模拟加载客户信息（耗时操作）。
     */
    private CustomerDto loadCustomer(String id) throws InterruptedException {
        Thread.sleep(100); // 模拟网络延迟
        return new CustomerDto(id, "Customer-" + id, Tier.PREMIUM);
    }

    /**
     * 模拟加载订单信息（耗时操作）。
     */
    private OrderResult loadOrder(String id) throws InterruptedException {
        Thread.sleep(150); // 模拟网络延迟
        return new OrderResult(id, 9999, "PAID");
    }

    /**
     * 聚合结果 record。
     */
    public record AggregatedResult(CustomerDto customer, OrderResult order) {
    }
}
