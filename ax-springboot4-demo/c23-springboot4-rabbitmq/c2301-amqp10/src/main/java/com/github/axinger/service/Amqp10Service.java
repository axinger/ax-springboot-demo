package com.github.axinger.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.client.AmqpClient;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * AMQP 1.0 消息服务 (Spring AMQP 4.1 - spring-amqp-client)
 * 基于 Apache Qpid ProtonJ2 的流式 AmqpClient API
 *
 * 发送: amqpClient.to(address).body(message).send()
 * 接收: amqpClient.from(address).receive()
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class Amqp10Service {

    private final AmqpClient amqpClient;

    /**
     * 发送消息到指定地址 (队列/主题)
     *
     * @param address 目标地址，如 "my-queue" 或 "my-topic"
     * @param content 消息内容
     */
    public void send(String address, String content) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "business");
        message.put("content", content);
        message.put("time", LocalDateTime.now().toString());

        // 流式发送: amqpClient.to(address).body(message).send()
        amqpClient.to(address)
                .body(message)
                .send()
                .whenComplete((success, error) -> {
                    if (error != null) {
                        log.error("❌ AMQP 1.0 发送失败: {}", error.getMessage());
                    } else {
                        log.info("📤📤📤[AMQP 1.0 发送成功] address = {}, success = {}", address, success);
                    }
                });
    }
}
