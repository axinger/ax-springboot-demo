package com.github.axinger.util;

import com.axing.common.json.util.JsonUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.*;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.*;

/**
 * 基于 JSON 序列化的 Redis 工具类。
 * <p>
 * 提供与 Spring Data Redis 类似的 {@code opsForXxx()} 链式调用方式，
 * 自动使用 Jackson 完成对象与 JSON 字符串之间的转换。
 *
 * <p><b>与同模块其他工具类的区别</b>：
 * <ul>
 *   <li>{@link RedisUtil} — 无 @class，强类型，需调用方显式指定类型</li>
 *   <li>{@link RedisString4JsonUtil} — 基于 {@code myStringRedisTemplate}，链式 opsForXxx() 风格，
 *       内部用 {@link com.axing.common.json.util.JsonUtil} 转换（当前类）</li>
 *   <li>{@link com.github.axinger.util.redis.RedisJsonUtil} — 基于 {@code StringRedisTemplate}，
 *       提供 Key/Hash/List/Set 四类操作，支持 {@link com.github.axinger.util.redis.TypeConverter} 扩展</li>
 * </ul>
 */
@Component
@Slf4j
public class RedisString4JsonUtil {

    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    private final JsonValueOperations valueOps;
    private final JsonListOperations listOps;
    private final JsonSetOperations setOps;
    private final JsonHashOperations hashOps;

    public RedisString4JsonUtil(@Qualifier("myStringRedisTemplate") RedisTemplate<String, String> redisTemplate,
                                ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.valueOps = new JsonValueOperations(redisTemplate.opsForValue());
        this.listOps = new JsonListOperations(redisTemplate.opsForList());
        this.setOps = new JsonSetOperations(redisTemplate.opsForSet());
        this.hashOps = new JsonHashOperations(redisTemplate.opsForHash());
    }

    public JsonValueOperations opsForValue() {
        return valueOps;
    }

    public JsonListOperations opsForList() {
        return listOps;
    }

    public JsonSetOperations opsForSet() {
        return setOps;
    }

    public JsonHashOperations opsForHash() {
        return hashOps;
    }

    // ---------------- 兼容原 API 的快捷方法 ----------------

    public <T> void set(String key, T value) {
        valueOps.set(key, value);
    }

    public <T> void set(String key, T value, Duration timeout) {
        valueOps.set(key, value, timeout);
    }

    public <T> T get(String key, Class<T> type) {
        return valueOps.get(key, type);
    }

    public <T> T get(String key, Class<T> type, T defaultValue) {
        return valueOps.get(key, type, defaultValue);
    }

    public <T> List<T> getList(String key, Class<T> elementType) {
        return valueOps.getList(key, elementType);
    }

    public <T> List<T> getList(String key, Class<T> elementType, List<T> defaultValue) {
        return valueOps.getList(key, elementType, defaultValue);
    }

    public <T> T get(String key, TypeReference<T> typeReference) {
        return valueOps.get(key, typeReference);
    }

    public <T> T get(String key, TypeReference<T> typeReference, T defaultValue) {
        return valueOps.get(key, typeReference, defaultValue);
    }

    public void delete(String... key) {
        if (key != null && key.length > 0) {
            if (key.length == 1) {
                redisTemplate.delete(key[0]);
            } else {
                redisTemplate.delete(Arrays.asList(key));
            }
        }
    }

    // ======================== 内部操作类 ========================

    /**
     * String 类型操作：对象整体以 JSON 字符串存储。
     */
    public class JsonValueOperations {

        private final ValueOperations<String, String> valueOperations;

        public JsonValueOperations(ValueOperations<String, String> valueOperations) {
            this.valueOperations = valueOperations;
        }

        public <T> void set(String key, T value) {
            set(key, value, null);
        }

        public <T> void set(String key, T value, Duration timeout) {
            if (key == null || value == null) {
                return;
            }
            try {
                String json = toJson(value);
                if (timeout != null) {
                    valueOperations.set(key, json, timeout);
                } else {
                    valueOperations.set(key, json);
                }
            } catch (Exception e) {
                log.error("Redis opsForValue.set failed for key: {}", key, e);
            }
        }

        public String get(String key) {
            return get(key, String.class, null);
        }

        public <T> T get(String key, Class<T> type) {
            return get(key, type, null);
        }

