package com.github.axinger;

import com.github.axinger.model.User2;
import com.github.axinger.util.RedisString4JsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RedisString4JsonUtil 集成测试（需要 Redis 服务器）。
 *
 * <p>注意：这个类使用旧的内部类模式（opsForValue/opsForList/opsForSet/opsForHash），
 * 与新的 RedisJsonUtil 扁平 API 不同。
 */
@Slf4j
@SpringBootTest
public class RedisString4JsonUtilTest {

    @Resource
    private RedisString4JsonUtil redis;

    @BeforeEach
    void clean() {
        redis.delete("test:*");
    }

    // ==================== 基本类型 ====================

    @Test
    @DisplayName("Boolean 存取")
    void testBoolean() {
        String key = "test:boolean";

        redis.set(key, true);
        assertTrue(redis.get(key, Boolean.class));

        redis.set(key, false);
        assertFalse(redis.get(key, Boolean.class));

        log.info("✅ Boolean");
    }

    @Test
    @DisplayName("Integer / Long / Double / Float 存取")
    void testNumbers() {
        redis.set("test:int", 12345);
        assertEquals(12345, redis.get("test:int", Integer.class));

        redis.set("test:long", 9876543210L);
        assertEquals(9876543210L, redis.get("test:long", Long.class));

        redis.set("test:double", 3.14);
        assertEquals(3.14, redis.get("test:double", Double.class), 0.001);

        redis.set("test:float", 2.718f);
        assertEquals(2.718f, redis.get("test:float", Float.class), 0.001);

        log.info("✅ Numbers");
    }

    @Test
    @DisplayName("BigDecimal / BigInteger 存取")
    void testBigNumbers() {
        redis.set("test:bigdec", new BigDecimal("1234.56"));
        assertEquals(new BigDecimal("1234.56"), redis.get("test:bigdec", BigDecimal.class));

        redis.set("test:bigint", new BigInteger("1234567890"));
        assertEquals(new BigInteger("1234567890"), redis.get("test:bigint", BigInteger.class));

        log.info("✅ BigNumbers");
    }

    // ==================== 日期时间 ====================

    @Test
    @DisplayName("LocalDateTime 存取（陷阱：不能用 now()，纳秒会丢失）")
    void testLocalDateTime() {
        // ⚠️ 必须用 LocalDateTime.of() 构造无纳秒的值
        LocalDateTime ldt = LocalDateTime.of(2024, 1, 1, 10, 30, 0);

        redis.set("test:ldt", ldt);
        assertEquals(ldt, redis.get("test:ldt", LocalDateTime.class));

        log.info("✅ LocalDateTime");
    }

    @Test
    @DisplayName("LocalDate / LocalTime 存取")
    void testLocalDateAndTime() {
        LocalDate ld = LocalDate.of(2024, 6, 15);
        redis.set("test:ld", ld);
        assertEquals(ld, redis.get("test:ld", LocalDate.class));

        LocalTime lt = LocalTime.of(14, 30, 0);
        redis.set("test:lt", lt);
        assertEquals(lt, redis.get("test:lt", LocalTime.class));

        log.info("✅ LocalDate/LocalTime");
    }

    @Test
    @DisplayName("Date 存取")
    void testDate() {
        Date date = new Date(1000000000000L);
        redis.set("test:date", date);
        assertEquals(date, redis.get("test:date", Date.class));

        log.info("✅ Date");
    }

    // ==================== 枚举 ====================

    enum TestStatus {ACTIVE, INACTIVE, PENDING}

    @Test
    @DisplayName("枚举 — set 写入（带引号） vs setString 写入（不带引号）")
    void testEnum() {
        // set() → toJson → "\"PENDING\""（带引号）
        redis.set("test:enum:set", TestStatus.PENDING);
        assertEquals(TestStatus.PENDING, redis.get("test:enum:set", TestStatus.class));

        log.info("✅ Enum");
    }

    // ==================== 复杂对象 ====================

    @Test
    @DisplayName("复杂对象 — User2 存取")
    void testComplexObject() {
        User2 user = new User2();
        user.setId(1);
        user.setName("tom");
        user.setAge(25);
        user.setBirthday(LocalDateTime.of(1990, 5, 20, 8, 0));

        redis.set("test:user", user);
        User2 result = redis.get("test:user", User2.class);

        assertNotNull(result);
        assertEquals("tom", result.getName());
        assertEquals(25, result.getAge());
        assertNotNull(result.getBirthday());

        log.info("✅ ComplexObject: {}", result);
    }

