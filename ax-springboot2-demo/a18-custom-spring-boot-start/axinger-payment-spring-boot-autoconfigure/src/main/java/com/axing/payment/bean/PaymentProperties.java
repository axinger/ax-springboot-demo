package com.axing.payment.bean;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "axinger.payment")
public class PaymentProperties {

    /**
     * 是否启用 Payment 功能，默认 true
     */
    private boolean enabled = true;

    /**
     * 默认支付方式
     */
    private String channel = "mock";

    /**
     * 支付超时时间（秒）
     */
    private int timeout = 30;

}
