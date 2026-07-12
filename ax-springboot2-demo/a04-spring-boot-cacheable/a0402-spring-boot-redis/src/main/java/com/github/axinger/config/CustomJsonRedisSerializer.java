package com.github.axinger.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.SneakyThrows;
import org.jspecify.annotations.Nullable;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.SerializationException;

public class CustomJsonRedisSerializer implements RedisSerializer<Object> {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @SneakyThrows
    @Override
    public @Nullable byte[] serialize(@Nullable Object object) throws SerializationException {
//        return new byte[0];
        return objectMapper.writeValueAsBytes(object); // 纯 JSON，无 @class
    }

    @SneakyThrows
    @Override
    public @Nullable Object deserialize(@Nullable byte[] bytes) throws SerializationException {
        return objectMapper.readValue(bytes, Object.class); // 手动指定类型
    }
}