    @Test
    @DisplayName("复杂对象 — 带 List 字段")
    void testObjectWithList() {
        User2.Book book1 = User2.Book.builder().id(1).name("Java").build();
        User2.Book book2 = User2.Book.builder().id(2).name("Redis").build();

        User2 user = User2.builder()
                .id(1)
                .name("jim")
                .age(21)
                .birthday(LocalDateTime.of(1990, 5, 20, 8, 0))
                .books(Arrays.asList(book1, book2))
                .build();

        redis.set("test:user:books", user);
        User2 result = redis.get("test:user:books", User2.class);

        assertNotNull(result);
        assertEquals("jim", result.getName());
        assertNotNull(result.getBooks());
        assertEquals(2, result.getBooks().size());
        assertEquals("Java", result.getBooks().get(0).getName());

        log.info("✅ ObjectWithList: {}", result);
    }

    @Test
    @DisplayName("List<User2> 存取")
    void testListOfObjects() {
        User2 u1 = new User2();
        u1.setName("alice");
        User2 u2 = new User2();
        u2.setName("bob");

        List<User2> users = Arrays.asList(u1, u2);

        redis.set("test:users", users);
        List<User2> result = redis.get("test:users", new com.fasterxml.jackson.core.type.TypeReference<List<User2>>() {});

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("alice", result.get(0).getName());

        log.info("✅ ListOfObjects: size={}", result.size());
    }

    // ==================== Hash 操作 ====================

    @Test
    @DisplayName("Hash — 基本类型存取")
    void testHashBasicTypes() {
        String key = "test:hash:basic";

        redis.opsForHash().put(key, "count", 100);
        redis.opsForHash().put(key, "enabled", true);
        redis.opsForHash().put(key, "price", 99.99);
        redis.opsForHash().put(key, "name", "张三");

        assertEquals(100, redis.opsForHash().get(key, "count", Integer.class));
        assertTrue(redis.opsForHash().get(key, "enabled", Boolean.class));
        assertEquals(99.99, redis.opsForHash().get(key, "price", Double.class), 0.01);
        assertEquals("张三", redis.opsForHash().get(key, "name", String.class));

        log.info("✅ Hash basic types");
    }

    @Test
    @DisplayName("Hash — 日期类型")
    void testHashDateTime() {
        String key = "test:hash:datetime";

        LocalDateTime loginTime = LocalDateTime.of(2026, 8, 1, 15, 30, 0);
        redis.opsForHash().put(key, "lastLogin", loginTime);
        assertEquals(loginTime, redis.opsForHash().get(key, "lastLogin", LocalDateTime.class));

        log.info("✅ Hash datetime");
    }

    @Test
    @DisplayName("Hash — 批量操作")
    void testHashBatch() {
        String key = "test:hash:batch";

        Map<String, Object> data = new HashMap<>();
        data.put("count", 100);
        data.put("price", new BigDecimal("99.99"));
        data.put("enabled", true);

        redis.opsForHash().putAll(key, data);

        assertEquals(100, redis.opsForHash().get(key, "count", Integer.class));
        assertEquals(new BigDecimal("99.99"), redis.opsForHash().get(key, "price", BigDecimal.class));

        log.info("✅ Hash batch");
    }

    @Test
    @DisplayName("Hash — 删除字段")
    void testHashDelete() {
        String key = "test:hash:delete";

        redis.opsForHash().put(key, "field1", "value1");
        redis.opsForHash().put(key, "field2", "value2");

        assertNotNull(redis.opsForHash().get(key, "field1", String.class));

        redis.opsForHash().delete(key, "field1");

        assertNull(redis.opsForHash().get(key, "field1", String.class));
        assertNotNull(redis.opsForHash().get(key, "field2", String.class));

        log.info("✅ Hash delete");
    }

    // ==================== List 操作 ====================

    @Test
    @DisplayName("List — rightPush/leftPop 基本类型")
    void testListBasicTypes() {
        String key = "test:list:basic";

        // rightPush 从右边追加：顺序 [1, 2, 3]
        redis.opsForList().rightPush(key, 1);
        redis.opsForList().rightPush(key, 2);
        redis.opsForList().rightPush(key, 3);

        // 索引 0 是 1
        assertEquals(1, redis.opsForList().index(key, 0, Integer.class));

        // leftPop 从左边弹出：先出 1
        assertEquals(1, redis.opsForList().leftPop(key, Integer.class));
        assertEquals(2, redis.opsForList().leftPop(key, Integer.class));

        log.info("✅ List basic types");
    }

    @Test
    @DisplayName("List — leftPush 顺序反转")
    void testListLeftPushOrder() {
        String key = "test:list:order";

        // ⚠️ leftPush 是头部插入！连续 push 1, 2, 3，List 实际是 [3, 2, 1]
        redis.opsForList().leftPush(key, 1); // [1]
        redis.opsForList().leftPush(key, 2); // [2, 1]
        redis.opsForList().leftPush(key, 3); // [3, 2, 1]

        // leftPop 从头部弹出：先出 3（不是 1）
        assertEquals(3, redis.opsForList().leftPop(key, Integer.class));
        assertEquals(2, redis.opsForList().leftPop(key, Integer.class));
        assertEquals(1, redis.opsForList().leftPop(key, Integer.class));

        log.info("✅ List leftPush order: 插入 1,2,3 → List [3,2,1] → leftPop 先出 3");
    }

