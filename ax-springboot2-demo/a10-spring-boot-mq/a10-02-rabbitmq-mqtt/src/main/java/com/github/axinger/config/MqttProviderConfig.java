package com.github.axinger.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.integration.channel.DirectChannel;
import org.springframework.integration.mqtt.core.MqttPahoClientFactory;
import org.springframework.integration.mqtt.outbound.MqttPahoMessageHandler;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageHandler;

/**
 * MQTT 生产者 (出站) 配置
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
@AutoConfigureAfter(MqttConfig.class)
public class MqttProviderConfig {

    public static final String MQTT_OUTBOUND_CHANNEL = "mqtt_outbound_channel";

    private final MqttProperties mqttProperties;

    /**
     * 出站消息通道
     */
    @Bean(name = MQTT_OUTBOUND_CHANNEL)
    public MessageChannel mqttOutboundChannel() {
        return new DirectChannel();
    }

    /**
     * 出站消息处理器：将通道中的消息发布到 MQTT broker
     */
    @Bean
    @ServiceActivator(inputChannel = MQTT_OUTBOUND_CHANNEL)
    public MessageHandler mqttOutboundHandler(MqttPahoClientFactory factory) {
        String clientId = mqttProperties.getClientId() + "_provider_" + System.currentTimeMillis();
        MqttPahoMessageHandler handler = new MqttPahoMessageHandler(clientId, factory);
        handler.setDefaultQos(mqttProperties.getQos());
        handler.setDefaultRetained(mqttProperties.isRetained());
        handler.setAsync(true);
        log.info("✅ MQTT 生产者初始化完成, clientId = {}", clientId);
        return handler;
    }
}
