package com.github.axinger.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * RabbitMQ MQTT 插件连接配置
 * <p>
 * RabbitMQ 开启 rabbitmq_mqtt 插件后，默认监听 1883 端口，
 * 即可使用标准 MQTT 协议接入，复用 RabbitMQ 的 vhost / 账号体系。
 */
@Data
@Component
@ConfigurationProperties(prefix = "axinger.mqtt")
public class MqttProperties {

    /**
     * MQTT 连接地址，例如 tcp://localhost:1883
     */
    private String url;

    /**
     * 用户名 (与 RabbitMQ 管理账号一致)
     */
    private String username;

    /**
     * 密码
     */
    private String password;

    /**
     * 客户端 ID 前缀
     */
    private String clientId;

    /**
     * 默认 QoS
     */
    private int qos = 1;

    /**
     * 是否保留消息
     */
    private boolean retained = false;

    /**
     * 消费者订阅的主题列表
     */
    private List<String> consumerTopics;

    /**
     * 接收完成超时 (毫秒)
     */
    private int completionTimeout = 3000;
}
