package com.github.axinger.util.redis;

import cn.hutool.core.collection.ListUtil;
import com.axing.common.json.util.JsonUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Redis JSON 工具类 — 统一版。
 *
 * <p>所有 value 以 JSON 字符串存储（String/对象自动转换），支持 String / Hash / List / Set 操作。
 *
 * <p><b>与同模块其他工具类的区别</b>：
 * <ul>
 *   <li>{@link com.github.axinger.util.RedisUtil} — 无 @class，强类型，需调用方显式指定类型</li>
 *   <li>{@link com.github.axinger.util.RedisString4JsonUtil} — 基于 {@code myStringRedisTemplate}，
 *       链式 opsForXxx() 风格</li>
 *   <li>{@link RedisJsonUtil} — 基于 {@code StringRedisTemplate}，提供 Key/Hash/List/Set 四类操作，
 *       支持 {@link TypeConverter} 扩展（当前类，功能最完整）</li>
 * </ul>
 *
 * <h3>命名规则</h3>
 * <ul>
 *   <li>{@code get/set/delete/expire/hasKey} — Key 级别操作（无前缀）</li>
 *   <li>{@code stringGet/stringSet} — String 类型</li>
 *   <li>{@code hashGet/hashSet/hashDelete/...} — Hash 类型</li>
 *   <li>{@code listPush/listPop/listIndex/...} — List 类型</li>
 *   <li>{@code setAdd/setRemove/setContains/...} — Set 类型</li>
 * </ul>
 *
 * <h3>类型转换策略</h3>
 * <ol>
 *   <li>优先 {@code JsonUtil.toBean()} — 处理合法 JSON 格式</li>
 *   <li>失败回退到 {@link TypeConverterRegistry} — 处理纯字符串格式</li>
 * </ol>
 *
 * <h3>用法示例</h3>
 * <pre>{@code
 * redis.set("key", student);
 * Student s = redis.get("key", Student.class);
 *
 * redis.hashSet("user:1", "name", "张三");
 * redis.listPush("queue", task);
 * redis.setAdd("tags", "java", "redis");
 * }</pre>
 */
@Slf4j
@Component
public class RedisJsonUtil {

    private final StringRedisTemplate redis;

    /** 类型转换器注册中心 — 处理纯字符串格式（toBean 的补充兜底） */
    private final TypeConverterRegistry converterRegistry = TypeConverterRegistry.getInstance();

    public RedisJsonUtil(StringRedisTemplate stringRedisTemplate) {
        this.redis = stringRedisTemplate;
    }

    // ==================== Key 操作 ====================

    public boolean expire(String key, long seconds) {
        return Boolean.TRUE.equals(redis.expire(key, seconds, TimeUnit.SECONDS));
    }

    public long getExpire(String key) {
        return redis.getExpire(key, TimeUnit.SECONDS);
    }

    public boolean hasKey(String key) {
        return redis.hasKey(key);
    }

    public boolean delete(String... keys) {
        if (keys == null || keys.length == 0) {
            return false;
        }
        return keys.length == 1
                ? redis.delete(keys[0])
                : redis.delete(ListUtil.toList(keys)) > 0;
    }

    public long deleteKeys(Set<String> keys) {
        return keys == null || keys.isEmpty() ? 0L : redis.delete(keys);
    }

    public long deleteByPattern(String pattern) {
        Set<String> keys = redis.keys(pattern);
        return keys.isEmpty() ? 0L : redis.delete(keys);
    }

    public Set<String> keys(String pattern) {
        return pattern == null ? null : redis.keys(pattern);
    }

    // ==================== String / Object ====================

    /**
     * 获取原始字符串值（不反序列化）。
     */
    public String getString(String key) {
        return key == null ? null : redis.opsForValue().get(key);
    }

    /**
     * 获取对象（自动反序列化）。
     *
     * <p><b>返回值说明</b>：
     * <ul>
     *   <li>key 不存在 → 返回 {@code null}</li>
     *   <li>反序列化失败（JSON 损坏）→ 抛出 {@link RedisJsonException}</li>
     *   <li>Redis 连接异常 → 抛出 {@link RedisJsonException}</li>
     * </ul>
     *
     * @return 反序列化后的对象，或 {@code null}（key 不存在）
     * @throws RedisJsonException 反序列化失败或 Redis 访问异常
     */
    public <T> T get(String key, Class<T> type) {
        if (key == null) {
            return null;
        }
        try {
            return convertValue(redis.opsForValue().get(key), type);
        } catch (RedisJsonException e) {
            throw e; // 自定义异常直接抛出
        } catch (Exception e) {
            throw new RedisJsonException("Redis get failed: key=" + key + ", type=" + type.getName(), e);
        }
    }