        public <T> T get(String key, Class<T> type, T defaultValue) {
            if (key == null) {
                return defaultValue;
            }
            try {
                String json = valueOperations.get(key);
                if (isBlank(json)) {
                    return defaultValue;
                }
                return fromJson(json, type);
            } catch (Exception e) {
                log.error("Redis opsForValue.get failed for key: {}, type: {}", key, type, e);
                return defaultValue;
            }
        }

        public <T> List<T> getList(String key, Class<T> elementType) {
            return getList(key, elementType, Collections.emptyList());
        }

        public <T> List<T> getList(String key, Class<T> elementType, List<T> defaultValue) {
            if (key == null) {
                return defaultValue;
            }
            try {
                String json = valueOperations.get(key);
                if (isBlank(json)) {
                    return defaultValue;
                }
                // ⚠️ 不能用 TypeReference<List<T>>()，类型擦除导致运行时 T 被擦除
                // 必须用 constructCollectionType 保留 elementType
                JavaType listType = objectMapper.getTypeFactory()
                        .constructCollectionType(List.class, elementType);
                return objectMapper.readValue(json, listType);
            } catch (Exception e) {
                log.error("Redis opsForValue.getList failed for key: {}, type: {}", key, elementType, e);
                return defaultValue;
            }
        }

        public <T> T get(String key, TypeReference<T> typeReference) {
            return get(key, typeReference, null);
        }

        public <T> T get(String key, TypeReference<T> typeReference, T defaultValue) {
            if (key == null) {
                return defaultValue;
            }
            try {
                String json = valueOperations.get(key);
                if (isBlank(json)) {
                    return defaultValue;
                }
                return fromJson(json, typeReference);
            } catch (Exception e) {
                log.error("Redis opsForValue.get failed for key: {}, type: {}", key, typeReference, e);
                return defaultValue;
            }
        }
    }

    /**
     * List 类型操作：每个元素以 JSON 字符串存储。
     */
    public class JsonListOperations {

        private final ListOperations<String, String> listOperations;

        public JsonListOperations(ListOperations<String, String> listOperations) {
            this.listOperations = listOperations;
        }

        public <T> Long leftPush(String key, T value) {
            if (key == null || value == null) {
                return null;
            }
            try {
                return listOperations.leftPush(key, toJson(value));
            } catch (Exception e) {
                log.error("Redis opsForList.leftPush failed for key: {}", key, e);
                return null;
            }
        }

        public <T> Long leftPushAll(String key, Collection<T> values) {
            if (key == null || values == null || values.isEmpty()) {
                return 0L;
            }
            try {
                return listOperations.leftPushAll(key, toJsonArray(values));
            } catch (Exception e) {
                log.error("Redis opsForList.leftPushAll failed for key: {}", key, e);
                return 0L;
            }
        }

        public <T> Long rightPush(String key, T value) {
            if (key == null || value == null) {
                return null;
            }
            try {
                return listOperations.rightPush(key, toJson(value));
            } catch (Exception e) {
                log.error("Redis opsForList.rightPush failed for key: {}", key, e);
                return null;
            }
        }

        public <T> Long rightPushAll(String key, Collection<T> values) {
            if (key == null || values == null || values.isEmpty()) {
                return 0L;
            }
            try {
                return listOperations.rightPushAll(key, toJsonArray(values));
            } catch (Exception e) {
                log.error("Redis opsForList.rightPushAll failed for key: {}", key, e);
                return 0L;
            }
        }

        public <T> List<T> range(String key, long start, long end, Class<T> elementType) {
            if (key == null) {
                return Collections.emptyList();
            }
            try {
                List<String> jsonList = listOperations.range(key, start, end);
                return fromJsonList(jsonList, elementType);
            } catch (Exception e) {
                log.error("Redis opsForList.range failed for key: {}", key, e);
                return Collections.emptyList();
            }
        }

        public <T> void set(String key, long index, T value) {
            if (key == null || value == null) {
                return;
            }
            try {
                listOperations.set(key, index, toJson(value));
            } catch (Exception e) {
                log.error("Redis opsForList.set failed for key: {}, index: {}", key, index, e);
            }
        }

        public <T> T index(String key, long index, Class<T> elementType) {
            if (key == null) {
                return null;
            }
            try {
                String json = listOperations.index(key, index);
                return isBlank(json) ? null : fromJson(json, elementType);
            } catch (Exception e) {
                log.error("Redis opsForList.index failed for key: {}, index: {}", key, index, e);
                return null;
            }
        }

