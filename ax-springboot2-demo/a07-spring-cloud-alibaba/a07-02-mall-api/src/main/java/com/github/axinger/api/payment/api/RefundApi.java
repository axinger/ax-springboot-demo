package com.github.axinger.api.payment.api;

import cn.dev33.satoken.config.SaTokenConfig;
import cn.dev33.satoken.secure.SaSecureUtil;
import cn.dev33.satoken.sign.config.SaSignConfig;
import com.github.axinger.api.payment.config.PaymentConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Import;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "支付系统,退款")
@Component
@FeignClient(
//        value = "${server-name.payment-service}",
        value = "RefundApi",
        path = "/refund",
//        contextId = "PaymentRefundApi",
        configuration = PaymentConfig.class)
@Import(PaymentConfig.class)
//@RequestMapping("/refund")
public interface RefundApi {

    @Operation(summary = "支付系统,退款")
    @GetMapping(value = "/test1")
    Map<String, Object> test1(@RequestParam("id") Integer id);

    @Operation(summary = "支付系统,退款2")
    @PostMapping(value = "/test2")
    Map<String, Object> test2(@RequestBody Map<String, Object> map);



}
