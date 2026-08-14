package com.github.axinger;

import com.axing.msg.service.MsgService;
import com.axing.payment.service.PaymentService;
import com.axing.starter.service.HelloService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class A18CustomStartApplicationTest {

    // Hello 功能已启用，且被 HelloService2 覆盖
    @Autowired
    private HelloService helloService;

    // Msg 功能已关闭，Spring 容器中不应该有这个 Bean
    @Autowired(required = false)
    private MsgService msgService;

    // Payment 功能已启用，且被 PaymentConfig 覆盖为支付宝实现
    @Autowired
    private PaymentService paymentService;

    @Test
    void helloServiceLoads() {
        assertThat(helloService).isNotNull();

        Map<String, Object> map = helloService.sayHello("jim");
        System.out.println("hello 结果 = " + map);

        // 验证是自定义覆盖的实现
        assertThat(map.get("from")).isEqualTo("自定义覆盖实现");
    }

    @Test
    void msgServiceNotLoaded() {
        System.out.println("msgService = " + msgService);
        assertThat(msgService).isNull();
    }

    @Test
    void paymentServiceOverriddenToAlipay() {
        // Payment 功能启用，Bean 存在
        assertThat(paymentService).isNotNull();

        // 验证是支付宝实现（覆盖了默认的 Mock 实现）
        String result = paymentService.pay("ORDER_001", 100, "测试商品");
        System.out.println("pay 结果 = " + result);
        assertThat(result).contains("支付宝");

        String queryResult = paymentService.query("ORDER_001");
        System.out.println("query 结果 = " + queryResult);
        assertThat(queryResult).contains("支付宝");

        String refundResult = paymentService.refund("ORDER_001");
        System.out.println("refund 结果 = " + refundResult);
        assertThat(refundResult).contains("支付宝");
    }
}
