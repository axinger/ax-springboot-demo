package com.github.axinger.mqtt;

import com.github.axinger.config.StompClientProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;

/**
 * STOMP 客户端 —— 作为客户端连接 RabbitMQ，订阅主题并消费消息
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class StompClient {

    private final StompClientProperties properties;
    private StompSession stompSession;

    @Bean
    public CommandLineRunner connectRabbitMq() {
        return args -> {
            // 1. 创建原生 WebSocket STOMP 客户端（RabbitMQ 不支持 SockJS）
            StandardWebSocketClient webSocketClient = new StandardWebSocketClient();
            WebSocketStompClient stompClient = new WebSocketStompClient(webSocketClient);
            stompClient.setMessageConverter(new MappingJackson2MessageConverter());

            // 2. 连接 RabbitMQ STOMP (带登录头)
            StompHeaders connectHeaders = new StompHeaders();
            connectHeaders.setLogin(properties.getLogin());
            connectHeaders.setPasscode(properties.getPasscode());
            connectHeaders.setHost("my_vhost");  // vhost（注意：不要加 / 前缀）

            try {
                stompSession = stompClient.connect(properties.getUrl(), new WebSocketHttpHeaders(), connectHeaders, new StompSessionHandlerAdapter() {
                    @Override
                    public void afterConnected(StompSession session, StompHeaders connectedHeaders) {
                        log.info("✅ STOMP 客户端已连接 -> {}", properties.getUrl());
                    }

                    @Override
                    public void handleException(StompSession session, StompCommand command, StompHeaders headers, byte[] payload, Throwable exception) {
                        log.error("STOMP 异常: {}", exception.getMessage());
                    }

                    @Override
                    public void handleTransportError(StompSession session, Throwable exception) {
                        log.error("STOMP 传输错误: {}", exception.getMessage());
                    }
                }).get();

                // 3. 订阅主题 (负载类型用 byte[]，手动反序列化)
                for (String topic : properties.getSubscriptions()) {
                    stompSession.subscribe(topic, new StompFrameHandler() {
                        @Override
                        public @NonNull Type getPayloadType(@NonNull StompHeaders headers) {
                            return byte[].class;
                        }

                        @Override
                        public void handleFrame(@NonNull StompHeaders headers, Object payload) {
                            String json = new String((byte[]) payload, StandardCharsets.UTF_8);
                            log.info("📩📩📩[收到消息] topic = {}, payload = {}", topic, json);
                        }
                    });
                    log.info("✅ 已订阅: {}", topic);
                }
            } catch (InterruptedException | ExecutionException e) {
                log.error("STOMP 连接失败: {}", e.getMessage());
                Thread.currentThread().interrupt();
            }
        };
    }

    /**
     * 发送消息到指定目的地
     */
    public void send(String destination, Object payload) {
        if (stompSession != null && stompSession.isConnected()) {
            StompHeaders headers = new StompHeaders();
            headers.setDestination(destination);
            stompSession.send(headers, payload);
            log.info("📤📤📤[发送消息] destination = {}, payload = {}", destination, payload);
        } else {
            log.warn("STOMP 未连接，无法发送消息");
        }
    }

    public boolean isConnected() {
        return stompSession != null && stompSession.isConnected();
    }
}
