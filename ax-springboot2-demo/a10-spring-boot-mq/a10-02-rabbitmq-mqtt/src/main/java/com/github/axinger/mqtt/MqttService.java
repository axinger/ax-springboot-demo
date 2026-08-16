package com.github.axinger.mqtt;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * MQTT 业务服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MqttService {

    private final MqttGateway mqttGateway;

    /**
     * 发布遥测消息
     */
    public void publishTelemetry(String deviceId, String data) {
        String topic = "iot/telemetry/" + deviceId;
        Map<String, Object> payload = new HashMap<>();
        payload.put("deviceId", deviceId);
        payload.put("data", data);
        payload.put("time", LocalDateTime.now().toString());
        mqttGateway.publish(topic, 1, payload);
        log.info("📤📤📤[发送遥测] topic = {}, payload = {}", topic, payload);
    }

    /**
     * 发布设备状态
     */
    public void publishStatus(String deviceId, boolean online) {
        String topic = "iot/status/" + deviceId;
        Map<String, Object> payload = new HashMap<>();
        payload.put("deviceId", deviceId);
        payload.put("online", online);
        payload.put("time", LocalDateTime.now().toString());
        // retained = true, 让新订阅者立即收到最后状态
        mqttGateway.publish(topic, 1, payload);
        log.info("📤📤📤[发送状态] topic = {}, online = {}", topic, online);
    }

    /**
     * 发布自定义消息
     */
    public void publish(String topic, int qos, Object payload) {
        mqttGateway.publish(topic, qos, payload);
        log.info("📤📤📤[发送消息] topic = {}, qos = {}", topic, qos);
    }
}
