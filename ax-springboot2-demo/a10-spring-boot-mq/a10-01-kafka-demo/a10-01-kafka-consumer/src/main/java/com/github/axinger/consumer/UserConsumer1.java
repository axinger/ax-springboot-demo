package com.github.axinger.consumer;

import com.github.axinger.api.Topic;
import com.github.axinger.api.model.MessageUserDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Headers;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;


@Component
@Slf4j
public class UserConsumer1 {

    // 注意：kafkaListenerContainerFactory 是一个支持手动确认和异步提交偏移量的自定义工厂。
    // 如果您使用的是默认工厂，则将自动确认和同步提交偏移量。
    @KafkaListener(
            id = "user-dto-consumer-v1",
            groupId = "user-consumer-group-v1",
            topics = Topic.USER_DTO)
    public void listen(ConsumerRecord<?, MessageUserDTO> consumerRecord, Acknowledgment ack) {
        // 获取主题名称
        String topic = consumerRecord.topic();
        Headers headers = consumerRecord.headers();

        List<Map<String, Object>> myHeaders = StreamSupport.stream(headers.spliterator(), false)
                .map(header -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("key", header.key());
                    map.put("value", new String(header.value(), StandardCharsets.UTF_8));
                    return map;
                })
                .toList();

        // 获取主题分区 ID
        int partition = consumerRecord.partition();
        // 获取偏移量
        long offset = consumerRecord.offset();
        Object key = consumerRecord.key();
        MessageUserDTO value = consumerRecord.value();

        log.info("topic={},headers={},partition={},offset={},key={},value={}", topic, myHeaders, partition, offset, key, value);

        // 幂等去重：基于 eventId 跳过已处理事件（Kafka 至少投递一次语义）
        String eventId = value != null ? value.getEventId() : null;
        if (eventId != null && !processedEventIds.add(eventId)) {
            log.info("重复事件，跳过 eventId={}", eventId);
            ack.acknowledge();
            return;
        }

        // 执行业务处理（监听器保持轻薄，业务逻辑委托给 service）
        // handleBusiness(value);

        // 手动确认偏移量（ack-mode: manual_immediate）
        ack.acknowledge();
    }

    /** 幂等去重集合：生产环境应替换为数据库/Redis */
    private final java.util.Set<String> processedEventIds = java.util.concurrent.ConcurrentHashMap.newKeySet();

}
