package com.github.axinger.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.integration.channel.DirectChannel;
import org.springframework.integration.core.MessageProducer;
import org.springframework.integration.mqtt.core.MqttPahoClientFactory;
import org.springframework.integration.mqtt.inbound.MqttPahoMessageDrivenChannelAdapter;
import org.springframework.integration.mqtt.support.DefaultPahoMessageConverter;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageHandler;

/**
 * MQTT 消费者 (入站) 配置
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
@AutoConfigureAfter(MqttConfig.class)
public class MqttConsumerConfig {

    public static final String MQTT_INBOUND_CHANNEL = "mqtt_inbound_channel";

    private final MqttProperties mqttProperties;

    /**
     * 入站消息通道
     */
    @Bean(name = MQTT_INBOUND_CHANNEL)
    public MessageChannel mqttInboundChannel() {
        return new DirectChannel();
    }

    /**
     * 入站适配器：订阅 MQTT 主题，收到消息后送入通道
     */
    @Bean
    public MessageProducer mqttInboundAdapter(MqttPahoClientFactory factory) {
        String[] topics = mqttProperties.getConsumerTopics().toArray(new String[0]);
        String clientId = mqttProperties.getClientId() + "_consumer_" + System.currentTimeMillis();

        MqttPahoMessageDrivenChannelAdapter adapter =
                new MqttPahoMessageDrivenChannelAdapter(clientId, factory, topics);
        adapter.setCompletionTimeout(mqttProperties.getCompletionTimeout());
        adapter.setConverter(new DefaultPahoMessageConverter());
        adapter.setQos(mqttProperties.getQos());
        adapter.setOutputChannel(mqttInboundChannel());

        log.info("✅ MQTT 消费者初始化完成, clientId = {}, topics = {}", clientId, (Object) topics);
        return adapter;
    }

    /**
     * 入站消息处理器：处理订阅到的消息
     */
    @Bean
    @ServiceActivator(inputChannel = MQTT_INBOUND_CHANNEL)
    public MessageHandler mqttInboundHandler() {
        return message -> {
            String topic = String.valueOf(message.getHeaders().get(MqttHeaders.RECEIVED_TOPIC));
            Object payload = message.getPayload();
            log.info("📩📩📩[MQTT 收到] topic = {}, payload = {}", topic, payload);
        };
    }
}
