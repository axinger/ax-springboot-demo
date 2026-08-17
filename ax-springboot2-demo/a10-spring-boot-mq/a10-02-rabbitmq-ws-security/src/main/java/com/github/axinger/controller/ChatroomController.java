package com.github.axinger.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 聊天室控制器 —— 广播消息
 */
@Slf4j
@Controller
@MessageMapping("/chatroom")
public class ChatroomController {

    /**
     * 广播消息到所有订阅者
     * 前端: stompClient.send("/app/chatroom/send", {}, JSON.stringify({content: 'hello'}))
     * 返回值自动发送到 /topic/chatroom/messages
     */
    @MessageMapping("/send")
    @SendTo("/topic/chatroom/messages")
    public Map<String, Object> broadcast(@Payload Map<String, Object> payload, Principal principal) {
        String from = principal != null ? principal.getName() : "anonymous";

        Map<String, Object> message = new HashMap<>();
        message.put("from", from);
        message.put("content", payload.get("content"));
        message.put("time", LocalDateTime.now().toString());
        message.put("type", "broadcast");

        log.info("📢 聊天室广播 from {}: {}", from, payload.get("content"));
        return message;
    }
}
