package com.github.axinger.controller;

import brave.Tracer;
import com.axing.common.response.dto.Result;
import com.github.axinger.api.payment.api.PaymentApi;
import com.github.axinger.api.payment.api.RefundApi;
import com.github.axinger.api.payment.model.dto.PaymentDTO;
import com.github.axinger.api.payment.model.vo.PaymentVO;
import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * @author xing
 */
@Slf4j
@RestController
@RequestMapping("/call")
public class CallPaymentController {

    @Autowired
    private PaymentApi paymentOrderApi;

    @Autowired
    private RefundApi refundApi;

    @Autowired
    private Tracer tracer;

    @Value("${server.port}")
    private String port;

    @Operation(summary = "open方式请求,请求支付系统1", description = "gatewayFeign")
    @GetMapping(value = "/payment/test1/{id}")
    public Object paymentTest1(@PathVariable("id") Integer id) {
        Result<PaymentVO> result = paymentOrderApi.payment1("abcd", PaymentDTO.builder().id(id.toString()).build());
        return result;
    }


    @Operation(summary = "open方式请求,请求支付系统2", description = "gatewayFeign")
    @GetMapping(value = "/payment/test2/{id}")
    public Object paymentTest2(@PathVariable("id") Integer id) {
        Result<PaymentVO> result = paymentOrderApi.payment2("abcd", PaymentDTO.builder().id(id.toString()).build());
        return result;
    }

    @Operation(summary = "订单系统,调用退货订单1")
    @GetMapping(value = "/refund/test1")
    public Object refund(Integer id) {
        try {
            return refundApi.test1(id);
        } catch (Exception e) {
            log.error("调用退款接口异常", e);
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getClass().getSimpleName());
            error.put("message", e.getMessage());
            return error;
        }
    }

    @Operation(summary = "订单系统,调用退货订单2")
    @GetMapping(value = "/refund/test2")
    public Object test2(Integer id) {
        try {
            Map<String, Object> map = new HashMap<>(16);
            map.put("id", id);
            return refundApi.test2(map);
        } catch (Exception e) {
            log.error("调用退款接口2异常", e);
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getClass().getSimpleName());
            error.put("message", e.getMessage());
            return error;
        }
    }


}
