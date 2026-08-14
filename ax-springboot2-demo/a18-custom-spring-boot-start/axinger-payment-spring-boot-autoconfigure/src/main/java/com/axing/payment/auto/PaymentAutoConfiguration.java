package com.axing.payment.auto;


import com.axing.payment.bean.PaymentProperties;
import com.axing.payment.service.PaymentService;
import com.axing.payment.service.impl.MockPaymentServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@EnableConfigurationProperties(PaymentProperties.class)
@ConditionalOnProperty(prefix = "axinger.payment", name = "enabled", havingValue = "true", matchIfMissing = true)
public class PaymentAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(PaymentService.class)
    public PaymentService paymentService(PaymentProperties paymentProperties) {
        PaymentService paymentService = new MockPaymentServiceImpl(paymentProperties);
        log.info("加载默认 PaymentService={}（如需接入真实支付，请自定义实现并注册为 Bean）", paymentService);
        return paymentService;
    }

}
