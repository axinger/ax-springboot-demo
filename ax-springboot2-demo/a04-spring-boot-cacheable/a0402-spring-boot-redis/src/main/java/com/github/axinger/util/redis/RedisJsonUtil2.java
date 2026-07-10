package com.github.axinger.util.redis;

import cn.hutool.core.collection.ListUtil;
import com.axing.common.json.util.JsonUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Redis JSON 工具 — String/对象 自动 JSON 序列化 + Hash/List/Set 操作
 *
 * <pre>{@code
 * // === 简单存取 ===
 * util.set("key", student);
 * Student s = util.get("key", Student.class);
 *
 * // === 泛型存取 ===
 * List<Student> list = util.get("key", new TypeReference<List<Student>>() {});
 *
 * // === Hash ===
 * util.hSet("user:1", "name", "张三");
 * util.hSet("user:1", "profile", student);
 *
 * // === List ===
 * util.lPush("queue", task);
 * Task t = util.lPop("queue", Task.class);
 * }</pre>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisJsonUtil2 {

    private final StringRedisTemplate redis;

    // ==================== 内部方法 ====================

    /**
     * 序列化 — 对象→JSON, 字符串原样
     */
    private String toJson(Object value) {
        return value instanceof String ? (String) value : JsonUtil.DEFAULT.toJson(value);
    }

    /**
     * 反序列化 — JSON→对象, String/Enum 特殊处理
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private <T> T fromJson(String json, Class<T> type) {
        if (json == null) return null;
        if (type == String.class) return type.cast(json);
        if (type.isEnum()) {
            // setString 存 "ACTIVE", JsonUtil.DEFAULT.toJson 存 "\"PENDING\"", 两者都需兼容
            String name = json.startsWith("\"") && json.endsWith("\"")
                    ? json.substring(1, json.length() - 1) : json;
            return (T) Enum.valueOf((Class<Enum>) type, name);
        }
        return JsonUtil.DEFAULT.toBean(json, type);
    }

    private <T> T fromJson(String json, TypeReference<T> typeRef) {
        if (json == null) return null;
        return JsonUtil.DEFAULT.toBean(json, typeRef);
    }

    // ==================== Key 操作 ====================

    public boolean expire(String key, long seconds) {
        return Boolean.TRUE.equals(redis.expire(key, seconds, TimeUnit.SECONDS));
    }

    public long getExpire(String key) {
        return redis.getExpire(key, TimeUnit.SECONDS);
    }

    public boolean hasKey(String key) {
        return Boolean.TRUE.equals(redis.hasKey(key));
    }

    public boolean del(String... keys) {
        if (keys == null || keys.length == 0) return false;
        return keys.length == 1
                ? Boolean.TRUE.equals(redis.delete(keys[0]))
                : redis.delete(ListUtil.toList(keys)) > 0;
    }

    public Long delKeys(Set<String> keys) {
        return redis.delete(keys);
    }

    public Long delPattern(String pattern) {
        Set<String> keys = redis.keys(pattern);
        return keys == null || keys.isEmpty() ? 0L : redis.delete(keys);
    }

    public Set<String> keys(String pattern) {
        return pattern == null ? null : redis.keys(pattern);
    }

    // ==================== String / Object ====================

    public String getString(String key) {
        return key == null ? null : redis.opsForValue().get(key);
    }

    public <T> T get(String key, Class<T> type) {
        if (key == null) return null;
        return fromJson(redis.opsForValue().get(key), type);
    }

    public <T> T get(String key, TypeReference<T> typeRef) {
        if (key == null) return null;
        return fromJson(redis.opsForValue().get(key), typeRef);
    }

    public boolean setString(String key, String value) {
        try {
            redis.opsForValue().set(key, value);
            return true;
        } catch (Exception e) {
            log.error("setString error", e);
            return false;
        }
    }

    public boolean set(String key, Object value) {
        try {
            redis.opsForValue().set(key, toJson(value));
            return true;
        } catch (Exception e) {
            log.error("set error", e);
            return false;
        }
    }

    public boolean set(String key, Object value, long timeout, TimeUnit unit) {
        try {
            redis.opsForValue().set(key, toJson(value), timeout, unit);
            return true;
        } catch (Exception e) {
            log.error("set ttl error", e);
            return false;
        }
    }

    public boolean set(String key, Object value, long seconds) {
        return seconds > 0 ? set(key, value, seconds, TimeUnit.SECONDS) : set(key, value);
    }

    public Boolean setNX(String key, String value, long millis) {
        try {
            return redis.opsForValue().setIfAbsent(key, value, millis, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            log.error("setNX error", e);
            return false;
        }
    }

    public Long incr(String key, long delta) {
        if (delta < 0) throw new IllegalArgumentException("delta must > 0");
        return redis.opsForValue().increment(key, delta);
    }

    public Long decr(String key, long delta) {
        if (delta < 0) throw new IllegalArgumentException("delta must > 0");
        return redis.opsForValue().increment(key, -delta);
    }

    // ==================== Hash ====================

    public String hGetString(String key, String field) {
        Object v = redis.opsForHash().get(key, field);
        return v == null ? null : v.toString();
    }

    public <T> T hGet(String key, String field, Class<T> type) {
        Object v = redis.opsForHash().get(key, field);
        return v == null ? null : fromJson(v.toString(), type);
    }

    public Map<Object, Object> hGetAll(String key) {
        return redis.opsForHash().entries(key);
    }

    public <T> Map<String, T> hGetAll(String key, Class<T> elementType) {
        Map<Object, Object> entries = redis.opsForHash().entries(key);
        Map<String, T> result = new HashMap<>();
        entries.forEach((k, v) -> {
            try {
                result.put(k.toString(), elementType == String.class
                        ? elementType.cast(v.toString()) : JsonUtil.DEFAULT.toBean(v.toString(), elementType));
            } catch (Exception e) {
                log.error("hGetAll parse error: {}", k, e);
            }
        });
        return result;
    }

    public List<String> hGetList(String key, String field) {
        Object v = redis.opsForHash().get(key, field);
        return v == null ? null : JsonUtil.DEFAULT.toBeanList(v.toString(), String.class);
    }

    public <T> List<T> hGetList(String key, String field, Class<T> elementType) {
        Object v = redis.opsForHash().get(key, field);
        return v == null ? null : JsonUtil.DEFAULT.toBeanList(v.toString(), elementType);
    }

    public <T> T hGetObject(String key, String field, TypeReference<T> typeRef) {
        Object v = redis.opsForHash().get(key, field);
        return v == null ? null : JsonUtil.DEFAULT.toBean(v.toString(), typeRef);
    }

    public boolean hSet(String key, String field, Object value) {
        try {
            redis.opsForHash().put(key, field, toJson(value));
            return true;
        } catch (Exception e) {
            log.error("hSet error", e);
            return false;
        }
    }

    public boolean hSetAll(String key, Map<String, Object> map) {
        try {
            Map<String, String> jsonMap = new HashMap<>();
            map.forEach((k, v) -> jsonMap.put(k, toJson(v)));
            redis.opsForHash().putAll(key, jsonMap);
            return true;
        } catch (Exception e) {
            log.error("hSetAll error", e);
            return false;
        }
    }

    public boolean hSetAll(String key, Map<String, Object> map, long seconds) {
        hSetAll(key, map);
        if (seconds > 0) expire(key, seconds);
        return true;
    }

    public Long hDel(String key, Object... fields) {
        return redis.opsForHash().delete(key, fields);
    }

    public boolean hDelAll(String key) {
        return Boolean.TRUE.equals(redis.delete(key));
    }

    public boolean hExists(String key, String field) {
        return redis.opsForHash().hasKey(key, field);
    }

    public double hIncrBy(String key, String field, double delta) {
        return redis.opsForHash().increment(key, field, delta);
    }

    public double hDecrBy(String key, String field, double delta) {
        return redis.opsForHash().increment(key, field, -delta);
    }

    // ==================== List ====================

    public Long lSize(String key) {
        return redis.opsForList().size(key);
    }

    public String lIndex(String key, long index) {
        return redis.opsForList().index(key, index);
    }

    public <T> T lIndex(String key, long index, Class<T> type) {
        return fromJson(redis.opsForList().index(key, index), type);
    }

    public boolean lPush(String key, Object value) {
        try {
            redis.opsForList().rightPush(key, toJson(value));
            return true;
        } catch (Exception e) {
            log.error("lPush error", e);
            return false;
        }
    }

    public boolean lPush(String key, Object value, long seconds) {
        lPush(key, value);
        if (seconds > 0) expire(key, seconds);
        return true;
    }

    public boolean lPushAll(String key, List<?> list) {
        try {
            redis.opsForList().rightPushAll(key,
                    list.stream().map(this::toJson).toArray(String[]::new));
            return true;
        } catch (Exception e) {
            log.error("lPushAll error", e);
            return false;
        }
    }

    public boolean lPushAll(String key, List<?> list, long seconds) {
        lPushAll(key, list);
        if (seconds > 0) expire(key, seconds);
        return true;
    }

    public boolean lSet(String key, long index, Object value) {
        try {
            redis.opsForList().set(key, index, toJson(value));
            return true;
        } catch (Exception e) {
            log.error("lSet error", e);
            return false;
        }
    }

    public Long lRemove(String key, long count, String value) {
        return redis.opsForList().remove(key, count, value);
    }

    public String lPop(String key) {
        return redis.opsForList().leftPop(key);
    }

    public <T> T lPop(String key, Class<T> type) {
        return fromJson(redis.opsForList().leftPop(key), type);
    }

    public String rPop(String key) {
        return redis.opsForList().rightPop(key);
    }

    public <T> T rPop(String key, Class<T> type) {
        return fromJson(redis.opsForList().rightPop(key), type);
    }

    // ==================== Set ====================

    public Boolean sHasKey(String key, String member) {
        return redis.opsForSet().isMember(key, member);
    }

    public Long sAdd(String key, String... members) {
        return redis.opsForSet().add(key, members);
    }

    public Long sAdd(String key, long seconds, String... members) {
        Long count = redis.opsForSet().add(key, members);
        if (seconds > 0) expire(key, seconds);
        return count;
    }

    public Long sSize(String key) {
        return redis.opsForSet().size(key);
    }

    public Long sRemove(String key, Object... members) {
        return redis.opsForSet().remove(key, members);
    }
}
