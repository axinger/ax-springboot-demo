package com.github.axinger.controller;

import com.github.axinger.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

/**
 * WebSocket 消息控制器
 */
@Slf4j
@RestController
@RequiredArgsConstructor
public class WsController {

    private final NotificationService notificationService;

    /**
     * 客户端发送广播消息
     * 前端: stompClient.send("/app/chat.broadcast", {}, JSON.stringify({content: 'hello'}))
     */
    @MessageMapping("/chat.broadcast")
    public void broadcast(@Payload Map<String, Object> payload, Principal principal) {
        String from = principal != null ? principal.getName() : "anonymous";
        log.info("收到广播消息 from {}: {}", from, payload);
        // 消息会自动转发到 RabbitMQ /topic/chat (通过 Broker Relay)
    }

    /**
     * 客户端发送点对点消息
     * 前端: stompClient.send("/app/chat.private", {}, JSON.stringify({to: 'user2', content: 'hi'}))
     */
    @MessageMapping("/chat.private")
    public void privateMessage(@Payload Map<String, Object> payload, Principal principal) {
        String from = principal != null ? principal.getName() : "anonymous";
        String to = String.valueOf(payload.get("to"));
        log.info("收到私聊消息 from {} -> {}: {}", from, to, payload.get("content"));

        // 发送给指定用户
        notificationService.sendToUser(to, "chat", payload.get("content"));
    }

    /**
     * HTTP 接口: 服务端主动广播 (供其他服务调用)
     * POST /ws/admin/broadcast?content=系统通知
     */
    @PostMapping("/ws/admin/broadcast")
    public Map<String, Object> adminBroadcast(@RequestParam String content) {
        notificationService.broadcast("notice", content);
        return Map.of("success", true, "message", "broadcast sent");
    }

    /**
     * HTTP 接口: 服务端推送给指定用户
     * POST /ws/admin/send-to-user?username=user1&content=你好
     */
    @PostMapping("/ws/admin/send-to-user")
    public Map<String, Object> adminSendToUser(@RequestParam String username,
                                               @RequestParam String content) {
        notificationService.sendToUser(username, "notice", content);
        return Map.of("success", true, "message", "sent to " + username);
    }
}
