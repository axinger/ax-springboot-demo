package com.github.axinger.mqtt;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class Mqtt5Route extends RouteBuilder {

    @Override
    public void configure() throws Exception {
        // 异常处理放在路由开头，覆盖后续所有节点（Camel onException 最佳实践）
        onException(Exception.class)
                .log("MQTT消息处理异常: ${exception.message}")
                .handled(true)
                .end();

        // 订阅 testTopic2，与 MqttTestController 发送端保持一致
        from("paho-mqtt5:testTopic2?qos=1")
                .log("收到 MQTT 消息 topic=testTopic2, body=${body}")
                .process(exchange -> {
                    String message = exchange.getIn().getBody(String.class);
                    // 使用 Camel 日志而非 System.out，便于生产环境级别控制
                    log.info("处理 MQTT 消息: {}", message);
                    log.debug("消息头: {}", exchange.getIn().getHeaders());
                });
    }
}
