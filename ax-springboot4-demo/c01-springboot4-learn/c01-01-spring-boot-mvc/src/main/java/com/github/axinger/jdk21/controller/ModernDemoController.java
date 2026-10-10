package com.github.axinger.jdk21.controller;

import com.github.axinger.jdk21.concurrent.ConcurrentFetchService;
import com.github.axinger.jdk21.context.RequestContext;
import com.github.axinger.jdk21.deadline.Deadline;
import com.github.axinger.jdk21.dto.CustomerDto;
import com.github.axinger.jdk21.dto.OrderResult;
import com.github.axinger.jdk21.dto.Tier;
import com.github.axinger.jdk21.error.BusinessException;
import com.github.axinger.jdk21.gateway.ThingGateway;
import com.github.axinger.jdk21.logging.SafeLogger;
import com.github.axinger.jdk21.transaction.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.Duration;

/**
 * 现代化 REST API 演示 Controller。
 * <p>
 * 整合文章中 10 条建议的演示端点:
 * <ul>
 *   <li>GET /modern/customers/{id}  → 01 Gateway + 04 ScopedValue</li>
 *   <li>GET /modern/orders/{id}     → 06 事务边界</li>
 *   <li>GET /modern/aggregate       → 02 StructuredTaskScope</li>
 *   <li>GET /modern/deadline        → 07 截止时间预算</li>
 *   <li>GET /modern/safe-log        → 08 安全日志</li>
 *   <li>GET /modern/problem         → 05 ProblemDetail</li>
 *   <li>GET /modern/error-demo      → 10 框架异常处理</li>
 * </ul>
 */
@RestController
@RequestMapping("/modern")
public class ModernDemoController {

    private final ThingGateway thingGateway;
    private final ConcurrentFetchService concurrentFetchService;
    private final OrderService orderService;

    public ModernDemoController(ThingGateway thingGateway,
                                ConcurrentFetchService concurrentFetchService,
                                OrderService orderService) {
        this.thingGateway = thingGateway;
        this.concurrentFetchService = concurrentFetchService;
        this.orderService = orderService;
    }

    /**
     * 01: Gateway 模式 — Controller 只跟接口打交道，不知道 HTTP。
     * 04: ScopedValue — 请求上下文自动传播。
     */
    @GetMapping("/customers/{id}")
    public CustomerDto getCustomer(@PathVariable String id) {
        // 从 ScopedValue 读取当前请求上下文
        String tenant = RequestContext.TENANT.orElse("unknown");
        String requestId = RequestContext.REQUEST_ID.orElse("unknown");

        SafeLogger.logCustomerAction(id, "getCustomer", true);

        // 实际项目里通过 gateway 调用外部服务
        // return thingGateway.byId(id);

        // 演示直接返回
        return new CustomerDto(id, "Customer-" + id, Tier.PREMIUM);
    }

    /**
     * 06: 事务边界 — 外部服务调用在事务外执行。
     */
    @GetMapping("/orders/{id}")
    public OrderResult getOrder(@PathVariable String id) {
        return orderService.checkout(id, 9999);
    }

    /**
     * 02: StructuredTaskScope — 并行获取，同生共死。
     */
    @GetMapping("/aggregate")
    public ConcurrentFetchService.AggregatedResult aggregate() throws Exception {
        return concurrentFetchService.fetchAll("cust-1", "order-1");
    }

    /**
     * 07: 截止时间预算 — 给整个请求一个超时，自动传播到每一步。
     */
    @GetMapping("/deadline")
    public String deadline() throws Exception {
        return Deadline.within(Duration.ofSeconds(5), () -> {
            // 模拟多步操作，每步自动感知剩余时间
            long remaining = Deadline.remaining().toMillis();
            return String.format("Request completed with %dms remaining", remaining);
        });
    }

    /**
     * 08: 安全日志 — 只记录必要信息，不泄漏敏感数据。
     */
    @GetMapping("/safe-log")
    public String safeLog() {
        SafeLogger.logChargeFailure("order-123", 9999, "DECLINED", new RuntimeException("insufficient funds"));
        SafeLogger.logDownstreamFailure("payment-service", 500, 3500, new RuntimeException("timeout"));
        return "Check logs — no sensitive data leaked";
    }

    /**
     * 05: ProblemDetail — 统一错误格式 (RFC 7807)。
     */
    @GetMapping("/problem")
    public ProblemDetail problem() {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "Email already registered");
        pd.setType(URI.create("https://api.example.com/problems/duplicate-email"));
        pd.setProperty("requestId", RequestContext.REQUEST_ID.orElse("unknown"));
        return pd;
    }

    /**
     * 05 + 10: 抛出业务异常，由 GlobalExceptionHandler 统一处理为 ProblemDetail。
     */
    @GetMapping("/error-demo")
    public ProblemDetail errorDemo() {
        throw new BusinessException(
                HttpStatus.NOT_FOUND,
                "customer-not-found",
                "Customer with the given ID does not exist"
        );
    }
}
