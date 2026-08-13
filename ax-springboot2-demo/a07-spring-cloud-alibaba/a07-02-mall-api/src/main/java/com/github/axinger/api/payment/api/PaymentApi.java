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
@Component
@FeignClient(
        value = "PaymentApi",
        url = "XX",
        configuration = PaymentConfig.class)
@Import(PaymentConfig.class)
public interface PaymentApi {

    @Operation(summary = "支付系统,订单,payment1")
    @GetMapping(value = "/test1")
    Result<PaymentVO> payment1(@RequestHeader("Authorization") String token, @SpringQueryMap PaymentDTO dto);

    @Operation(summary = "支付系统,订单,payment2")
    @GetMapping(value = "/test2")
    Result<PaymentVO> payment2(@RequestHeader("Authorization") String token, @RequestBody PaymentDTO dto);
}
