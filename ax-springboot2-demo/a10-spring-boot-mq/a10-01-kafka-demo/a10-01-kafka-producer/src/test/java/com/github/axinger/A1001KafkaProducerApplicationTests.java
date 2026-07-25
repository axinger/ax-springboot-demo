package com.github.axinger;

import com.github.axinger.api.Topic;
import com.github.axinger.api.model.MessageUserDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Kafka 生产者进程内测试（@EmbeddedKafka）
 * 验证：MessageUserDTO 序列化 + 路由到正确 topic + eventId/schemaVersion 正确传递
 */
@Slf4j
@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EmbeddedKafka(topics = {"user.dto.v1"}, partitions = 1, bootstrapServersProperty = "spring.kafka.bootstrap-servers")
class A1001KafkaProducerApplicationTests {

    @Autowired
    private KafkaTemplate<String, MessageUserDTO> kafkaTemplate;

    @Autowired
    private EmbeddedKafkaBroker broker;

    @Test
    void publish_sendsDtoEventToTopic() {
        // 使用工厂方法创建带 eventId/schemaVersion 的事件
        MessageUserDTO user = MessageUserDTO.of("guild-1", "jim", 25);

        // 以 guild 作为 key 发送，保证同用户有序
        kafkaTemplate.send(Topic.USER_DTO, user.getGuild(), user);

        // 手动构建消费者：embedded broker 地址 + JSON 反序列化
        Map<String, Object> consumerProps = KafkaTestUtils.consumerProps("test-group", "true", broker);
        consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class);
        consumerProps.put(JsonDeserializer.TRUSTED_PACKAGES, "com.github.axinger.api.model");

        try (Consumer<String, MessageUserDTO> consumer =
                     new DefaultKafkaConsumerFactory<String, MessageUserDTO>(consumerProps).createConsumer()) {
            broker.consumeFromAnEmbeddedTopic(consumer, Topic.USER_DTO);

            ConsumerRecords<String, MessageUserDTO> records = KafkaTestUtils.getRecords(consumer, 5000L);
            assertThat(records.count()).isEqualTo(1);

            MessageUserDTO received = records.iterator().next().value();
            assertThat(received.getGuild()).isEqualTo("guild-1");
            assertThat(received.getName()).isEqualTo("jim");
            assertThat(received.getEventId()).isNotNull();
            assertThat(received.getSchemaVersion()).isEqualTo("v1");
        }
    }
}
