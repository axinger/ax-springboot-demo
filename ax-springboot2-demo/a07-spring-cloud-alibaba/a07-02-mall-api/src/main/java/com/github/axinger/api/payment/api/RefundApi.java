package com.github.axinger.api.payment.api;

import com.github.axinger.api.payment.config.PaymentConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Import;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "支付系统,退款")
@Component
@FeignClient(
        value = "RefundApi",
        url = "XX",
        configuration = PaymentConfig.class)
@Import(PaymentConfig.class)
public interface RefundApi {

    @Operation(summary = "支付系统,退款")
    @GetMapping(value = "/test1")
    Map<String, Object> test1(@RequestParam("id") Integer id);

    @Operation(summary = "支付系统,退款2")
    @PostMapping(value = "/test2")
    Map<String, Object> test2(@RequestBody Map<String, Object> map);
}
