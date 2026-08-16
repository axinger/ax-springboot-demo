package com.github.axinger.mqtt;

import com.github.axinger.config.MqttProviderConfig;
import org.springframework.integration.annotation.MessagingGateway;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * MQTT 消息发送网关
 * <p>
 * 通过 @MessagingGateway 将消息写入出站通道，由 MqttPahoMessageHandler 发布到 broker。
 */
@Component
@MessagingGateway(defaultRequestChannel = MqttProviderConfig.MQTT_OUTBOUND_CHANNEL)
public interface MqttGateway {

    /**
     * 发送消息到指定主题
     *
     * @param topic  MQTT 主题
     * @param qos    服务质量 0/1/2
     * @param payload 消息体
     */
    void publish(@Header(MqttHeaders.TOPIC) String topic,
                 @Header(MqttHeaders.QOS) int qos,
                 @Payload Object payload);

    /**
     * 发送消息到指定主题 (使用配置的 retained 默认值)
     */
    void publish(@Header(MqttHeaders.TOPIC) String topic,
                 @Payload Object payload);
}
