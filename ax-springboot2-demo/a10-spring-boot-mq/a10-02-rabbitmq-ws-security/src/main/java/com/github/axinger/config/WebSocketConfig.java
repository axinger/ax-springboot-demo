package com.github.axinger.config;

import com.github.axinger.websocket.AuthHandshakeInterceptor;
import com.github.axinger.websocket.AuthHandshakeHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * WebSocket + STOMP 配置 (服务端 + Broker Relay + JWT 认证)
 *
 * 架构:
 *   浏览器 ──WS──▶ Spring WebSocket Server (JWT 认证) ──STOMP Relay──▶ RabbitMQ
 */
@Slf4j
@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final AuthHandshakeInterceptor authHandshakeInterceptor;
    private final AuthHandshakeHandler authHandshakeHandler;

    /**
     * 注册 STOMP 端点 (带 JWT 认证拦截器)
     */
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setHandshakeHandler(authHandshakeHandler)
                .addInterceptors(authHandshakeInterceptor)
                .setAllowedOriginPatterns("*")
                .withSockJS();
    }

    /**
     * 配置消息代理 —— 使用 RabbitMQ STOMP Broker Relay
     */
    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // 启用 STOMP Broker Relay，转发到 RabbitMQ STOMP 插件
        registry.enableStompBrokerRelay("/topic", "/queue")
                .setRelayHost("localhost")
                .setRelayPort(61613)
                .setClientLogin("admin")
                .setClientPasscode("123456")
                .setSystemLogin("admin")
                .setSystemPasscode("123456")
                .setVirtualHost("my_vhost");

        // 用户私有消息前缀
        registry.setUserDestinationPrefix("/user");

        // 客户端发往服务端的消息前缀
        registry.setApplicationDestinationPrefixes("/app");

        log.info("✅ WebSocket STOMP Broker Relay 已启用 -> rabbitmq stomp://localhost:61613/my_vhost");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.taskExecutor().corePoolSize(10).maxPoolSize(20).keepAliveSeconds(60);
    }

    @Override
    public void configureClientOutboundChannel(ChannelRegistration registration) {
        registration.taskExecutor().corePoolSize(10).maxPoolSize(20).keepAliveSeconds(60);
    }
}
