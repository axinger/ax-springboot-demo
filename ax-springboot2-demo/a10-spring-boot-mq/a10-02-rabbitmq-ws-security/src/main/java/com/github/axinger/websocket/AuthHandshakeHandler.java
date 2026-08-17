package com.github.axinger.websocket;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.support.DefaultHandshakeHandler;

import java.security.Principal;
import java.util.Map;

/**
 * 自定义握手处理器 —— 根据 attributes 中的 userId 构建 Principal
 * 用于点对点消息 (convertAndSendToUser)
 */
@Slf4j
@Component
public class AuthHandshakeHandler extends DefaultHandshakeHandler {

    @Override
    protected Principal determineUser(@NonNull ServerHttpRequest request,
                                      @NonNull WebSocketHandler wsHandler,
                                      @NonNull Map<String, Object> attributes) {

        // 从拦截器中获取 userId
        String userId = (String) attributes.get(AuthHandshakeInterceptor.WEBSOCKET_USERID);

        if (userId != null && !userId.isEmpty()) {
            log.info("👤 用户连接 principal = {}", userId);
            return () -> userId;
        }

        // 匿名用户
        String anonymousId = "anonymous-" + System.currentTimeMillis();
        log.warn("👤 匿名用户 principal = {}", anonymousId);
        return () -> anonymousId;
    }
}
