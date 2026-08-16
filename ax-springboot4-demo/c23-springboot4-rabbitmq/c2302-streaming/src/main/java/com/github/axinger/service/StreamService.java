package com.github.axinger.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.rabbit.stream.producer.RabbitStreamTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * RabbitMQ Stream 消息服务 (Spring AMQP 4.1 - spring-rabbit-stream)
 * 特点：高吞吐、持久化、只追加、可回溯
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StreamService {

    private final RabbitStreamTemplate rabbitStreamTemplate;

    /**
     * 发送消息到 Stream
     */
    public void send(String content) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "log");
        message.put("content", content);
        message.put("time", LocalDateTime.now().toString());

        rabbitStreamTemplate.convertAndSend(message)
                .thenAccept(success -> {
                    if (success) {
                        log.info("📤📤📤[Stream 发送成功] content = {}", content);
                    } else {
                        log.warn("⚠️ Stream 发送失败");
                    }
                });
    }
}
