package com.github.axinger.controller;

import com.github.axinger.mqtt.MqttService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * MQTT 测试接口
 */
@Slf4j
@RestController
@RequestMapping("/mqtt")
@RequiredArgsConstructor
public class MqttController {

    private final MqttService mqttService;

    /**
     * 发送遥测数据
     * POST /mqtt/telemetry?deviceId=dev-001&data=temp:25.6
     */
    @PostMapping("/telemetry")
    public Map<String, Object> telemetry(@RequestParam String deviceId,
                                         @RequestParam String data) {
        mqttService.publishTelemetry(deviceId, data);
        return ok("telemetry sent", deviceId);
    }

    /**
     * 发布设备状态
     * POST /mqtt/status?deviceId=dev-001&online=true
     */
    @PostMapping("/status")
    public Map<String, Object> status(@RequestParam String deviceId,
                                      @RequestParam boolean online) {
        mqttService.publishStatus(deviceId, online);
        return ok("status sent", deviceId);
    }

    /**
     * 发布自定义消息
     * POST /mqtt/publish?topic=iot/test&qos=1&payload=hello
     */
    @PostMapping("/publish")
    public Map<String, Object> publish(@RequestParam String topic,
                                       @RequestParam(defaultValue = "1") int qos,
                                       @RequestParam String payload) {
        mqttService.publish(topic, qos, payload);
        return ok("message published", topic);
    }

    private Map<String, Object> ok(String msg, String target) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", msg);
        result.put("target", target);
        return result;
    }
}
