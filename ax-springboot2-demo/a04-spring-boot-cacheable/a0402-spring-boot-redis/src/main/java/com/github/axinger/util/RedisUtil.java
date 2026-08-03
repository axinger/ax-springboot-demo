package com.github.axinger.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 强类型 Redis 存取工具，无 {@code @class}。
 *
 * <p><b>定位</b>：适用于希望 Redis 中存储<b>干净 JSON</b>（不含 {@code @class}）的场景，
 * 类型信息由调用方显式传入，编译期即可捕获类型错误。
 * 支持 String / Hash / List 三种数据结构的强类型读写。
 *
 * <p><b>与同模块其他工具类的区别</b>：
 * <ul>
 *   <li>{@link RedisUtil}     — 无 @class，强类型，需调用方显式指定类型（当前类）</li>
 *   <li>{@link RedisString4JsonUtil} — 基于 {@code myStringRedisTemplate}，链式 opsForXxx() 风格，
 *       内部用 {@link com.axing.common.json.util.JsonUtil} 转换</li>
 *   <li>{@link com.github.axinger.util.redis.RedisJsonUtil} — 基于 {@code StringRedisTemplate}，
 *       提供 Key/Hash/List/Set 四类操作，支持 {@link com.github.axinger.util.redis.TypeConverter} 扩展</li>
 * </ul>
 *
 * <p><b>设计原则</b>：Redis 中只存裸 JSON（{@code {"id":1,"name":"jim"}}，不含 Java 方言的类型元数据），
 * 类型信息由<b>调用方</b>在读取时显式传入。写入时直接传入 POJO（
 * {@link org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer} 会负责序列化）。
 *
 * <h3>类型还原为什么需要两层</h3>
 * <ol>
 *   <li><b>反序列化层</b>：模板声明为 {@code RedisTemplate<String,Object>}，
 *       Jackson 读到 {@code Object.class} 时只能回退为通用容器
 *       （{@code LinkedHashMap} / {@code ArrayList} / 基本类型字面量）；</li>
 *   <li><b>重新绑定层</b>：通过 {@link ObjectMapper#convertValue(Object, Class)} /
 *       {@link ObjectMapper#convertValue(Object, TypeReference)} 把容器绑定到真正的 POJO 类型上。
 * </ol>
 *
 * <p>这样的好处：
 * <ul>
 *   <li>Redis 里是一段 <b>干净的 JSON</b>，可读、可跨语言消费、没有 Java 方言的 {@code @class} 字段；</li>
 *   <li>Java 侧取出来的 <b>类型完全由调用方保证</b>，编译期就能捕获类型错误。</li>
 * </ul>
 *
 * <h3>常见用法</h3>
 * <pre>{@code
 *   // 写入 —— 直接传 POJO
 *   typedRedis.set("user:1", user);
 *   typedRedis.set("user:list", List.of(user1, user2));
 *   typedRedis.hSet("user:hash", "u", user);
 *
 *   // 读取单对象 / POJO —— 用 Class
 *   User u = typedRedis.get("user:1", User.class);
 *
 *   // 读取泛型类型（List<X>, Map<K,V>, Page<X> 等） —— 用 TypeReference
 *   List<User> us  = typedRedis.get("user:list", new TypeReference<List<User>>(){});
 *
 *   // Hash
 *   User jim = typedRedis.hGet("user:hash", "u", User.class);
 *
 *   // List（全部取出）
 *   List<User> list = typedRedis.lRangeAll("user:lst", User.class);
 * }</pre>
 *
 * @see com.fasterxml.jackson.core.type.TypeReference
 * @see com.fasterxml.jackson.databind.ObjectMapper#convertValue
 */
@Component
@Slf4j
public class RedisUtil {

    /** Spring Boot {@code @Primary} 模板，key=String, value=Object */
    @Resource
    private RedisTemplate<String, Object> redis;

    /** 项目全局 ObjectMapper（必须已注册 JavaTimeModule，否则 LocalDateTime 等无法反序列化） */
    @Resource
    private ObjectMapper objectMapper;

    // ---------------------------------------------------------------------
    // 写入 —— 直接透传 POJO
    // ---------------------------------------------------------------------

    /**
     * String 类型写入。
     *
     * @param key    键
     * @param value  任意 POJO（Jackson 会序列化成 JSON 字节）
     */
    public void set(String key, Object value) {
        redis.opsForValue().set(key, value);
    }

    /**
     * String 类型写入并指定过期时间。
     *
     * @param key     键
     * @param value   任意 POJO
     * @param timeout 过期时长，如 {@code Duration.ofHours(1)}
     */
    public void set(String key, Object value, java.time.Duration timeout) {
        if (timeout != null) {
            redis.opsForValue().set(key, value, timeout);
        } else {
            redis.opsForValue().set(key, value);
        }
    }

    /**
     * Hash 单字段写入。
     *
     * @param key   键
     * @param field 字段名
     * @param value 任意 POJO（或基本类型）
     */
    public void hSet(String key, String field, Object value) {
        redis.opsForHash().put(key, field, value);
    }

    /**
     * Hash 多字段整体写入。
     *
     * @param key 键
     * @param map field → value（value 可以是 POJO 或基本类型）
     */
    public void hPutAll(String key, Map<String, ?> map) {
        redis.opsForHash().putAll(key, map);
    }

    /**
     * 删除 key。
     *
     * @param key 键
     * @return 是否成功删除（key 不存在时为 false）
     */
    public boolean delete(String key) {
        return redis.delete(key);
    }

    /**
     * List 右端批量写入。
     *
     * @param key    键
     * @param values POJO 列表（顺序保留）
     */
    public void rPushAll(String key, List<?> values) {
        // 必须展开：rightPushAll(K, V...) 遇 List<?> 经 Java 泛型擦除会把整体当 1 个元素推入。
        if (values == null || values.isEmpty()) {
            return;
        }
        redis.opsForList().rightPushAll(key, values.toArray(new Object[0]));
    }

    // ---------------------------------------------------------------------
    // 返回强类型的读取
    // ---------------------------------------------------------------------

    /**
     * String 类型读取，返回具体 POJO。
     *
     * <p>当 key 不存在时返回 {@code null}。
     *
     * @param key   键
     * @param type  POJO 的 Class，如 {@code User.class}
     * @param <T>   返回类型
     * @return 绑定后的 POJO，或 {@code null}
     */
    public <T> T get(String key, Class<T> type) {
        Object raw = redis.opsForValue().get(key);
        return raw == null ? null : objectMapper.convertValue(raw, type);
    }

    /**
     * String 类型读取，返回泛型类型（List&lt;X&gt;、Map&lt;K,V&gt; 等）。
     *
     * <p>当 key 不存在时返回 {@code null}。
     * <p>典型用法：
     * <pre>{@code
     *   List<User> us = typedRedis.get("user:list", new TypeReference<List<User>>(){});
     * }</pre>
     *
     * @param key   键
     * @param type  {@link TypeReference} 携带完整泛型信息
     * @param <T>   返回类型
     * @return 绑定后的泛型对象，或 {@code null}
     */
    public <T> T get(String key, TypeReference<T> type) {
        Object raw = redis.opsForValue().get(key);
        return raw == null ? null : objectMapper.convertValue(raw, type);
    }

    /**
     * Hash 单字段读取，返回具体 POJO。
     */
    public <T> T hGet(String key, String field, Class<T> type) {
        Object raw = redis.opsForHash().get(key, field);
        return raw == null ? null : objectMapper.convertValue(raw, type);
    }

    /**
     * Hash 单字段读取，返回泛型类型。
     */
    public <T> T hGet(String key, String field, TypeReference<T> type) {
        Object raw = redis.opsForHash().get(key, field);
        return raw == null ? null : objectMapper.convertValue(raw, type);
    }

    /**
     * Hash 整体读取（所有 field → value 整体反序列化为 {@code Map<K,V>}）。
     *
     * <p>注意：field 名总是 String；value 类型由调用方指定。
     *
     * @param key       键
     * @param valueType 每个 value 的类型 Class
     * @param <V>       value 类型
     * @return Map，空 hash 时返回空 Map（非 null）
     */
    public <V> Map<String, V> hGetAllAs(String key, Class<V> valueType) {
        Map<Object, Object> raw = redis.opsForHash().entries(key);
        if (raw.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, V> result = new java.util.LinkedHashMap<>();
        for (Map.Entry<Object, Object> e : raw.entrySet()) {
            String field = e.getKey().toString();
            V value = e.getValue() == null ? null : objectMapper.convertValue(e.getValue(), valueType);
            result.put(field, value);
        }
        return result;
    }

    /**
     * Hash 整体读取，value 为泛型（如 {@code List<User>}）。
     */
    public <V> Map<String, V> hGetAllAs(String key, TypeReference<V> valueType) {
        Map<Object, Object> raw = redis.opsForHash().entries(key);
        if (raw.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, V> result = new java.util.LinkedHashMap<>();
        for (Map.Entry<Object, Object> e : raw.entrySet()) {
            String field = e.getKey().toString();
            V value = e.getValue() == null ? null : objectMapper.convertValue(e.getValue(), valueType);
            result.put(field, value);
        }
        return result;
    }

    /**
     * List 全部读取，逐元素绑定到指定类型。
     *
     * <p>相比只用 {@link #get(String, TypeReference)} 取"List&lt;User&gt;"，
     * 本方法对每个元素单独调用 {@code convertValue}，
     * 在极端大列表下可避免一次性构建一棵过大的中间对象图 —— 但通常直接用
     * {@code get(key, new TypeReference<List<User>>(){})} 即可。
     *
     * @param key         键
     * @param elementType 元素类型
     * @param <T>         元素类型
     * @return List，空时返回空 List（非 null）
     */
    public <T> List<T> lRangeAll(String key, Class<T> elementType) {
        return lRange(key, 0, -1, elementType);
    }

    /**
     * List 区间读取，逐元素绑定到指定类型。
     *
     * @param key         键
     * @param start       起始索引（0-based）
     * @param end         结束索引，-1 表示直到末尾
     * @param elementType 元素类型
     * @param <T>         元素类型
     * @return List，空时返回空 List（非 null）
     */
    @SuppressWarnings("unchecked")
    public <T> List<T> lRange(String key, long start, long end, Class<T> elementType) {
        List<Object> raw = redis.opsForList().range(key, start, end);
        if (raw == null || raw.isEmpty()) {
            return Collections.emptyList();
        }
        return raw.stream()
                .filter(Objects::nonNull)
                .map(e -> objectMapper.convertValue(e, elementType))
                .toList();
    }

    /**
     * List 区间读取，元素为泛型（如 {@code List<Map<String,User>>}）。
     */
    @SuppressWarnings("unchecked")
    public <T> List<T> lRange(String key, long start, long end, TypeReference<T> elementType) {
        Object raw = redis.opsForList().range(key, start, end);
        if (raw == null || ((List<?>) raw).isEmpty()) {
            return Collections.emptyList();
        }
        List<Object> rawList = (List<Object>) raw;
        return rawList.stream()
                .filter(Objects::nonNull)
                .map(e -> objectMapper.convertValue(e, elementType))
                .toList();
    }

    /**
     * 以 {@link TypeReference} 类型读取 List（全部返回）。
     * <p>适合：List&lt;User&gt; 等简单场景；元素已经是单层 POJO 时可直接用该重载。
     */
    public <T> List<T> lRangeAll(String key, TypeReference<T> elementType) {
        return lRange(key, 0, -1, elementType);
    }
}
