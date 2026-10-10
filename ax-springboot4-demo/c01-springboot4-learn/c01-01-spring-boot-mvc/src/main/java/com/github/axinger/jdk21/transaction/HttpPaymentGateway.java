package com.github.axinger.jdk21.transaction;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 06: 支付网关的 HTTP 实现。
 * 注意: 这个类本身不参与事务，只在 Service 的无事务方法中被调用。
 */
@Component
public class HttpPaymentGateway implements PaymentGateway {

    private final RestClient client;

    public HttpPaymentGateway(RestClient.Builder builder) {
        this.client = builder
                .baseUrl("http://localhost:20101")
                .build();
    }

    @Override
    public PaymentResult charge(String orderId, int amountMinor) {
        // 模拟支付调用
        return new PaymentResult("txn-" + orderId, "SUCCESS");
    }
}
