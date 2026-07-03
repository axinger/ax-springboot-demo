package com.github.axinger.service;

import org.redisson.api.RJsonBucket;
import org.redisson.api.RedissonClient;
import org.redisson.codec.JacksonCodec;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 纯 JSON 存取工具 — 自动注入 pureJsonObjectMapper, 无需每次手动传
 *
 * <pre>
 * // 原来: 每次都要写 pureJsonObjectMapper + JacksonCodec
 * RJsonBucket&lt;Student&gt; b = redissonClient.getJsonBucket(
 *     "key", new JacksonCodec&lt;&gt;(pureJsonObjectMapper, Student.class)
 * );
 *
 * // 现在: get/set 都只要一行
 * jsonBucket.set("key", student);
 * Student s = jsonBucket.get("key", Student.class);
 * </pre>
 */
@Component
public class JsonBucketService {

    @Resource
    private RedissonClient redissonClient;

    @Resource
    private ObjectMapper pureJsonObjectMapper;

    public <T> void set(String key, T obj) {
        @SuppressWarnings("unchecked")
        Class<T> type = (Class<T>) obj.getClass();
        redissonClient.getJsonBucket(key, new JacksonCodec<>(pureJsonObjectMapper, type)).set(obj);
    }

    public <T> T get(String key, Class<T> type) {
        return redissonClient.getJsonBucket(key, new JacksonCodec<>(pureJsonObjectMapper, type)).get();
    }

    public <T> RJsonBucket<T> bucket(String key, Class<T> type) {
        return redissonClient.getJsonBucket(key, new JacksonCodec<>(pureJsonObjectMapper, type));
    }
}
