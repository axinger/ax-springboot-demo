package com.github.axinger;

import com.github.axinger.model.Order;
import com.github.axinger.model.User;
import com.github.axinger.util.TypedRedis;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@SpringBootTest
public class TypedRedisTests {

    @Autowired
    private TypedRedis typedRedis;

    /** 用同一个 RedisConnectionFactory 组装一个"窥探者"——直接读原始字节，验证 Redis 中确实没有 @class */
    @Resource
    private RedisConnectionFactory connectionFactory;

    private RedisTemplate<String, byte[]> peek;

    @PostConstruct
    void initPeek() {
        peek = new RedisTemplate<>();
        peek.setConnectionFactory(connectionFactory);
        StringRedisSerializer s = new StringRedisSerializer();
        peek.setKeySerializer(s);
        peek.setHashKeySerializer(s);
        peek.setValueSerializer(org.springframework.data.redis.serializer.RedisSerializer.byteArray());
        peek.setHashValueSerializer(org.springframework.data.redis.serializer.RedisSerializer.byteArray());
        peek.afterPropertiesSet();
    }

    private String peekString(String key) {
        byte[] raw = peek.opsForValue().get(key);
        return raw == null ? null : new String(raw, StandardCharsets.UTF_8);
    }

    private User.Book book(int id) {
        return User.Book.builder().id(id).name("海底两万里").build();
    }

    private User user(int id) {
        return User.builder()
                .id(id).name("user" + id).age(20 + id)
                .date(new Date())
                .updateTime(LocalDateTime.now())
                .books(List.of(book(1)))
                .build();
    }

    // ---------------------------------------------------------------------
    // String：单对象 + 泛型
    // ---------------------------------------------------------------------

    @Test
    void test_string_pojo() {
        String key = "typed:test:string:pojo";
        typedRedis.delete(key);
        typedRedis.set(key, user(1), Duration.ofMinutes(5));

        // ★ 验证：Redis 中的裸 JSON 不含 @class
        String rawJson = peekString(key);
        log.info("[{}] rawJson = {}", key, rawJson);
        Assertions.assertNotNull(rawJson);
        Assertions.assertFalse(rawJson.contains("@class"),
                "Redis 中不应包含 @class（我们使用无类型序列化器）");

        // ★ 读取：直接 POJO
        User u = typedRedis.get(key, User.class);
        log.info("[{}] read as User = {}", key, u);
        Assertions.assertNotNull(u);
        Assertions.assertEquals(1, u.getId());
        Assertions.assertEquals("user1", u.getName());
        Assertions.assertEquals(21, u.getAge());
        Assertions.assertNotNull(u.getBooks());
        Assertions.assertEquals(1, u.getBooks().size());
        Assertions.assertEquals("海底两万里", u.getBooks().get(0).getName());
    }

    @Test
    void test_string_generic_types() {
        String k1 = "typed:test:list";
        String k2 = "typed:test:map";
        typedRedis.delete(k1);
        typedRedis.delete(k2);

        // 写
        List<User> list = List.of(user(1), user(2), user(3));
        Map<String, User> map = new LinkedHashMap<>();
        map.put("u1", user(1));
        map.put("u2", user(2));

        typedRedis.set(k1, list);
        typedRedis.set(k2, map);

        // ★ 读取 List<User>
        List<User> gotList = typedRedis.get(k1, new TypeReference<List<User>>() {});
        log.info("[{}] list = {}", k1, gotList);
        Assertions.assertEquals(3, gotList.size());
        Assertions.assertEquals("user1", gotList.get(0).getName());
        Assertions.assertEquals("user2", gotList.get(1).getName());
        Assertions.assertEquals("user3", gotList.get(2).getName());

        // ★ 读取 Map<String, User>
        Map<String, User> gotMap = typedRedis.get(k2, new TypeReference<Map<String, User>>() {});
        log.info("[{}] map = {}", k2, gotMap);
        Assertions.assertEquals(2, gotMap.size());
        Assertions.assertEquals("user1", gotMap.get("u1").getName());
        Assertions.assertEquals("user2", gotMap.get("u2").getName());
    }

    @Test
    void test_string_null_returns_null() {
        String key = "typed:test:never-exists-" + System.nanoTime();
        typedRedis.delete(key);
        User u = typedRedis.get(key, User.class);
        Assertions.assertNull(u, "不存在的 key 应返回 null");
    }

    // ---------------------------------------------------------------------
    // String: key 不存在 / 超时后返回 null
    // ---------------------------------------------------------------------

    @Test
    void test_string_ttl_expired() throws InterruptedException {
        String key = "typed:test:expire";
        typedRedis.set(key, user(99), Duration.ofSeconds(1));

        // 1 秒内可以读到
        Assertions.assertNotNull(typedRedis.get(key, User.class));
        // 等待过期
        Thread.sleep(1_200L);
        Assertions.assertNull(typedRedis.get(key, User.class),
                "key 过期后应返回 null");
    }

    // ---------------------------------------------------------------------
    // Hash
    // ---------------------------------------------------------------------