    @Test
    @DisplayName("List — range 获取区间")
    void testListRange() {
        String key = "test:list:range";

        redis.opsForList().rightPush(key, 1);
        redis.opsForList().rightPush(key, 2);
        redis.opsForList().rightPush(key, 3);
        redis.opsForList().rightPush(key, 4);

        // range(1, 3) 获取索引 1 到 3 的元素
        List<Integer> range = redis.opsForList().range(key, 1, 3, Integer.class);
        assertEquals(3, range.size());
        assertEquals(2, range.get(0));
        assertEquals(3, range.get(1));
        assertEquals(4, range.get(2));

        log.info("✅ List range: {}", range);
    }

    @Test
    @DisplayName("List — size 和 remove")
    void testListSizeAndRemove() {
        String key = "test:list:size";

        redis.opsForList().rightPush(key, "a");
        redis.opsForList().rightPush(key, "b");
        redis.opsForList().rightPush(key, "c");

        assertEquals(3, redis.opsForList().size(key));

        // remove 1 个 "b"
        redis.opsForList().remove(key, 1, "b");

        assertEquals(2, redis.opsForList().size(key));

        log.info("✅ List size and remove");
    }

    // ==================== Set 操作 ====================

    @Test
    @DisplayName("Set — add/isMember/size/remove")
    void testSetOperations() {
        String key = "test:set";

        redis.opsForSet().add(key, "a", "b", "c");

        assertEquals(3, redis.opsForSet().size(key));
        assertTrue(redis.opsForSet().isMember(key, "a"));
        assertFalse(redis.opsForSet().isMember(key, "z"));

        redis.opsForSet().remove(key, "a");

        assertEquals(2, redis.opsForSet().size(key));
        assertFalse(redis.opsForSet().isMember(key, "a"));

        log.info("✅ Set operations");
    }

    @Test
    @DisplayName("Set — members 获取所有元素")
    void testSetMembers() {
        String key = "test:set:members";

        redis.opsForSet().add(key, "java", "redis", "spring");

        Set<String> members = redis.opsForSet().members(key, String.class);

        assertEquals(3, members.size());
        assertTrue(members.contains("java"));
        assertTrue(members.contains("redis"));
        assertTrue(members.contains("spring"));

        log.info("✅ Set members: {}", members);
    }

    // ==================== Key 操作 ====================

    @Test
    @DisplayName("Key 操作 — delete")
    void testKeyOps() {
        redis.set("test:keyops", "hello");

        assertNotNull(redis.get("test:keyops", String.class));

        redis.delete("test:keyops");
        assertNull(redis.get("test:keyops", String.class));

        log.info("✅ Key ops (delete)");
    }

    @Test
    @DisplayName("Key 操作 — set with Duration 过期时间")
    void testSetWithTimeout() {
        String key = "test:timeout";

        // 设置 10 秒过期
        redis.set(key, "temp", Duration.ofSeconds(10));

        // 验证值存在
        assertEquals("temp", redis.get(key, String.class));

        log.info("✅ set with timeout");
    }

    // ==================== null 处理 ====================

    @Test
    @DisplayName("null 处理 — 不存在的 key 返回 null")
    void testNullHandling() {
        assertNull(redis.get("test:notexist", Integer.class));
        assertNull(redis.getString("test:notexist"));
        assertNull(redis.get("test:notexist", LocalDateTime.class));

        log.info("✅ Null handling");
    }

    @Test
    @DisplayName("get 带默认值 — key 不存在返回默认值")
    void testGetWithDefault() {
        String key = "test:notexist:default";

        Integer defaultValue = -1;
        Integer result = redis.get(key, Integer.class, defaultValue);

        assertEquals(defaultValue, result);

        log.info("✅ Get with default");
    }

    // ==================== 综合场景 ====================

    @Test
    @DisplayName("综合场景 — 模拟真实业务数据")
    void testRealWorldScenario() {
        String userKey = "test:user:1001";

        // 写入用户信息 Hash
        redis.opsForHash().put(userKey, "id", 1001);
        redis.opsForHash().put(userKey, "name", "张三");
        redis.opsForHash().put(userKey, "balance", new BigDecimal("8888.88"));
        redis.opsForHash().put(userKey, "active", true);
        redis.opsForHash().put(userKey, "lastLogin", LocalDateTime.of(2026, 8, 1, 10, 0));

        // 读取
        assertEquals(1001, redis.opsForHash().get(userKey, "id", Integer.class));
        assertEquals("张三", redis.opsForHash().get(userKey, "name", String.class));
        assertEquals(new BigDecimal("8888.88"), redis.opsForHash().get(userKey, "balance", BigDecimal.class));
        assertTrue(redis.opsForHash().get(userKey, "active", Boolean.class));
        assertNotNull(redis.opsForHash().get(userKey, "lastLogin", LocalDateTime.class));

        log.info("✅ Real world scenario");
    }
}
