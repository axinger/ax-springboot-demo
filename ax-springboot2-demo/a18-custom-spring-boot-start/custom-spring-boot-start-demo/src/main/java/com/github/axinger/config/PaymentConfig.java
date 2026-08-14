package com.github.axinger.config;

import com.axing.payment.bean.PaymentProperties;
import com.axing.payment.service.PaymentService;
import com.axing.payment.service.impl.MockPaymentServiceImpl;
import com.github.axinger.payment.AlipayPaymentServiceImpl;
import com.github.axinger.payment.WechatPaymentServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 演示：使用者通过自定义 Bean 覆盖 Starter 默认的 PaymentService 实现
 * <p>
 * 通过 axinger.payment.channel 配置项选择支付方式：
 * - alipay  → 使用支付宝
 * - wechat  → 使用微信支付
 * - 其他    → 使用默认 Mock 实现
 * <p>
 * 由于 PaymentAutoConfiguration 使用了 @ConditionalOnMissingBean(PaymentService.class)，
 * 当此处定义了自己的 PaymentService Bean 后，默认的 Mock 实现将不会生效。
 */
@Slf4j
@Configuration
@EnableConfigurationProperties(PaymentProperties.class)
public class PaymentConfig {

    /**
     * 根据配置动态选择支付方式
     */
    @Bean
    @ConditionalOnMissingBean(PaymentService.class)
    public PaymentService paymentService(PaymentProperties paymentProperties) {
        String channel = paymentProperties.getChannel();
        log.info("自定义支付方式 -> channel={}", channel);

        switch (channel) {
            case "alipay":
                return new AlipayPaymentServiceImpl();
            case "wechat":
                return new WechatPaymentServiceImpl();
            default:
                log.warn("未识别的支付方式[{}]，使用默认 Mock 实现", channel);
                return new MockPaymentServiceImpl(paymentProperties);
        }
    }

}
