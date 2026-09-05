package com.github.axinger.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class RedisTemplateConfig {


    public static final String myBytesRedisTemplate = "myBytesRedisTemplate";
    public static final String myStringRedisTemplate = "myStringRedisTemplate";
    public static final String myJsonRedisTemplate = "myJsonRedisTemplate";
    public static final String myKryoRedisTemplate = "myKryoRedisTemplate";
    public static final String redisTemplateUser = "redisTemplateUser";
    public static final String redisTemplateOrder = "redisTemplateOrder";

    /**
     * 默认模板，{@code @Primary}。
     * <p>
     * value 使用不含类型信息的 {@link org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer}。
     * 注入时若未指定 {@code @Qualifier}，默认绑定到此 bean。
     * <p>
     * 返回类型声明为 {@code RedisTemplate<String, Object>}（而非 {@code <String, ?>}），
     * 使 {@code @Primary} 对 {@code RedisTemplate<String, Object>} 注入点生效，
     * 避免与 {@code myJsonRedisTemplate}/{@code myKryoRedisTemplate} 产生歧义。
     */
    @Bean
    @Primary
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        return buildObjectValueTemplate(factory, MyRedisSerializer.jackson2Json());
    }

    // ---- 模板 ②：JSON（含 @class） ----

    /**
     * JSON 模板，value 含 {@code @class} 类型元信息。
     * <p>
     * 使用 （等价于 {@link org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer}），
     * 序列化结果包含 {@code @class} 类型元信息，反序列化时自动还原原始运行时类型。
     * <p>
     * 注入方式：{@code @Qualifier("myJsonRedisTemplate")}
     *
     * @param factory Redis 连接工厂
     * @return 配置完成的 RedisTemplate，value 类型为 Object
     */
    @Bean(name = myJsonRedisTemplate)
    public RedisTemplate<String, Object> myJsonRedisTemplate(RedisConnectionFactory factory) {
        return buildObjectValueTemplate(factory, RedisSerializer.json());
    }


    /**
     * 全 String 模板。内部就是Bytes方式
     * <p>
     * 注入方式：{@code @Qualifier("myStringRedisTemplate")}
     */
    @Bean(name = myStringRedisTemplate)
    public RedisTemplate<String, String> myStringRedisTemplate(RedisConnectionFactory factory) {
        return buildObjectValueTemplate(factory, RedisSerializer.string());
    }


    /**
     * 字节数组模板，value 用原生 {@code byte[]}，序列化完全由调用方控制。
     * <p>
     * 注入方式：{@code @Resource(name = "myBytesRedisTemplate")}
     */
    @Bean(name = myBytesRedisTemplate)
    public RedisTemplate<String, byte[]> myBytesRedisTemplate(RedisConnectionFactory factory) {
        return buildObjectValueTemplate(factory, RedisSerializer.byteArray());
    }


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
    private static <T> RedisTemplate<String, T> buildObjectValueTemplate(RedisConnectionFactory factory, RedisSerializer<T> valueSerializer) {

        RedisSerializer<String> key = RedisSerializer.string();

        RedisTemplate<String, T> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        template.setKeySerializer(key);
        template.setHashKeySerializer(key);
        template.setValueSerializer(valueSerializer);
        template.setHashValueSerializer(valueSerializer);
        template.afterPropertiesSet();
        return template;
    }
}
