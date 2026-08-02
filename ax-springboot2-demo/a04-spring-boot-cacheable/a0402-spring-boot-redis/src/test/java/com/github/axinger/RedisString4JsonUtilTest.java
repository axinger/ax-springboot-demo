package com.github.axinger;

import com.fasterxml.jackson.core.type.TypeReference;
import com.github.axinger.model.User2;
import com.github.axinger.util.RedisString4JsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RedisString4JsonUtil 类型测试 — 验证存入什么类型，取出什么类型。
 * 每个测试输出：✅ 正确 或 ❌ 错误 + 原因 + 如何避免。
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

    // ==================== 辅助方法 ====================

    private <T> void ok(String desc, T expected, T actual) {
        boolean pass = Objects.equals(expected, actual);
        System.out.printf("  %s %s | 期望=%s | 实际=%s%n", pass ? "✅" : "❌", desc, expected, actual);
        assertEquals(expected, actual, desc);
    }

    private void isNull(String desc, Object actual) {
        boolean pass = actual == null;
        System.out.printf("  %s %s | 期望=null | 实际=%s%n", pass ? "✅" : "❌", desc, actual);
        assertNull(actual, desc);
    }

    private void notNull(String desc, Object actual) {
        boolean pass = actual != null;
        System.out.printf("  %s %s | 期望=非null | 实际=%s%n", pass ? "✅" : "❌", desc, actual);
        assertNotNull(actual, desc);
    }

    // ==================== 基本类型：全部正确 ====================

    @Test
    @DisplayName("Boolean 存取")
    void testBoolean() {
        System.out.println("\n=== Boolean ===");
        redis.set("test:bool", true);
        ok("set(true) → get(Boolean)", true, redis.get("test:bool", Boolean.class));
    }

    @Test
    @DisplayName("Integer 存取")
    void testInteger() {
        System.out.println("\n=== Integer ===");
        redis.set("test:int", 12345);
        ok("set(12345) → get(Integer)", 12345, redis.get("test:int", Integer.class));
    }

    @Test
    @DisplayName("Long 存取")
    void testLong() {
        System.out.println("\n=== Long ===");
        redis.set("test:long", 9876543210L);
        ok("set(9876543210L) → get(Long)", 9876543210L, redis.get("test:long", Long.class));
    }

    @Test
    @DisplayName("Double 存取")
    void testDouble() {
        System.out.println("\n=== Double ===");
        redis.set("test:double", 3.14);
        ok("set(3.14) → get(Double)", 3.14, redis.get("test:double", Double.class));
    }

    @Test
    @DisplayName("String 存取（不加引号）")
    void testString() {
        System.out.println("\n=== String（不加引号）===");
        redis.set("test:str", "hello");
        ok("set(\"hello\") → get(String)", "hello", redis.get("test:str", String.class));
    }

    @Test
    @DisplayName("BigDecimal 存取")
    void testBigDecimal() {
        System.out.println("\n=== BigDecimal ===");
        redis.set("test:bd", new BigDecimal("1234.56"));
        ok("set(BigDecimal) → get(BigDecimal)", new BigDecimal("1234.56"), redis.get("test:bd", BigDecimal.class));
    }

    // ==================== 日期时间：正确用法 ====================

    @Test
    @DisplayName("LocalDateTime 存取（正确：用 of() 不用 now()）")
    void testLocalDateTime() {
        System.out.println("\n=== LocalDateTime（正确用法）===");
        LocalDateTime ldt = LocalDateTime.of(2024, 1, 1, 10, 30, 0);
        redis.set("test:ldt", ldt);
        ok("set(LocalDateTime.of()) → get(LocalDateTime)", ldt, redis.get("test:ldt", LocalDateTime.class));
    }

    @Test
    @DisplayName("Date 存取")
    void testDate() {
        System.out.println("\n=== Date ===");
        Date date = new Date(1000000000000L);
        redis.set("test:date", date);
        ok("set(Date) → get(Date)", date, redis.get("test:date", Date.class));
    }

    // ==================== 枚举：正确 ====================

    enum Status {ACTIVE, INACTIVE, PENDING}

    @Test
    @DisplayName("枚举 存取")
    void testEnum() {
        System.out.println("\n=== 枚举 ===");
        redis.set("test:enum", Status.PENDING);
        ok("set(PENDING) → get(Status)", Status.PENDING, redis.get("test:enum", Status.class));
    }

    // ==================== 复杂对象：正确 ====================

    @Test
    @DisplayName("User2 对象存取")
    void testUser() {
        System.out.println("\n=== User2 对象 ===");
        User2 user = User2.builder()
                .id(1).name("tom").age(25)
                .birthday(LocalDateTime.of(1990, 5, 20, 8, 0))
                .build();
        redis.set("test:user", user);
        User2 result = redis.get("test:user", User2.class);
        notNull("get(User2)", result);
        ok("user.name", "tom", result.getName());
    }

    @Test
    @DisplayName("List<User2> 泛型集合存取")
    void testListUser() {
        System.out.println("\n=== List<User2> ===");
        List<User2> users = Arrays.asList(
                User2.builder().id(1).name("alice").build(),
                User2.builder().id(2).name("bob").build()
        );
        redis.set("test:users", users);
        List<User2> result = redis.get("test:users", new TypeReference<List<User2>>() {});
        notNull("get(List<User2>)", result);
        ok("list.size", 2, result.size());
        ok("list[0].name", "alice", result.get(0).getName());
    }

    @Test
    @DisplayName("List<String> 简单列表存取")
    void testListString() {
        System.out.println("\n=== List<String> ===");
        List<String> list = Arrays.asList("java", "redis", "spring");
        redis.set("test:list", list);
        List<String> result = redis.get("test:list", new TypeReference<List<String>>() {});
        ok("get(List<String>)", list, result);
    }

    @Test
    @DisplayName("Map<String, Object> 存取")
    void testMap() {
        System.out.println("\n=== Map<String, Object> ===");
        Map<String, Object> map = new HashMap<>();
        map.put("name", "张三");
        map.put("age", 30);
        redis.set("test:map", map);
        Map<String, Object> result = redis.get("test:map", new TypeReference<Map<String, Object>>() {});
        notNull("get(Map)", result);
        ok("map.name", "张三", result.get("name"));
        ok("map.age", 30, result.get("age"));
    }

    // ==================== Hash 操作：全部正确 ====================

    @Test
    @DisplayName("Hash 存取")
    void testHash() {
        System.out.println("\n=== Hash ===");
        String key = "test:hash";
        redis.opsForHash().put(key, "id", 100);
        redis.opsForHash().put(key, "name", "张三");
        redis.opsForHash().put(key, "active", true);

        ok("Hash Integer", 100, redis.opsForHash().get(key, "id", Integer.class));
        ok("Hash String", "张三", redis.opsForHash().get(key, "name", String.class));
        ok("Hash Boolean", true, redis.opsForHash().get(key, "active", Boolean.class));
    }

    @Test
    @DisplayName("Hash 批量 putAll")
    void testHashBatch() {
        System.out.println("\n=== Hash putAll ===");
        String key = "test:hash:batch";
        Map<String, Object> data = new HashMap<>();
        data.put("count", 100);
        data.put("price", new BigDecimal("99.99"));
        redis.opsForHash().putAll(key, data);

        ok("batch Integer", 100, redis.opsForHash().get(key, "count", Integer.class));
        ok("batch BigDecimal", new BigDecimal("99.99"), redis.opsForHash().get(key, "price", BigDecimal.class));
    }

    // ==================== List 操作：正确 ====================

    @Test
    @DisplayName("List rightPush / index")
    void testListPush() {
        System.out.println("\n=== List rightPush / index ===");
        String key = "test:lp";
        redis.opsForList().rightPush(key, 1);
        redis.opsForList().rightPush(key, 2);
        redis.opsForList().rightPush(key, 3);

        ok("index(0)", 1, redis.opsForList().index(key, 0, Integer.class));
        ok("index(1)", 2, redis.opsForList().index(key, 1, Integer.class));
        ok("index(2)", 3, redis.opsForList().index(key, 2, Integer.class));
    }

    @Test
    @DisplayName("List getList（整体读取）")
    void testListGetList() {
        System.out.println("\n=== List getList ===");
        List<String> list = Arrays.asList("java", "redis", "spring");
        redis.set("test:getlist", list);

        List<String> result = redis.opsForValue().getList("test:getlist", String.class);
        ok("getList(String)", list, result);
    }

    // ==================== Set 操作：正确 ====================

    @Test
    @DisplayName("Set add / isMember / members")
    void testSet() {
        System.out.println("\n=== Set ===");
        String key = "test:set";
        redis.opsForSet().add(key, "a", "b", "c");

        notNull("isMember(a)", redis.opsForSet().isMember(key, "a"));
        isNull("isMember(z) → false", redis.opsForSet().isMember(key, "z"));

        Set<String> members = redis.opsForSet().members(key, String.class);
        ok("members.size", 3, members.size());
    }

    // ==================== 避坑测试：错误用法 ====================

    @Test
    @DisplayName("避坑：存 \"abc\" 读 Integer → 返回 null")
    void testErrorStringToInteger() {
        System.out.println("\n=== 避坑：类型不匹配 ===");
        redis.set("test:err", "abc");

        // ✅ 正确：读 String
        ok("读 String", "abc", redis.get("test:err", String.class));

        // ❌ 错误：读 Integer → null（"abc" 不是数字）
        isNull("读 Integer → null（无法转换）", redis.get("test:err", Integer.class));
        System.out.println("  ⚠️ 原因：\"abc\" 不是合法 JSON number，toBean 失败返回 null");
        System.out.println("  ⚠️ 避免：读写类型必须一致");
    }

    @Test
    @DisplayName("避坑：存无效枚举值 → 返回 null")
    void testErrorInvalidEnum() {
        System.out.println("\n=== 避坑：无效枚举值 ===");
        redis.set("test:err:enum", "NOT_EXIST");

        // ❌ 错误：枚举值不存在 → null
        isNull("读 Status → null（枚举值不存在）", redis.get("test:err:enum", Status.class));
        System.out.println("  ⚠️ 原因：Enum.valueOf(\"NOT_EXIST\") 失败");
        System.out.println("  ⚠️ 避免：只存有效的枚举值");
    }

    @Test
    @DisplayName("LocalDateTime.now() 纳秒丢失 → 但 User2.birthday 有 @JsonFormat 所以正确")
    void testNanoFormat() {
        System.out.println("\n=== LocalDateTime 格式测试 ===");

        // ❌ 直接存 now()：纳秒丢失
        LocalDateTime now = LocalDateTime.now();
        redis.set("test:nano:raw", now);
        LocalDateTime result1 = redis.get("test:nano:raw", LocalDateTime.class);
        boolean match1 = now.equals(result1);
        System.out.printf("  %s 直接存取 now() → 纳秒=%d vs %d%n", match1 ? "✅" : "❌", now.getNano(), result1.getNano());

        // ✅ 通过 User2.birthday（有 @JsonFormat）：正确
        User2 user = User2.builder().id(1).name("tom").birthday(now).build();
        redis.set("test:nano:user", user);
        User2 result2 = redis.get("test:nano:user", User2.class);
        boolean match2 = now.equals(result2.getBirthday());
        System.out.printf("  %s User2.birthday(@JsonFormat) → 纳秒=%d vs %d%n", match2 ? "✅" : "❌", now.getNano(), result2.getBirthday().getNano());

        if (!match1) {
            System.out.println("  ⚠️ 直接存取：纳秒丢失（Jackson 默认只到秒）");
        }
        if (match2) {
            System.out.println("  ✅ @JsonFormat(pattern=\"yyyy-MM-dd HH:mm:ss\") 解决：存时按格式丢弃纳秒，取时按格式解析");
        }
    }

    // ==================== 综合场景 ====================

    @Test
    @DisplayName("综合：用户信息 Hash（多种类型）")
    void testIntegration() {
        System.out.println("\n=== 综合场景：用户信息 ===");
        String key = "test:user:1001";

        redis.opsForHash().put(key, "id", 1001);
        redis.opsForHash().put(key, "name", "张三");
        redis.opsForHash().put(key, "balance", new BigDecimal("8888.88"));
        redis.opsForHash().put(key, "active", true);
        redis.opsForHash().put(key, "lastLogin", LocalDateTime.of(2026, 8, 1, 10, 0));

        ok("id", 1001, redis.opsForHash().get(key, "id", Integer.class));
        ok("name", "张三", redis.opsForHash().get(key, "name", String.class));
        ok("balance", new BigDecimal("8888.88"), redis.opsForHash().get(key, "balance", BigDecimal.class));
        ok("active", true, redis.opsForHash().get(key, "active", Boolean.class));
        notNull("lastLogin", redis.opsForHash().get(key, "lastLogin", LocalDateTime.class));
    }
}
