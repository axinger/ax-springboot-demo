package com.github.axinger.controller;

import cn.hutool.core.util.IdUtil;
import com.github.axinger.api.Topic;
import com.github.axinger.api.model.MessageUserDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.util.concurrent.ListenableFuture;
import org.springframework.util.concurrent.ListenableFutureCallback;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
public class TestController {

    @Autowired
    private KafkaTemplate<String, MessageUserDTO> kafkaTemplate;

    /**
     * 发送用户DTO事件
     * 使用 guild 作为消息 key，保证同一用户的消息落入同一分区，保持有序
     */
    @GetMapping("/test1")
    public ListenableFuture<SendResult<String, MessageUserDTO>> test1() {

        MessageUserDTO user = MessageUserDTO.of(IdUtil.fastSimpleUUID(), "jim", 0);

        // 以 guild 作为 key，保证同用户事件有序
        ListenableFuture<SendResult<String, MessageUserDTO>> send = kafkaTemplate.send(Topic.USER_DTO, user.getGuild(), user);

        send.addCallback(new ListenableFutureCallback<>() {
            @Override
            public void onSuccess(SendResult<String, MessageUserDTO> result) {
                RecordMetadata recordMetadata = result.getRecordMetadata();
                log.info("发送成功 topic={} partition={} offset={}", recordMetadata.topic(), recordMetadata.partition(), recordMetadata.offset());
            }

            @Override
            public void onFailure(Throwable ex) {
                log.error("发送失败: {}", ex.getMessage(), ex);
            }
        });
        return send;
    }

    @GetMapping("/test2")
    public ListenableFuture<SendResult<String, MessageUserDTO>> test2() {
        MessageUserDTO user = MessageUserDTO.of(IdUtil.fastSimpleUUID(), "jim", 11);

        ListenableFuture<SendResult<String, MessageUserDTO>> sent = kafkaTemplate.send(Topic.USER_JSON, user.getGuild(), user);

        sent.addCallback(new ListenableFutureCallback<>() {
            @Override
            public void onSuccess(SendResult<String, MessageUserDTO> result) {
                log.info("发送成功 topic={} offset={}", result.getRecordMetadata().topic(), result.getRecordMetadata().offset());
            }

            @Override
            public void onFailure(Throwable ex) {
                log.error("发送失败: {}", ex.getMessage(), ex);
            }
        });
        return sent;
    }


}