        public <T> Long remove(String key, long count, T value) {
            if (key == null || value == null) {
                return 0L;
            }
            try {
                return listOperations.remove(key, count, toJson(value));
            } catch (Exception e) {
                log.error("Redis opsForList.remove failed for key: {}", key, e);
                return 0L;
            }
        }

        public Long size(String key) {
            if (key == null) {
                return 0L;
            }
            try {
                Long size = listOperations.size(key);
                return size == null ? 0L : size;
            } catch (Exception e) {
                log.error("Redis opsForList.size failed for key: {}", key, e);
                return 0L;
            }
        }
    }

    /**
     * Set 类型操作：每个元素以 JSON 字符串存储。
     */
    public class JsonSetOperations {

        private final SetOperations<String, String> setOperations;

        public JsonSetOperations(SetOperations<String, String> setOperations) {
            this.setOperations = setOperations;
        }

        public <T> Long add(String key, T... values) {
            if (key == null || values == null || values.length == 0) {
                return 0L;
            }
            try {
                return setOperations.add(key, toJsonArray(values));
            } catch (Exception e) {
                log.error("Redis opsForSet.add failed for key: {}", key, e);
                return 0L;
            }
        }

        public <T> Long addAll(String key, Collection<T> values) {
            if (key == null || values == null || values.isEmpty()) {
                return 0L;
            }
            try {
                return setOperations.add(key, toJsonArray(values));
            } catch (Exception e) {
                log.error("Redis opsForSet.addAll failed for key: {}", key, e);
                return 0L;
            }
        }

        public <T> Set<T> members(String key, Class<T> elementType) {
            if (key == null) {
                return Collections.emptySet();
            }
            try {
                Set<String> jsonSet = setOperations.members(key);
                return fromJsonSet(jsonSet, elementType);
            } catch (Exception e) {
                log.error("Redis opsForSet.members failed for key: {}", key, e);
                return Collections.emptySet();
            }
        }

        public <T> Boolean isMember(String key, T value) {
            if (key == null || value == null) {
                return false;
            }
            try {
                return setOperations.isMember(key, toJson(value));
            } catch (Exception e) {
                log.error("Redis opsForSet.isMember failed for key: {}", key, e);
                return false;
            }
        }

        public <T> Long remove(String key, T... values) {
            if (key == null || values == null || values.length == 0) {
                return 0L;
            }
            try {
                return setOperations.remove(key, (Object[]) toJsonArray(values));
            } catch (Exception e) {
                log.error("Redis opsForSet.remove failed for key: {}", key, e);
                return 0L;
            }
        }

        public Long size(String key) {
            if (key == null) {
                return 0L;
            }
            try {
                Long size = setOperations.size(key);
                return size == null ? 0L : size;
            } catch (Exception e) {
                log.error("Redis opsForSet.size failed for key: {}", key, e);
                return 0L;
            }
        }
    }

    /**
     * Hash 类型操作：field / value 均以 JSON 字符串存储。
     */
    public class JsonHashOperations {

        private final HashOperations<String, String, String> hashOperations;

        public JsonHashOperations(HashOperations<String, String, String> hashOperations) {
            this.hashOperations = hashOperations;
        }

        public <HK, HV> void put(String key, HK hashKey, HV value) {
            if (key == null || hashKey == null || value == null) {
                return;
            }
            try {
                hashOperations.put(key, toJson(hashKey), toJson(value));
            } catch (Exception e) {
                log.error("Redis opsForHash.put failed for key: {}, hashKey: {}", key, hashKey, e);
            }
        }

        public <HK, HV> void putAll(String key, Map<HK, HV> map) {
            if (key == null || map == null || map.isEmpty()) {
                return;
            }
            try {
                Map<String, String> jsonMap = new HashMap<>(map.size());
                for (Map.Entry<HK, HV> entry : map.entrySet()) {
                    if (entry.getKey() == null || entry.getValue() == null) {
                        continue;
                    }
                    jsonMap.put(toJson(entry.getKey()), toJson(entry.getValue()));
                }
                hashOperations.putAll(key, jsonMap);
            } catch (Exception e) {
                log.error("Redis opsForHash.putAll failed for key: {}", key, e);
            }
        }

