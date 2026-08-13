package com.github.axinger.controller;

import brave.Tracer;
import brave.propagation.TraceContext;
import cn.dev33.satoken.sign.annotation.SaCheckSign;
import com.github.axinger.api.payment.api.RefundApi;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;


@Slf4j
@RestController
@RequestMapping("/refund")
@SaCheckSign(appid = "xm-shop")  // 类级别签名校验，所有方法生效
public class RefundController implements RefundApi {

    @Autowired
    private Tracer tracer;

    @Override
    public Map<String, Object> test1(Integer id) {
        Map<String, Object> map = new HashMap<>(16);
        map.put("payment_id", id);
        map.put("payment_name", "支付系统,退款");

        TraceContext context = tracer.currentSpan().start().context();

        map.put("parentId", context.parentId());
        map.put("traceId", context.traceId());
        map.put("spanId", context.spanId());

        map.put("traceIdHigh", context.traceIdHigh());
        map.put("traceIdString", context.traceIdString());
        map.put("isLocalRoot", context.isLocalRoot());
        return map;
    }

    @Override
    public Map<String, Object> test2(Map<String, Object> map) {
        map.put("payment_id", map.get("id"));
        map.put("payment_name", "支付系统,退款2");

        TraceContext context = tracer.currentSpan().start().context();

        map.put("parentId", context.parentId());
        map.put("traceId", context.traceId());
        map.put("spanId", context.spanId());

        map.put("traceIdHigh", context.traceIdHigh());
        map.put("traceIdString", context.traceIdString());
        map.put("isLocalRoot", context.isLocalRoot());
        return map;
    }
}
