package com.github.axinger.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializer;

/**
 * Redis 序列化器工厂。
 *
 * <h3>@class 行为速查</h3>
 * Jackson 是否写入类型元数据（{@code @class}）受两层共同控制：
 * <ul>
 *   <li><b>序列化器种类</b>：{@link GenericJackson2JsonRedisSerializer} 无参构造时会
 *       自行启用 default typing；而 {@link Jackson2JsonRedisSerializer} 完全取决于传入的
 *       ObjectMapper 上是否调用过
 *       {@link ObjectMapper#activateDefaultTyping}。</li>
 *   <li><b>ObjectMapper 是否启用了 default typing</b>：
 *       {@code om.activateDefaultTyping(...)} 一开启，无论哪个序列化器都会写入 @class；
 *       所有使用本类静态工厂（不走外部 ObjectMapper）的方法都不会写入 @class。</li>
 * </ul>
 * <p>
 * 注意：{@link RedisSerializer#json()} 由 Spring Data Redis 提供，等价于
 * {@code new GenericJackson2JsonRedisSerializer()}，会自行启用 default typing，
 * 因此 {@code myJsonRedisTemplate} <b>会</b>写入 @class。
 *
 * <h3>三种序列化器</h3>
 * <ul>
 *   <li>{@link #jackson2Json()}              — 不含 {@code @class} 类型信息，调用方需知道具体目标类型</li>
 *   <li>{@link #genericJackson2Json()}       — 含 {@code @class} 类型元信息，反序列化时自动还原原始类型</li>
 *   <li>{@link #jackson2Json(ObjectMapper)}  — 基于外部已有的 ObjectMapper 创建不含 {@code @class} 的序列化器</li>
 * </ul>
 */
public interface MyRedisSerializer {

    /**
     * 不含 @class 类型信息的 Jackson 序列化器。
     * <p>
     * 序列化结果只含字段数据，体积最小；反序列化时必须显式指定目标类型。
     * 适用于 {@code RedisTemplate<String, Object>} 这类调用方明确知道预期类型的场景。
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
     * 含 @class 类型信息的 Jackson 序列化器。
     * <p>
     * 与 {@link #jackson2Json()} 类似，但会在 ObjectMapper 上启用
     * {@link ObjectMapper.DefaultTyping#NON_FINAL} + [基础多态校验器] default typing，
     * 从而在序列化结果中写入 {@code @class} 字段；反序列化时无需预先知道具体类型，
     * 会自动还原成原始运行时类型。
     */
    static RedisSerializer<Object> genericJackson2Json() {
        ObjectMapper om = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                // 关键：开启 default typing 以写入 @class
                .activateDefaultTyping(
                        com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator
                                .builder().allowIfBaseType(Object.class).build(),
                        ObjectMapper.DefaultTyping.NON_FINAL);
        return new GenericJackson2JsonRedisSerializer(om);
    }

    /**
     * 基于外部已有的 ObjectMapper 创建不含 @class 的序列化器。
     * <p>
     * 当项目中存在统一配置 ObjectMapper（包含 Mixin、序列化规则等复用时）使用，
     * 本类不会修改传入的 ObjectMapper。
     * <b>注意</b>：若同时希望写入 @class，请先在外层对 ObjectMapper
     * 调用 {@code activateDefaultTyping}。
     */
    static RedisSerializer<Object> jackson2Json(ObjectMapper om) {
        Jackson2JsonRedisSerializer<Object> serializer = new Jackson2JsonRedisSerializer<>(Object.class);
        serializer.setObjectMapper(om);
        return serializer;
    }
}
