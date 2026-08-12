package com.github.axinger.api.payment.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

@Data
@Component
@RefreshScope
@ConfigurationProperties(prefix = "call-api")
public class PaymentApiProperties {

    private UrlItem payment;
    private UrlItem paymentServerName;
    private UrlItem paymentGateway;
    private UrlItem paymentNacos;

    @Data
    public static class UrlItem {
        private String url;
    }

}
