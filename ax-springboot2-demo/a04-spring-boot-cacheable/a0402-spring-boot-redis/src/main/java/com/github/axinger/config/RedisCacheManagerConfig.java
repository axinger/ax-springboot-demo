package com.github.axinger.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.stream.ObjectRecord;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.data.redis.stream.StreamMessageListenerContainer;

import java.time.Duration;

/**
 * Redis 多序列化策略配置
 * <p>
 * 提供 4 种 {@link RedisTemplate}，覆盖常见使用场景：
 * <ul>
 *   <li>{@code redisTemplate} (Primary) — Jackson 序列化，value 不含 {@code @class}，
 *       需调用方显式指定目标类型</li>
 *   <li>{@code myJsonRedisTemplate} — Spring 内置 JSON 序列化，value 含 {@code @class}，
 *       反序列化可自动还原原始类型</li>
 *   <li>{@code myStringRedisTemplate} — key / value 全部 String 序列化</li>
 *   <li>{@code myBytesRedisTemplate} — value 使用原生 {@code byte[]}，
 *       序列化完全由调用方控制（如 JSON / Protobuf）</li>
 * </ul>
 *
 * @see org.springframework.data.redis.serializer.RedisSerializer
 * @see MyRedisSerializer
 */
@Configuration
@EnableCaching
public class RedisCacheManagerConfig {


    // -------------------------------------------------------------------------
    // 1. Spring Cache — 自定义 key 生成器
    // -------------------------------------------------------------------------

    /**
     * 缓存 key 生成规则：全限定类名 + 方法名 + 参数拼接
     */
    @Bean
    public KeyGenerator keyGenerator() {
        return (target, method, params) -> {
            StringBuilder sb = new StringBuilder(64);
            sb.append(target.getClass().getName())
                    .append('#').append(method.getName());
            for (Object param : params) {
                sb.append(':').append(param);
            }
            return sb.toString();
        };
    }


    // -------------------------------------------------------------------------
    // 3. CacheManager
    // -------------------------------------------------------------------------

    /**
     * Spring {@link CacheManager}，供 {@code @Cacheable} 使用。
     * <ul>
     *   <li>key 序列化器：String</li>
     *   <li>value 序列化器：Spring 内置 JSON（含 @class）</li>
     *   <li>key 前缀：{@code cacheName + ":"}</li>
     *   <li>禁止缓存 null 值</li>
     * </ul>
     */
    @Bean
    public CacheManager cacheManager(RedisConnectionFactory factory) {
        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(RedisSerializer.json()))
                .disableCachingNullValues()
                .computePrefixWith(name -> name + ":");
        return RedisCacheManager.builder(factory).cacheDefaults(config).build();
    }

    // -------------------------------------------------------------------------
    // 4. 消息监听容器
    // -------------------------------------------------------------------------

    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer(RedisConnectionFactory factory) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(factory);
        return container;
    }

    @Bean
    public StreamMessageListenerContainer<String, ObjectRecord<String, String>> streamMessageListenerContainer(RedisConnectionFactory factory) {

        StreamMessageListenerContainer.StreamMessageListenerContainerOptions<String, ObjectRecord<String, String>> options =
                StreamMessageListenerContainer.StreamMessageListenerContainerOptions
                        .builder()
                        // 无消息时每 100ms 轮询一次
                        .pollTimeout(Duration.ofMillis(100))
                        .targetType(String.class)
                        .build();

        return StreamMessageListenerContainer.create(factory, options);
    }

}
