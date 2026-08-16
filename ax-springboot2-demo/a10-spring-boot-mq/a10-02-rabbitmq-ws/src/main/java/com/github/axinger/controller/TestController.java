package com.github.axinger.controller;

import com.github.axinger.mqtt.StompClient;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 测试接口 —— 通过 Java STOMP 客户端向 RabbitMQ 发消息
 */
@RestController
@RequestMapping("/test")
@RequiredArgsConstructor
public class TestController {

    private final StompClient stompClient;

    /**
     * 广播消息
     * POST /test/broadcast?content=hello
     */
    @PostMapping("/broadcast")
    public Map<String, Object> broadcast(@RequestParam String content) {
        stompClient.send("/topic/chat", content);
        return Map.of("success", true, "destination", "/topic/chat", "content", content);
    }

    /**
     * 发送私聊 (通过 queue 路由)
     * POST /test/private?to=user2&content=hi
     */
    @PostMapping("/private")
    public Map<String, Object> privateMsg(@RequestParam String to, @RequestParam String content) {
        stompClient.send("/queue/" + to, content);
        return Map.of("success", true, "destination", "/queue/" + to, "to", to, "content", content);
    }

    /**
     * 连接状态
     */
    @PostMapping("/status")
    public Map<String, Object> status() {
        return Map.of("connected", stompClient.isConnected());
    }
}
