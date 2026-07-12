package com.github.axinger.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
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
public class RedisConfig {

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
    // 2. RedisTemplate — 序列化规则,所有 4 种模板共享 key 序列化器（String）
    // -------------------------------------------------------------------------

    /**
     * 构建指定 value 序列化器的 {@link RedisTemplate}（value 类型 Object）。
     * <p>
     * factory 由 Spring Boot 自动装配传入。key / hashKey 固定使用 {@link StringRedisSerializer}；
     * value / hashValue 由调用方传入，从而支持不同策略（JSON / String / byte[]）。
     *
     * @param factory         Redis 连接工厂
     * @param valueSerializer value 序列化器
     * @return 配置完成的 RedisTemplate
     */
    private static RedisTemplate<String, Object> buildObjectValueTemplate(
            RedisConnectionFactory factory,
            RedisSerializer<?> valueSerializer) {

        StringRedisSerializer keySerializer = new StringRedisSerializer();

        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        template.setKeySerializer(keySerializer);
        template.setHashKeySerializer(keySerializer);
        template.setValueSerializer(valueSerializer);
        template.setHashValueSerializer(valueSerializer);
        template.afterPropertiesSet();
        return template;
    }

    // ---- 模板 ①：默认值（Jackson，不含 @class） ----

    /**
     * 默认模板，{@code @Primary}。
     * <p>
     * value 使用不含类型信息的 {@link org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer}。
     * 注入时若未指定 {@code @Qualifier}，默认绑定到此 bean。
     */
    @Bean
    @Primary
    public RedisTemplate<?, ?> redisTemplate(RedisConnectionFactory factory) {
        return buildObjectValueTemplate(factory, MyRedisSerializer.jackson2Json());
    }

    // ---- 模板 ②：JSON（含 @class） ----

    /**
     * JSON 模板，value 含 {@code @class} 类型元信息。
     * <p>
     * 注入方式：{@code @Qualifier("myJsonRedisTemplate")}
     */
    @Bean("myJsonRedisTemplate")
    public RedisTemplate<?, ?> myJsonRedisTemplate(RedisConnectionFactory factory) {
        return buildObjectValueTemplate(factory, RedisSerializer.json());
    }

    // ---- 模板 ③：全 String ----

    /**
     * 全 String 模板。
     * <p>
     * 注入方式：{@code @Qualifier("myStringRedisTemplate")}
     */
    @Bean("myStringRedisTemplate")
    public RedisTemplate<String, String> myStringRedisTemplate(RedisConnectionFactory factory) {
        StringRedisSerializer keySerializer = new StringRedisSerializer();

        RedisTemplate<String, String> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        template.setKeySerializer(keySerializer);
        template.setValueSerializer(keySerializer);
        template.setHashKeySerializer(keySerializer);
        template.setHashValueSerializer(keySerializer);
        template.afterPropertiesSet();
        return template;
    }

    // ---- 模板 ④：byte[] ----

    /**
     * 字节数组模板，value 用原生 {@code byte[]}，序列化完全由调用方控制。
     * <p>
     * 注入方式：{@code @Resource(name = "myBytesRedisTemplate")}
     */
    @Bean("myBytesRedisTemplate")
    public RedisTemplate<String, byte[]> myBytesRedisTemplate(RedisConnectionFactory factory) {
        StringRedisSerializer keySerializer = new StringRedisSerializer();
        RedisSerializer<byte[]> valueSerializer = RedisSerializer.byteArray();

        RedisTemplate<String, byte[]> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        template.setKeySerializer(keySerializer);
        template.setHashKeySerializer(keySerializer);
        template.setValueSerializer(valueSerializer);
        template.setHashValueSerializer(valueSerializer);
        template.afterPropertiesSet();
        return template;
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
