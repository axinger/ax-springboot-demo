package com.github.axinger.consumer;

import com.rabbitmq.stream.Message;
import com.rabbitmq.stream.MessageHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageListener;
import org.springframework.rabbit.stream.listener.StreamMessageListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * RabbitMQ Stream 消费者 (Spring AMQP 4.1 - spring-rabbit-stream)
 *
 * 实现 StreamMessageListener (继承 MessageListener)
 * - onStreamMessage: Stream 原生消息回调
 * - onMessage: Spring AMQP 通用消息回调
 *
 * MessageHandler.Context 提供:
 * - offset(): 消息偏移量
 * - stream(): 流名称
 * - tracking(): 追踪信息
 */
@Slf4j
@Component
public class StreamConsumer implements StreamMessageListener {

    @Override
    public void onStreamMessage(Message message, MessageHandler.Context context) {
        String body = new String(message.getBodyAsBinary(), StandardCharsets.UTF_8);
        log.info("📩📩📩[Stream 收到] stream = {}, offset = {}, body = {}",
                context.stream(), context.offset(), body);
    }

    @Override
    public void onMessage(org.springframework.amqp.core.Message message) {
        // Spring AMQP 通用回调
        String body = new String(message.getBody(), StandardCharsets.UTF_8);
        log.info("📩📩📩[Stream 收到 - Spring AMQP] body = {}", body);
    }
}
