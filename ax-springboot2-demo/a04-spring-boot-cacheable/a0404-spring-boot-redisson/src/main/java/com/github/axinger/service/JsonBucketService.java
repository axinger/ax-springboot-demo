package com.github.axinger.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.redisson.api.RJsonBucket;
import org.redisson.api.RedissonClient;
import org.redisson.codec.JacksonCodec;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 纯 JSON 存取工具 — 自动注入 pureJsonObjectMapper, 一行存取
 *
 * <pre>{@code
 * // === 基本类型 — get/set 一行 ===
 * json.set("key", student);                    // 存任意对象
 * Student s = json.get("key", Student.class);  // 取回指定类型
 *
 * // === 泛型类型 — TypeReference 解决嵌套泛型 ===
 * json.set("key", list);                                    // 存 List<Student>
 * List<Student> list = json.get("key",
 *     new TypeReference<List<Student>>() {});               // 取回 — 泛型不丢失!
 *
 * // === TTL 过期时间 ===
 * json.bucket("key", Student.class).set(s, 10, TimeUnit.MINUTES);
 * }</pre>
 */
@Component
public class JsonBucketService {

    @Resource
    private RedissonClient redissonClient;

    @Resource
    private ObjectMapper pureJsonObjectMapper;

    // ========== set (存储) ==========

    /** 存任意对象 → Redis 纯 JSON */
    public <T> void set(String key, T obj) {
        if (obj == null) {
            redissonClient.<String>getBucket(key).set(null);
            return;
        }
        @SuppressWarnings("unchecked")
        Class<T> type = (Class<T>) obj.getClass();
        redissonClient.<T>getJsonBucket(key, new JacksonCodec<>(pureJsonObjectMapper, type)).set(obj);
    }

    // ========== get (取值) ==========

    /** Class 方式 — 简单类型和对象 */
    public <T> T get(String key, Class<T> type) {
        if (type == null) return null;
        return redissonClient.<T>getJsonBucket(key, new JacksonCodec<>(pureJsonObjectMapper, type)).get();
    }

    /** TypeReference 方式 — 泛型集合 (List<T>, Map<K,V> 等) */
    public <T> T get(String key, TypeReference<T> typeRef) {
        if (typeRef == null) return null;
        return redissonClient.<T>getJsonBucket(key, new JacksonCodec<>(pureJsonObjectMapper, typeRef)).get();
    }

    // ========== bucket (获取原始 Bucket 支持 TTL 等) ==========

    /** Class 方式 */
    public <T> RJsonBucket<T> bucket(String key, Class<T> type) {
        return redissonClient.<T>getJsonBucket(key, new JacksonCodec<>(pureJsonObjectMapper, type));
    }

    /** TypeReference 方式 */
    public <T> RJsonBucket<T> bucket(String key, TypeReference<T> typeRef) {
        return redissonClient.<T>getJsonBucket(key, new JacksonCodec<>(pureJsonObjectMapper, typeRef));
    }
}
