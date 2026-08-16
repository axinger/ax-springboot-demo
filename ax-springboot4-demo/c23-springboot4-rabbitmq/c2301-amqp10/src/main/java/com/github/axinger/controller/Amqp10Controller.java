package com.github.axinger.controller;

import com.github.axinger.service.Amqp10Service;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * AMQP 1.0 测试接口 (Spring AMQP 4.1 - spring-amqp-client)
 */
@RestController
@RequestMapping("/amqp10")
@RequiredArgsConstructor
public class Amqp10Controller {

    private final Amqp10Service amqp10Service;

    /**
     * 发送消息
     * POST /amqp10/send?address=my-queue&content=hello
     */
    @PostMapping("/send")
    public Map<String, Object> send(@RequestParam String address,
                                    @RequestParam String content) {
        amqp10Service.send(address, content);
        return Map.of("success", true, "protocol", "AMQP 1.0", "address", address, "content", content);
    }
}