    /**
     * 获取泛型对象（List&lt;X&gt;、Map&lt;K,V&gt; 等）。
     * 示例：{@code get("key", new TypeReference<List<User>>(){})}
     *
     * @return 反序列化后的对象，或 {@code null}（key 不存在）
     * @throws RedisJsonException 反序列化失败或 Redis 访问异常
     */
    public <T> T get(String key, TypeReference<T> typeRef) {
        if (key == null) {
            return null;
        }
        try {
            return convertValue(redis.opsForValue().get(key), typeRef);
        } catch (RedisJsonException e) {
            throw e;
        } catch (Exception e) {
            throw new RedisJsonException("Redis get(TypeReference) failed: key=" + key, e);
        }
    }

    /**
     * 安全获取（不抛异常）。
     * 适合"有就用，没有就算"的场景。
     *
     * @return 反序列化后的对象，或 {@code null}（key 不存在 / 反序列化失败）
     */
    public <T> T getQuietly(String key, Class<T> type) {
        try {
            return get(key, type);
        } catch (RedisJsonException e) {
            log.error("getQuietly failed: key={}, type={}", key, type.getName(), e);
            return null;
        }
    }

    /**
     * 存入字符串（原样存储）。
     */
    public boolean setString(String key, String value) {
        try {
            redis.opsForValue().set(key, value);
            return true;
        } catch (Exception e) {
            log.error("setString error", e);
            return false;
        }
    }

    /**
     * 存入对象（自动 JSON 序列化）。
     */
    public boolean set(String key, Object value) {
        if (key == null || value == null) {
            return false;
        }
        try {
            redis.opsForValue().set(key, toJson(value));
            return true;
        } catch (Exception e) {
            log.error("set error", e);
            return false;
        }
    }

