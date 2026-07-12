package com.github.axinger.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializer;

/**
 * Redis 序列化器工厂
 * <p>
 * 提供两种 Jackson 序列化器，适用于不同的反序列化策略：
 * <ul>
 *   <li>{@link #jackson2Json()}        — 不含 {@code @class} 类型信息，需调用方显式指定目标类型</li>
 *   <li>{@link #genericJackson2Json()} — 含 {@code @class} 类型信息，反序列化时自动还原原始类型</li>
 *   <li>{@link #jackson2Json(ObjectMapper)} — 复用已有的 ObjectMapper 创建序列化器</li>
 * </ul>
 */
public interface MyRedisSerializer {

    /**
     * 不含 @class 的 Jackson 序列化器
     * <p>
     * 序列化结果无类型元数据，体积小，但反序列化时必须显式传入目标类型。
     * 适用于 {@code RedisTemplate<String, Object>} 这类调用方明确知道类型的场景。
     */
    static RedisSerializer<Object> jackson2Json() {
        ObjectMapper om = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        Jackson2JsonRedisSerializer<Object> serializer = new Jackson2JsonRedisSerializer<>(Object.class);
        serializer.setObjectMapper(om);
        return serializer;
    }

    /**
     * 含 @class 类型信息的 Jackson 序列化器
     * <p>
     * 序列化结果会写入 {@code @class} 字段，反序列化时无需知道具体类型即可自动还原。
     * 适用于混合类型存取场景（如一个 Template 存 User、Order、String 等）。
     */
    static RedisSerializer<Object> genericJackson2Json() {
        ObjectMapper om = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return new GenericJackson2JsonRedisSerializer(om);
    }

    /**
     * 基于外部 ObjectMapper 创建不含 @class 的序列化器
     * <p>
     * 当项目中已有统一配置的 ObjectMapper（含激活的类型信息、Mixin 等）时使用，
     * 避免重复创建。
     */
    static RedisSerializer<Object> jackson2Json(ObjectMapper om) {
        Jackson2JsonRedisSerializer<Object> serializer = new Jackson2JsonRedisSerializer<>(Object.class);
        serializer.setObjectMapper(om);
        return serializer;
    }
}