        public <HK, HV> HV get(String key, HK hashKey, Class<HV> valueType) {
            if (key == null || hashKey == null) {
                return null;
            }
            try {
                String json = hashOperations.get(key, toJson(hashKey));
                return isBlank(json) ? null : fromJson(json, valueType);
            } catch (Exception e) {
                log.error("Redis opsForHash.get failed for key: {}, hashKey: {}", key, hashKey, e);
                return null;
            }
        }

        public <HK, HV> Map<HK, HV> entries(String key, Class<HK> keyType, Class<HV> valueType) {
            if (key == null) {
                return Collections.emptyMap();
            }
            try {
                Map<String, String> jsonMap = hashOperations.entries(key);
                if (jsonMap.isEmpty()) {
                    return Collections.emptyMap();
                }
                Map<HK, HV> result = new HashMap<>(jsonMap.size());
                for (Map.Entry<String, String> entry : jsonMap.entrySet()) {
                    HK k = fromJson(entry.getKey(), keyType);
                    HV v = fromJson(entry.getValue(), valueType);
                    result.put(k, v);
                }
                return result;
            } catch (Exception e) {
                log.error("Redis opsForHash.entries failed for key: {}", key, e);
                return Collections.emptyMap();
            }
        }

        public <HV> List<HV> values(String key, Class<HV> valueType) {
            if (key == null) {
                return Collections.emptyList();
            }
            try {
                List<String> jsonList = hashOperations.values(key);
                return fromJsonList(jsonList, valueType);
            } catch (Exception e) {
                log.error("Redis opsForHash.values failed for key: {}", key, e);
                return Collections.emptyList();
            }
        }

        public <HK> Set<HK> keys(String key, Class<HK> keyType) {
            if (key == null) {
                return Collections.emptySet();
            }
            try {
                Set<String> jsonSet = hashOperations.keys(key);
                return fromJsonSet(jsonSet, keyType);
            } catch (Exception e) {
                log.error("Redis opsForHash.keys failed for key: {}", key, e);
                return Collections.emptySet();
            }
        }

        @SafeVarargs
        public final <HK> Long delete(String key, HK... hashKeys) {
            if (key == null || hashKeys == null || hashKeys.length == 0) {
                return 0L;
            }
            try {
                return hashOperations.delete(key, (Object[]) toJsonArray(hashKeys));
            } catch (Exception e) {
                log.error("Redis opsForHash.delete failed for key: {}", key, e);
                return 0L;
            }
        }
    }

    // ======================== 通用 JSON 工具方法 ========================

    private String toJson(Object value) throws JsonProcessingException {
        if (value instanceof String stringVal) {
            return stringVal;
        }
        return JsonUtil.DEFAULT.toJson(value);
    }

//    private <T> T fromJson(String json, Class<T> type) throws JsonProcessingException {
//        return objectMapper.readValue(json, type);
//    }

    /**
     * 反序列化 — JSON→对象, String/Enum 特殊处理
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private <T> T fromJson(String json, Class<T> type) {
        if (json == null) {
            return null;
        }
        if (type == String.class) {
            return type.cast(json);
        }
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

    private String[] toJsonArray(Object[] values) throws JsonProcessingException {
        String[] result = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = toJson(values[i]);
        }
        return result;
    }

    private String[] toJsonArray(Collection<?> values) throws JsonProcessingException {
        String[] result = new String[values.size()];
        int i = 0;
        for (Object value : values) {
            result[i++] = toJson(value);
        }
        return result;
    }

    private <T> List<T> fromJsonList(List<String> jsonList, Class<T> elementType) throws JsonProcessingException {
        if (jsonList == null || jsonList.isEmpty()) {
            return Collections.emptyList();
        }
        List<T> result = new ArrayList<>(jsonList.size());
        for (String json : jsonList) {
            if (isBlank(json)) {
                continue;
            }
            result.add(fromJson(json, elementType));
        }
        return result;
    }

    private <T> Set<T> fromJsonSet(Set<String> jsonSet, Class<T> elementType) throws JsonProcessingException {
        if (jsonSet == null || jsonSet.isEmpty()) {
            return Collections.emptySet();
        }
        Set<T> result = new HashSet<>(jsonSet.size());
        for (String json : jsonSet) {
            if (isBlank(json)) {
                continue;
            }
            result.add(fromJson(json, elementType));
        }
        return result;
    }

    private boolean isBlank(String json) {
        return json == null || json.trim().isEmpty();
    }
}
