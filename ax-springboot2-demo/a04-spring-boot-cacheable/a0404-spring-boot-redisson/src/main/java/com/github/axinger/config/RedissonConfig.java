package com.github.axinger.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.codec.JsonJacksonCodec;
import org.redisson.config.Config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;

/**
 * Redisson 配置 — 读取 redisson.yml 连接参数, 自定义 Codec
 *
 * <h3>两种序列化方案:</h3>
 * <table border="1">
 *   <tr><th>方案</th><th>Redis 存储格式</th><th>说明</th></tr>
 *   <tr>
 *     <td>RBucket (JsonJacksonCodec)</td>
 *     <td>{@code {"@class":"...Student","id":1,"name":"张三"}}</td>
 *     <td>全局 codec, 所有类型通用, @class 保证类型安全</td>
 *   </tr>
 *   <tr>
 *     <td>RJsonBucket (JacksonCodec&lt;T&gt;)</td>
 *     <td>{@code {"id":1,"name":"张三","age":25,"dateTime":"2026-07-03T22:32:00"}}</td>
 *     <td>纯 JSON, 无 @class, 使用 pureJsonObjectMapper Bean</td>
 *   </tr>
 * </table>
 */
@Configuration
public class RedissonConfig {

    @Bean(destroyMethod = "shutdown")
    public RedissonClient redissonClient() throws IOException {
        Config config = Config.fromYAML(
                RedissonConfig.class.getClassLoader().getResource("redisson.yml")
        );

        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.deactivateDefaultTyping();

        config.setCodec(new JsonJacksonCodec(mapper));
        return Redisson.create(config);
    }

    /**
     * 纯 JSON ObjectMapper — 供 RJsonBucket + JacksonCodec&lt;T&gt; 使用
     *
     * <pre>
     * RJsonBucket&lt;Student&gt; bucket = redissonClient.getJsonBucket(
     *     "key", new JacksonCodec&lt;&gt;(Student.class, pureJsonObjectMapper)
     * );
     * bucket.set(student);  // Redis 中存纯 JSON, 无 @class
     * </pre>
     */
    @Bean
    public ObjectMapper pureJsonObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }
}