    public boolean set(String key, Object value, long timeout, TimeUnit unit) {
        if (key == null || value == null) {
            return false;
        }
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

    public Boolean setIfAbsent(String key, String value, long millis) {
        try {
            return redis.opsForValue().setIfAbsent(key, value, millis, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            log.error("setIfAbsent error", e);
            return false;
        }
    }

    public long increment(String key, long delta) {
        if (delta < 0) {
            throw new IllegalArgumentException("delta must > 0");
        }
        return redis.opsForValue().increment(key, delta);
    }

    public long decrement(String key, long delta) {
        if (delta < 0) {
            throw new IllegalArgumentException("delta must > 0");
        }
        return redis.opsForValue().increment(key, -delta);
    }

    // ==================== Hash ====================

    /**
     * 获取 Hash 字段的字符串值（不反序列化）。
     */
    public String hashGetString(String key, String field) {
        Object v = redis.opsForHash().get(key, field);
        return v == null ? null : v.toString();
    }

    /**
     * 获取 Hash 字段的对象值（自动反序列化）。
     */
    public <T> T hashGet(String key, String field, Class<T> type) {
        Object v = redis.opsForHash().get(key, field);
        return v == null ? null : convertValue(v.toString(), type);
    }

    /**
     * 获取 Hash 字段的泛型对象（如 List&lt;X&gt;）。
     */
    public <T> T hashGet(String key, String field, TypeReference<T> typeRef) {
        Object v = redis.opsForHash().get(key, field);
        return v == null ? null : convertValue(v.toString(), typeRef);
    }

    /**
     * 获取 Hash 字段的 List 值。
     */
    public <T> List<T> hashGetList(String key, String field, Class<T> elementType) {
        Object v = redis.opsForHash().get(key, field);
        return v == null ? null : JsonUtil.DEFAULT.toBeanList(v.toString(), elementType);
    }

    /**
     * 获取整个 Hash（原始 Map，不反序列化 value）。
     */
    public Map<Object, Object> hashGetAll(String key) {
        return redis.opsForHash().entries(key);
    }

    /**
     * 获取整个 Hash（value 自动反序列化为指定类型）。
     */
    public <T> Map<String, T> hashGetAll(String key, Class<T> valueType) {
        Map<Object, Object> entries = redis.opsForHash().entries(key);
        if (entries == null || entries.isEmpty()) {
            return new HashMap<>();
        }
        Map<String, T> result = new HashMap<>(entries.size());
        for (Map.Entry<Object, Object> e : entries.entrySet()) {
            result.put(e.getKey().toString(), convertValue(e.getValue().toString(), valueType));
        }
        return result;
    }

    /**
     * 写入单个 Hash 字段。
     */
    public boolean hashSet(String key, String field, Object value) {
        try {
            redis.opsForHash().put(key, field, toJson(value));
            return true;
        } catch (Exception e) {
            log.error("hashSet error", e);
            return false;
        }
    }

    /**
     * 批量写入 Hash 字段。
     */
    public boolean hashSetAll(String key, Map<String, Object> map) {
        try {
            Map<String, String> jsonMap = new HashMap<>(map.size());
            map.forEach((k, v) -> jsonMap.put(k, toJson(v)));
            redis.opsForHash().putAll(key, jsonMap);
            return true;
        } catch (Exception e) {
            log.error("hashSetAll error", e);
            return false;
        }
    }

    /**
     * 批量写入 Hash 字段并设置过期时间。
     */
    public boolean hashSetAll(String key, Map<String, Object> map, long seconds) {
        hashSetAll(key, map);
        if (seconds > 0) {
            expire(key, seconds);
        }
        return true;
    }

    /**
     * 删除 Hash 的一个或多个字段。
     *
     * @return 成功删除的字段数，Redis 异常时返回 0
     */
    public long hashDelete(String key, Object... fields) {
        try {
            return redis.opsForHash().delete(key, fields);
        } catch (Exception e) {
            log.error("hashDelete error: key={}", key, e);
            return 0L;
        }
    }

    /**
     * 删除整个 Hash。
     */
    public boolean hashDeleteAll(String key) {
        try {
            return Boolean.TRUE.equals(redis.delete(key));
        } catch (Exception e) {
            log.error("hashDeleteAll error: key={}", key, e);
            return false;
        }
    }

    /**
     * 判断 Hash 字段是否存在。
     */
    public boolean hashExists(String key, String field) {
        try {
            return redis.opsForHash().hasKey(key, field);
        } catch (Exception e) {
            log.error("hashExists error: key={}, field={}", key, field, e);
            return false;
        }
    }

    /**
     * Hash 字段值递增。
     *
     * @return 递增后的值，Redis 异常时返回 0
     */
    public double hashIncrement(String key, String field, double delta) {
        try {
            return redis.opsForHash().increment(key, field, delta);
        } catch (Exception e) {
            log.error("hashIncrement error: key={}, field={}", key, field, e);
            return 0;
        }
    }

    /**
     * Hash 字段值递减。
     */
    public double hashDecrement(String key, String field, double delta) {
        try {
            return redis.opsForHash().increment(key, field, -delta);
        } catch (Exception e) {
            log.error("hashDecrement error: key={}, field={}", key, field, e);
            return 0;
        }
    }

    // ==================== List ====================

    /**
     * 获取 List 长度。
     */
    public long listSize(String key) {
        return redis.opsForList().size(key);
    }

    /**
     * 获取 List 指定索引的字符串值。
     */
    public String listGet(String key, long index) {
        return redis.opsForList().index(key, index);
    }

    /**
     * 获取 List 指定索引的对象值（自动反序列化）。
     */
    public <T> T listGet(String key, long index, Class<T> type) {
        return convertValue(redis.opsForList().index(key, index), type);
    }

    /**
     * 从左边插入元素。
     */
    public boolean listLeftPush(String key, Object value) {
        try {
            redis.opsForList().leftPush(key, toJson(value));
            return true;
        } catch (Exception e) {
            log.error("listLeftPush error", e);
            return false;
        }
    }

    public boolean listLeftPush(String key, Object value, long seconds) {
        listLeftPush(key, value);
        if (seconds > 0) {
            expire(key, seconds);
        }
        return true;
    }

    public boolean listLeftPushAll(String key, List<?> list) {
        try {
            String[] arr = list.stream().map(this::toJson).toArray(String[]::new);
            redis.opsForList().leftPushAll(key, arr);
            return true;
        } catch (Exception e) {
            log.error("listLeftPushAll error", e);
            return false;
        }
    }

    /**
     * 从右边追加元素。
     */
    public boolean listRightPush(String key, Object value) {
        try {
            redis.opsForList().rightPush(key, toJson(value));
            return true;
        } catch (Exception e) {
            log.error("listRightPush error", e);
            return false;
        }
    }

    public boolean listRightPush(String key, Object value, long seconds) {
        listRightPush(key, value);
        if (seconds > 0) {
            expire(key, seconds);
        }
        return true;
    }

    public boolean listRightPushAll(String key, List<?> list) {
        try {
            String[] arr = list.stream().map(this::toJson).toArray(String[]::new);
            redis.opsForList().rightPushAll(key, arr);
            return true;
        } catch (Exception e) {
            log.error("listRightPushAll error", e);
            return false;
        }
    }

    /**
     * 修改 List 指定索引的元素。
     */
    public boolean listSet(String key, long index, Object value) {
        try {
            redis.opsForList().set(key, index, toJson(value));
            return true;
        } catch (Exception e) {
            log.error("listSet error", e);
            return false;
        }
    }

    /**
     * 删除 List 中指定数量的匹配元素。
     */
    public long listRemove(String key, long count, Object value) {
        try {
            return redis.opsForList().remove(key, count, toJson(value));
        } catch (Exception e) {
            log.error("listRemove error", e);
            return 0L;
        }
    }

    /**
     * 从左边弹出元素（返回字符串）。
     */
    public String listLeftPop(String key) {
        return redis.opsForList().leftPop(key);
    }

    /**
     * 从左边弹出元素（自动反序列化）。
     */
    public <T> T listLeftPop(String key, Class<T> type) {
        return convertValue(redis.opsForList().leftPop(key), type);
    }

    /**
     * 从右边弹出元素（返回字符串）。
     */
    public String listRightPop(String key) {
        return redis.opsForList().rightPop(key);
    }

    /**
     * 从右边弹出元素（自动反序列化）。
     */
    public <T> T listRightPop(String key, Class<T> type) {
        return convertValue(redis.opsForList().rightPop(key), type);
    }

    // ==================== Set ====================

    /**
     * 判断元素是否在 Set 中。
     */
    public boolean setContains(String key, Object member) {
        try {
            return redis.opsForSet().isMember(key, toJson(member));
        } catch (Exception e) {
            log.error("setContains error", e);
            return false;
        }
    }

    /**
     * 向 Set 添加元素。
     */
    public long setAdd(String key, Object... members) {
        try {
            return redis.opsForSet().add(key, toJsonArray(members));
        } catch (Exception e) {
            log.error("setAdd error", e);
            return 0L;
        }
    }

    public long setAdd(String key, long seconds, Object... members) {
        long count = setAdd(key, members);
        if (seconds > 0) {
            expire(key, seconds);
        }
        return count;
    }

    /**
     * 获取 Set 元素个数。
     */
    public long setSize(String key) {
        try {
            return redis.opsForSet().size(key);
        } catch (Exception e) {
            log.error("setSize error: key={}", key, e);
            return 0L;
        }
    }

    /**
     * 从 Set 移除元素。
     */
    public long setRemove(String key, Object... members) {
        try {
            return redis.opsForSet().remove(key, (Object[]) toJsonArray(members));
        } catch (Exception e) {
            log.error("setRemove error", e);
            return 0L;
        }
    }

    // ==================== 自定义转换器 ====================

    /**
     * 注册自定义类型转换器。
     */
    public <T> void registerConverter(TypeConverter<T> converter) {
        converterRegistry.register(converter);
    }

    // ==================== 内部转换方法 ====================

    @SuppressWarnings({"unchecked", "rawtypes"})
    private <T> T convertValue(String value, Class<T> type) {
        if (value == null) {
            return null;
        }
        if (type == String.class) {
            return type.cast(value);
        }
        if (type.isEnum()) {
            String name = value.startsWith("\"") && value.endsWith("\"")
                    ? value.substring(1, value.length() - 1)
                    : value;
            try {
                return (T) Enum.valueOf((Class<Enum>) type, name);
            } catch (IllegalArgumentException e) {
                throw new RedisJsonException("枚举转换失败: value=" + value + ", enumType=" + type.getSimpleName(), e);
            }
        }
        // 优先 toBean（处理合法 JSON 格式）
        try {
            return JsonUtil.DEFAULT.toBean(value, type);
        } catch (Exception e) {
            log.debug("toBean 失败，尝试注册中心: valueType={}, value={}", type.getSimpleName(), value);
        }
        // 回退到注册中心（处理纯字符串格式）
        TypeConverter<T> converter = converterRegistry.getConverter(type);
        if (converter != null) {
            try {
                return converter.convert(value);
            } catch (Exception e) {
                log.debug("注册中心转换也失败: valueType={}, value={}", type.getSimpleName(), value);
            }
        }
        // 所有转换方式都失败
        throw new RedisJsonException("类型转换失败: valueType=" + type.getSimpleName() + ", value=" + value);
    }

    private <T> T convertValue(String json, TypeReference<T> typeRef) {
        if (json == null) {
            return null;
        }
        try {
            return JsonUtil.DEFAULT.toBean(json, typeRef);
        } catch (Exception e) {
            throw new RedisJsonException("泛型反序列化失败: type=" + typeRef.getType(), e);
        }
    }

    // ==================== 序列化工具 ====================

    private String toJson(Object value) {
        return value instanceof String ? (String) value : JsonUtil.DEFAULT.toJson(value);
    }

    private String[] toJsonArray(Object[] values) {
        String[] result = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = toJson(values[i]);
        }
        return result;
    }
}
