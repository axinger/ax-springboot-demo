package com.github.axinger.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 通知推送服务 —— 通过 RabbitMQ 转发给前端
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    /**
     * 广播消息 (所有订阅者收到)
     */
    public void broadcast(String type, Object content) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", type);
        message.put("content", content);
        message.put("from", "system");
        message.put("time", LocalDateTime.now().toString());

        // 转发到 RabbitMQ /topic/{type}
        messagingTemplate.convertAndSend("/topic/" + type, message);
        log.info("📢 广播消息 -> /topic/{}", type);
    }

    /**
     * 发送消息给指定用户 (点对点)
     */
    public void sendToUser(String username, String type, Object content) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", type);
        message.put("content", content);
        message.put("from", "system");
        message.put("time", LocalDateTime.now().toString());

        // 转发到 RabbitMQ /user/{username}/queue/{type}
        messagingTemplate.convertAndSendToUser(username, "/queue/" + type, message);
        log.info("📩 发送给用户 {} -> /user/{}/queue/{}", username, username, type);
    }
}
