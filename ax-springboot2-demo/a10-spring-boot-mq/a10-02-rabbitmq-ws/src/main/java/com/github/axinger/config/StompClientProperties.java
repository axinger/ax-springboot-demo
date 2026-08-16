package com.github.axinger.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * RabbitMQ STOMP 客户端连接配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "axinger.stomp")
public class StompClientProperties {

    /**
     * STOMP 连接地址, ws://localhost:15674/ws (WebSocket) 或 stomp://localhost:61613 (TCP)
     */
    private String url;

    /**
     * 登录账号
     */
    private String login;

    /**
     * 密码
     */
    private String passcode;

    /**
     * 虚拟主机
     */
    private String virtualHost;

    /**
     * 订阅的主题列表
     */
    private List<String> subscriptions;
}
