package com.github.axinger.config;

import com.rabbitmq.stream.Environment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.support.converter.SimpleMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.rabbit.stream.config.StreamRabbitListenerContainerFactory;
import org.springframework.rabbit.stream.producer.RabbitStreamTemplate;
import org.springframework.rabbit.stream.support.StreamAdmin;

import java.util.function.Consumer;

/**
 * RabbitMQ Stream 配置 (Spring AMQP 4.1 - spring-rabbit-stream)
 * 适用于：大数据日志、高吞吐流处理、事件溯源
 * 端口: 5552 (rabbitmq_stream 插件)
 *
 * 核心 API:
 * - Environment: Stream 连接环境
 * - RabbitStreamTemplate: 消息发送模板
 * - StreamAdmin: 流管理 (创建/删除流)
 * - StreamRabbitListenerContainerFactory: 消费者容器工厂
 */
@Slf4j
@Configuration
public class StreamConfig {

    @Value("${spring.rabbitmq.host:localhost}")
    private String host;

    @Value("${axinger.stream.port:5552}")
    private int streamPort;

    @Value("${spring.rabbitmq.username:admin}")
    private String username;

    @Value("${spring.rabbitmq.password:123456}")
    private String password;

    @Value("${spring.rabbitmq.virtual-host:my_vhost}")
    private String virtualHost;

    @Value("${axinger.stream.name:my-stream}")
    private String streamName;

    /**
     * Stream 连接环境
     */
    @Bean(destroyMethod = "close")
    public Environment streamEnvironment() {
        Environment env = Environment.builder()
                .host(host)
                .port(streamPort)
                .username(username)
                .password(password)
                .virtualHost(virtualHost)
                .build();
        log.info("✅ RabbitMQ Stream 环境初始化 -> {}:{}", host, streamPort);
        return env;
    }

    /**
     * Stream 管理 (自动创建流)
     */
    @Bean
    public StreamAdmin streamAdmin(Environment environment) {
        Consumer<com.rabbitmq.stream.StreamCreator> creator = streamCreator ->
                streamCreator.name(streamName)
                        .maxLengthBytes(com.rabbitmq.stream.ByteCapacity.GB(10))  // 最大 10GB
                        .maxAge(java.time.Duration.ofDays(7));                   // 保留 7 天

        StreamAdmin admin = new StreamAdmin(environment, creator);
        log.info("✅ StreamAdmin 已创建, stream = {}", streamName);
        return admin;
    }

    /**
     * Stream 消息发送模板
     */
    @Bean
    public RabbitStreamTemplate rabbitStreamTemplate(Environment environment) {
        RabbitStreamTemplate template = new RabbitStreamTemplate(environment, streamName);
        template.setMessageConverter(new SimpleMessageConverter());
        log.info("✅ RabbitStreamTemplate 已创建, stream = {}", streamName);
        return template;
    }

    /**
     * Stream 监听器容器工厂
     */
    @Bean
    public StreamRabbitListenerContainerFactory streamListenerContainerFactory(Environment environment) {
        StreamRabbitListenerContainerFactory factory = new StreamRabbitListenerContainerFactory(environment);
        factory.setNativeListener(true);  // 使用原生 Stream 监听
        log.info("✅ StreamRabbitListenerContainerFactory 已创建");
        return factory;
    }
}
