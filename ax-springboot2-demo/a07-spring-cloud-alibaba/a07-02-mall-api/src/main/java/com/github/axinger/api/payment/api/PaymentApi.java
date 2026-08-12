package com.github.axinger.api.payment.api;

import com.axing.common.response.dto.Result;
import com.github.axinger.api.payment.config.PaymentConfig;
import com.github.axinger.api.payment.model.dto.PaymentDTO;
import com.github.axinger.api.payment.model.vo.PaymentVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.cloud.openfeign.SpringQueryMap;
import org.springframework.context.annotation.Import;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@Tag(name = "支付系统,支付")
// @FeignClient configuration 指定的配置类不要加@Configuration，如果加了@Configuration注解，那这个配置类就是一个全局配置类。
@Component
@FeignClient(value = "PaymentApi",
//        path = "/payment",
//        contextId = "PaymentOrderApi",
        configuration = PaymentConfig.class)
@Import(PaymentConfig.class)
//@RequestMapping("/payment")
public interface PaymentApi {

    @Operation(summary = "支付系统,订单,payment1")
    /// get请求分组dto参数
    @GetMapping(value = "/test1")
    Result<PaymentVO> payment1(@RequestHeader("Authorization") String token, @SpringQueryMap PaymentDTO dto);


    @Operation(summary = "支付系统,订单,payment2")
    @GetMapping(value = "/test2")
    Result<PaymentVO> payment2(@RequestHeader("Authorization") String token, @RequestBody PaymentDTO dto);
}
