package com.github.axinger.config;

import lombok.extern.slf4j.Slf4j;
import org.apache.qpid.protonj2.client.Client;
import org.apache.qpid.protonj2.client.Connection;
import org.apache.qpid.protonj2.client.ConnectionOptions;
import org.springframework.amqp.client.AmqpConnectionFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AMQP 1.0 配置 (Spring AMQP 4.1 - spring-amqp-client)
 * 基于 Apache Qpid ProtonJ2 客户端，通用 AMQP 1.0 协议
 * 连接 RabbitMQ rabbitmq_amqp10 插件 (端口 5672)
 *
 * 核心 API:
 * - AmqpConnectionFactory: 连接工厂 (基于 Qpid ProtonJ2)
 * - AmqpClient: 流式 AMQP 1.0 客户端
 *
 * 发送: amqpClient.to(address).body(message).send()
 * 接收: amqpClient.from(address).receive()
 */
@Slf4j
@Configuration
public class Amqp10Config {

    @Value("${axinger.amqp10.host:localhost}")
    private String host;

    @Value("${axinger.amqp10.port:5672}")
    private int port;

    @Value("${axinger.amqp10.username:admin}")
    private String username;

    @Value("${axinger.amqp10.password:123456}")
    private String password;

    /**
     * AMQP 1.0 连接工厂 (基于 Qpid ProtonJ2 Client)
     */
    @Bean
    public AmqpConnectionFactory amqpConnectionFactory() {
        return new AmqpConnectionFactory() {
            private final Connection connection;

            {
                try {
                    Client client = Client.create();
                    ConnectionOptions options = new ConnectionOptions();
                    options.user(username);
                    options.password(password);

                    // 连接: client.connect(host, port, options)
                    connection = client.connect(host, port, options);
                    log.info("✅ AMQP 1.0 连接已建立 -> {}:{} (Qpid ProtonJ2)", host, port);
                } catch (Exception e) {
                    throw new RuntimeException("AMQP 1.0 连接失败: " + e.getMessage(), e);
                }
            }

            @Override
            public org.apache.qpid.protonj2.client.Connection getConnection() {
                return connection;
            }
        };
    }
}