    @Test
    void test_hash_pojo() {
        String key = "typed:test:hash:pojo";
        typedRedis.delete(key);

        typedRedis.hSet(key, "u", user(10));
        typedRedis.hPutAll(key, Map.of("name", "jim", "age", 25));

        // ★ 验证：Hash 里 POJO 也没有 @class
        byte[] rawBytes = (byte[]) peek.opsForHash().get(key, "u");
        String raw = new String(rawBytes, StandardCharsets.UTF_8);
        log.info("[{}] hash raw = {}", key, raw);
        Assertions.assertFalse(raw.contains("@class"), "Hash 中的 POJO 不应包含 @class");

        User u = typedRedis.hGet(key, "u", User.class);
        log.info("[{}] hGet(u) = {}", key, u);
        Assertions.assertEquals(10, u.getId());

        // 基本类型也能读
        String name = typedRedis.hGet(key, "name", String.class);
        Integer age = typedRedis.hGet(key, "age", Integer.class);
        Assertions.assertEquals("jim", name);
        Assertions.assertEquals(25, age);
    }

    @Test
    void test_hash_generic_value() {
        String key = "typed:test:hash:generic";
        typedRedis.delete(key);

        String itemKey = "myList";
        List<User> list = List.of(user(1), user(2));
        typedRedis.hSet(key, itemKey, list);

        List<User> got = typedRedis.hGet(key, itemKey, new TypeReference<List<User>>() {});
        Assertions.assertEquals(2, got.size());
        Assertions.assertEquals("user1", got.get(0).getName());
    }

    @Test
    void test_hash_getAllAs() {
        String key = "typed:test:hash:getAllAs";
        typedRedis.delete(key);
        typedRedis.hPutAll(key, Map.of("u1", user(1), "u2", user(2), "u3", user(3)));

        Map<String, User> map = typedRedis.hGetAllAs(key, User.class);
        Assertions.assertEquals(3, map.size());
        Assertions.assertEquals("user1", map.get("u1").getName());
    }

    @Test
    void test_hash_getAllAs_generic() {
        String key = "typed:test:hash:getAllAs:list";
        typedRedis.delete(key);
        typedRedis.hSet(key, "big", List.of(user(1), user(2), user(3)));

        Map<String, List<User>> map = typedRedis.hGetAllAs(key, new TypeReference<List<User>>() {});
        List<User> users = map.get("big");
        Assertions.assertNotNull(users);
        Assertions.assertEquals(3, users.size());
    }

    // ---------------------------------------------------------------------
    // List
    // ---------------------------------------------------------------------

    @Test
    void test_list_range_all() {
        String key = "typed:test:list:all";
        typedRedis.delete(key);

        typedRedis.rPushAll(key, List.of(user(1), user(2), user(3)));

        List<User> all = typedRedis.lRangeAll(key, User.class);
        log.info("[{}] list = {}", key, all);
        Assertions.assertEquals(3, all.size());
        Assertions.assertEquals("user1", all.get(0).getName());
        Assertions.assertEquals("user3", all.get(2).getName());
    }

    @Test
    void test_list_range_partial() {
        String key = "typed:test:list:partial";
        typedRedis.delete(key);
        typedRedis.rPushAll(key, List.of(user(1), user(2), user(3)));

        List<User> sub = typedRedis.lRange(key, 1, 2, User.class);
        Assertions.assertEquals(2, sub.size());
        Assertions.assertEquals("user2", sub.get(0).getName());
        Assertions.assertEquals("user3", sub.get(1).getName());
    }

    @Test
    void test_list_generic_element() {
        String key = "typed:test:list:map";
        typedRedis.delete(key);

        // 把 map 当元素塞进 list（验证元素泛型也能正确解析）
        Map<String, Object> m1 = Map.of("id", 1, "name", "a");
        Map<String, Object> m2 = Map.of("id", 2, "name", "b");
        typedRedis.rPushAll(key, List.of(m1, m2));

        List<Map<String, Object>> got = typedRedis.lRangeAll(key, new TypeReference<Map<String, Object>>() {});
        Assertions.assertEquals(2, got.size());
        Assertions.assertEquals(1, got.get(0).get("id"));
        Assertions.assertEquals("b", got.get(1).get("name"));
    }

    @Test
    void test_list_empty() {
        String key = "typed:test:list:empty-" + System.nanoTime();
        typedRedis.delete(key);
        List<User> got = typedRedis.lRangeAll(key, User.class);
        Assertions.assertNotNull(got, "不存在的 key 返回空 List，非 null");
        Assertions.assertTrue(got.isEmpty());
    }

    // ---------------------------------------------------------------------
    // Order 类型：跨 POJO 通用性
    // ---------------------------------------------------------------------

    @Test
    void test_order() {
        String key = "typed:test:order";
        typedRedis.delete(key);
        Order order = Order.builder()
                .id("O-001")
                .name("测试订单")
                .dateTime(LocalDateTime.now())
                .build();
        typedRedis.set(key, order);

        Order got = typedRedis.get(key, Order.class);
        Assertions.assertEquals("O-001", got.getId());
        Assertions.assertEquals("测试订单", got.getName());
        Assertions.assertNotNull(got.getDateTime());
    }

    // ---------------------------------------------------------------------
    // 自定义 delete 透传
    // ---------------------------------------------------------------------

    @Test
    void test_delete() {
        String key = "typed:test:del";
        typedRedis.set(key, user(1));
        Assertions.assertNotNull(typedRedis.get(key, User.class));
        typedRedis.delete(key);
        Assertions.assertNull(typedRedis.get(key, User.class));
    }
}
