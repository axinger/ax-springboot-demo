package com.github.axinger.controller;

import com.axing.msg.service.MsgService;
import com.axing.payment.service.PaymentService;
import com.axing.starter.service.HelloService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class DemoController {

    @Autowired(required = false)
    private HelloService helloService;

    @Autowired(required = false)
    private MsgService msgService;

    @Autowired(required = false)
    private PaymentService paymentService;

    @GetMapping("/hello")
    public Object hello(@RequestParam(defaultValue = "world") String name) {
        if (helloService == null) {
            return Map.of("error", "Hello 功能未启用，请检查 axinger.hello.enabled 配置");
        }
        return helloService.sayHello(name);
    }

    @GetMapping("/msg")
    public Object msg(@RequestParam String phone, @RequestParam String content) {
        if (msgService == null) {
            return Map.of("error", "Msg 功能未启用，请检查 axinger.msg.enabled 配置");
        }
        return Map.of("result", msgService.sendSms(phone, content));
    }

    @GetMapping("/pay")
    public Object pay(@RequestParam String orderId,
                      @RequestParam long amount,
                      @RequestParam(defaultValue = "测试订单") String subject) {
        if (paymentService == null) {
            return Map.of("error", "Payment 功能未启用，请检查 axinger.payment.enabled 配置");
        }
        return Map.of("result", paymentService.pay(orderId, amount, subject));
    }

    @GetMapping("/pay/query")
    public Object query(@RequestParam String orderId) {
        if (paymentService == null) {
            return Map.of("error", "Payment 功能未启用");
        }
        return Map.of("result", paymentService.query(orderId));
    }

    @GetMapping("/pay/refund")
    public Object refund(@RequestParam String orderId) {
        if (paymentService == null) {
            return Map.of("error", "Payment 功能未启用");
        }
        return Map.of("result", paymentService.refund(orderId));
    }

    @GetMapping("/status")
    public Object status() {
        Map<String, Object> status = new HashMap<>();
        status.put("helloEnabled", helloService != null);
        status.put("msgEnabled", msgService != null);
        status.put("paymentEnabled", paymentService != null);
        return status;
    }
}
