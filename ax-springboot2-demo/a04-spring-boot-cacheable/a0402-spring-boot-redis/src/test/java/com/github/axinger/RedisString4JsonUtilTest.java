package com.github.axinger;

import com.github.axinger.model.User2;
import com.github.axinger.util.RedisString4JsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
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
 * RedisString4JsonUtil 简单测试（需要 Redis 服务器）。
 * 每个测试都打印：期望值、实际值、结论。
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

    /**
     * 辅助方法：断言相等并打印结果
     */
    private <T> void check(String desc, T expected, T actual) {
        boolean pass = Objects.equals(expected, actual);
        if (pass) {
            System.out.printf("  ✅ %s | 期望=%s | 实际=%s | 通过%n", desc, expected, actual);
        } else {
            System.out.printf("  ❌ %s | 期望=%s | 实际=%s | 失败%n", desc, expected, actual);
        }
        assertEquals(expected, actual, desc + " 失败");
    }

    private void checkNull(String desc, Object actual) {
        boolean pass = actual == null;
        if (pass) {
            System.out.printf("  ✅ %s | 期望=null | 实际=null | 通过%n", desc);
        } else {
            System.out.printf("  ❌ %s | 期望=null | 实际=%s | 失败%n", desc, actual);
        }
        assertNull(actual, desc + " 失败");
    }

    private void checkNotNull(String desc, Object actual) {
        boolean pass = actual != null;
        if (pass) {
            System.out.printf("  ✅ %s | 期望=非null | 实际=%s | 通过%n", desc, actual);
        } else {
            System.out.printf("  ❌ %s | 期望=非null | 实际=null | 失败%n", desc);
        }
        assertNotNull(actual, desc + " 失败");
    }

    private void checkTrue(String desc, boolean actual) {
        if (actual) {
            System.out.printf("  ✅ %s | 期望=true | 实际=true | 通过%n", desc);
        } else {
            System.out.printf("  ❌ %s | 期望=true | 实际=false | 失败%n", desc);
        }
        assertTrue(actual, desc + " 失败");
    }

    private void checkFalse(String desc, boolean actual) {
        if (!actual) {
            System.out.printf("  ✅ %s | 期望=false | 实际=false | 通过%n", desc);
        } else {
            System.out.printf("  ❌ %s | 期望=false | 实际=true | 失败%n", desc);
        }
        assertFalse(actual, desc + " 失败");
    }

    // ==================== 基本类型 ====================

    @Test
    @Tag("basic")
    @DisplayName("Boolean 存取")
    void testBoolean() {
        System.out.println("\n=== Boolean 存取 ===");
        String key = "test:boolean";

        redis.set(key, true);
        check("set(true) → get(Boolean)", true, redis.get(key, Boolean.class));

        redis.set(key, false);
        check("set(false) → get(Boolean)", false, redis.get(key, Boolean.class));
    }

    @Test
    @Tag("basic")
    @DisplayName("数字类型 — Integer / Long / Double / Float / BigDecimal / BigInteger")
    void testNumbers() {
        System.out.println("\n=== 数字类型 ===");

        redis.set("test:int", 12345);
        check("Integer", 12345, redis.get("test:int", Integer.class));

        redis.set("test:long", 9876543210L);
        check("Long", 9876543210L, redis.get("test:long", Long.class));

        redis.set("test:double", 3.14);
        check("Double", 3.14, redis.get("test:double", Double.class));

        redis.set("test:float", 2.718f);
        check("Float", 2.718f, redis.get("test:float", Float.class));

        redis.set("test:bigdec", new BigDecimal("1234.56"));
        check("BigDecimal", new BigDecimal("1234.56"), redis.get("test:bigdec", BigDecimal.class));

        redis.set("test:bigint", new BigInteger("1234567890"));
        check("BigInteger", new BigInteger("1234567890"), redis.get("test:bigint", BigInteger.class));
    }

    @Test
    @Tag("basic")
    @DisplayName("String 类型 — 陷阱：toJson 对 String 加引号")
    void testString() {
        System.out.println("\n=== String 类型（陷阱：String 会被加引号）===");

        // ⚠️ 这个类的 toJson 对 String 也使用 ObjectMapper，会加引号
        redis.set("test:str", "hello");
        // 实际存储的是 "\"hello\""（带引号的 JSON 字符串）
        check("String 存储加引号", "\"hello\"", redis.get("test:str", String.class));
    }

    // ==================== 日期时间 ====================

    @Test
    @Tag("datetime")
    @DisplayName("日期时间 — LocalDateTime / LocalDate / LocalTime / Date（陷阱：纳秒丢失）")
    void testDateTime() {
        System.out.println("\n=== 日期时间（陷阱：纳秒丢失）===");

        // ⚠️ 必须用 LocalDateTime.of()，不能用 now()
        LocalDateTime ldt = LocalDateTime.of(2024, 1, 1, 10, 30, 0);
        redis.set("test:ldt", ldt);
        check("LocalDateTime", ldt, redis.get("test:ldt", LocalDateTime.class));

        LocalDate ld = LocalDate.of(2024, 6, 15);
        redis.set("test:ld", ld);
        check("LocalDate", ld, redis.get("test:ld", LocalDate.class));

        LocalTime lt = LocalTime.of(14, 30, 0);
        redis.set("test:lt", lt);
        check("LocalTime", lt, redis.get("test:lt", LocalTime.class));

        Date date = new Date(1000000000000L);
        redis.set("test:date", date);
        check("Date", date, redis.get("test:date", Date.class));
    }

    // ==================== 枚举 ====================

    enum Status {ACTIVE, INACTIVE, PENDING}

    @Test
    @Tag("enum")
    @DisplayName("枚举 — set/get Status")
    void testEnum() {
        System.out.println("\n=== 枚举 ===");

        redis.set("test:enum", Status.PENDING);
        check("Enum set(PENDING)", Status.PENDING, redis.get("test:enum", Status.class));
    }

    // ==================== 复杂对象 ====================

    @Test
    @Tag("object")
    @DisplayName("复杂对象 — User2 含嵌套 List<Book>")
    void testComplexObject() {
        System.out.println("\n=== 复杂对象 ===");

        User2.Book book1 = User2.Book.builder().id(1).name("Java").build();
        User2.Book book2 = User2.Book.builder().id(2).name("Redis").build();

        User2 user = User2.builder()
                .id(1)
                .name("tom")
                .age(25)
                .birthday(LocalDateTime.of(1990, 5, 20, 8, 0))
                .books(Arrays.asList(book1, book2))
                .build();

        redis.set("test:user", user);
        User2 result = redis.get("test:user", User2.class);

        checkNotNull("User 对象", result);
        check("User.name", "tom", result.getName());
        check("User.age", 25, result.getAge());
        checkNotNull("User.birthday", result.getBirthday());
        check("User.books.size", 2, result.getBooks().size());
        check("User.books[0].name", "Java", result.getBooks().get(0).getName());
    }

    @Test
    @Tag("object")
    @DisplayName("List<User2> — TypeReference 泛型集合")
    void testListOfObjects() {
        System.out.println("\n=== List<User2> ===");

        User2 u1 = new User2();
        u1.setName("alice");
        User2 u2 = new User2();
        u2.setName("bob");

        List<User2> users = Arrays.asList(u1, u2);
        redis.set("test:users", users);

        List<User2> result = redis.get("test:users", new com.fasterxml.jackson.core.type.TypeReference<List<User2>>() {});

        checkNotNull("List 对象", result);
        check("List.size", 2, result.size());
        check("List[0].name", "alice", result.get(0).getName());
    }

    // ==================== Hash 操作 ====================

    @Test
    @Tag("hash")
    @DisplayName("Hash — 基本类型存取（陷阱：String 加引号）")
    void testHashBasic() {
        System.out.println("\n=== Hash 基本类型 ===");
        String key = "test:hash:basic";

        redis.opsForHash().put(key, "count", 100);
        redis.opsForHash().put(key, "enabled", true);
        redis.opsForHash().put(key, "price", 99.99);
        redis.opsForHash().put(key, "name", "张三");

        check("Hash Integer", 100, redis.opsForHash().get(key, "count", Integer.class));
        check("Hash Boolean", true, redis.opsForHash().get(key, "enabled", Boolean.class));
        check("Hash Double", 99.99, redis.opsForHash().get(key, "price", Double.class));
        // ⚠️ String 加引号
        check("Hash String（加引号）", "\"张三\"", redis.opsForHash().get(key, "name", String.class));
    }

    @Test
    @Tag("hash")
    @DisplayName("Hash — LocalDateTime 存取（陷阱：纳秒丢失）")
    void testHashDateTime() {
        System.out.println("\n=== Hash 日期 ===");
        String key = "test:hash:dt";

        LocalDateTime loginTime = LocalDateTime.of(2026, 8, 1, 15, 30, 0);
        redis.opsForHash().put(key, "lastLogin", loginTime);
        check("Hash LocalDateTime", loginTime, redis.opsForHash().get(key, "lastLogin", LocalDateTime.class));
    }

    @Test
    @Tag("hash")
    @DisplayName("Hash — 批量 putAll")
    void testHashBatch() {
        System.out.println("\n=== Hash 批量 ===");
        String key = "test:hash:batch";

        Map<String, Object> data = new HashMap<>();
        data.put("count", 100);
        data.put("price", new BigDecimal("99.99"));
        data.put("enabled", true);

        redis.opsForHash().putAll(key, data);

        check("Batch Integer", 100, redis.opsForHash().get(key, "count", Integer.class));
        check("Batch BigDecimal", new BigDecimal("99.99"), redis.opsForHash().get(key, "price", BigDecimal.class));
    }

    @Test
    @Tag("hash")
    @DisplayName("Hash — 删除指定 field")
    void testHashDelete() {
        System.out.println("\n=== Hash 删除 ===");
        String key = "test:hash:delete";

        redis.opsForHash().put(key, "field1", "value1");
        redis.opsForHash().put(key, "field2", "value2");

        checkNotNull("删除前 field1", redis.opsForHash().get(key, "field1", String.class));

        redis.opsForHash().delete(key, "field1");

        checkNull("删除后 field1", redis.opsForHash().get(key, "field1", String.class));
        checkNotNull("field2 仍在", redis.opsForHash().get(key, "field2", String.class));
    }

    // ==================== List 操作 ====================

    @Test
    @Tag("list")
    @DisplayName("List — rightPush / index / size")
    void testListBasic() {
        System.out.println("\n=== List 基本类型 ===");
        String key = "test:list:basic";

        // rightPush：从右边追加，顺序 [1, 2, 3]
        redis.opsForList().rightPush(key, 1);
        redis.opsForList().rightPush(key, 2);
        redis.opsForList().rightPush(key, 3);

        check("index(0)", 1, redis.opsForList().index(key, 0, Integer.class));
        check("index(1)", 2, redis.opsForList().index(key, 1, Integer.class));
        check("index(2)", 3, redis.opsForList().index(key, 2, Integer.class));
        check("size", 3L, redis.opsForList().size(key));
    }

    @Test
    @Tag("list")
    @DisplayName("List — leftPush 顺序反转陷阱")
    void testListLeftPushOrder() {
        System.out.println("\n=== List leftPush 顺序陷阱 ===");
        String key = "test:list:order";

        // ⚠️ leftPush 是头部插入！连续 push 1, 2, 3，List 实际是 [3, 2, 1]
        redis.opsForList().leftPush(key, 1); // [1]
        redis.opsForList().leftPush(key, 2); // [2, 1]
        redis.opsForList().leftPush(key, 3); // [3, 2, 1]

        check("leftPush(1,2,3) → index(0) 应该是 3", 3, redis.opsForList().index(key, 0, Integer.class));
        check("leftPush(1,2,3) → index(1) 应该是 2", 2, redis.opsForList().index(key, 1, Integer.class));
        check("leftPush(1,2,3) → index(2) 应该是 1", 1, redis.opsForList().index(key, 2, Integer.class));
    }

    @Test
    @Tag("list")
    @DisplayName("List — range 范围查询")
    void testListRange() {
        System.out.println("\n=== List range ===");
        String key = "test:list:range";

        redis.opsForList().rightPush(key, 1);
        redis.opsForList().rightPush(key, 2);
        redis.opsForList().rightPush(key, 3);
        redis.opsForList().rightPush(key, 4);

        List<Integer> range = redis.opsForList().range(key, 1, 3, Integer.class);
        check("range(1,3) 结果", Arrays.asList(2, 3, 4), range);
    }

    @Test
    @Tag("list")
    @DisplayName("List — remove 删除指定元素")
    void testListRemove() {
        System.out.println("\n=== List remove ===");
        String key = "test:list:remove";

        redis.opsForList().rightPush(key, "a");
        redis.opsForList().rightPush(key, "b");
        redis.opsForList().rightPush(key, "c");

        check("删除前 size", 3L, redis.opsForList().size(key));

        redis.opsForList().remove(key, 1, "b");

        check("删除后 size", 2L, redis.opsForList().size(key));
    }

    // ==================== Set 操作 ====================

    @Test
    @Tag("set")
    @DisplayName("Set — add / size / isMember / remove")
    void testSetBasic() {
        System.out.println("\n=== Set 基本操作 ===");
        String key = "test:set";

        redis.opsForSet().add(key, "a", "b", "c");

        check("size", 3L, redis.opsForSet().size(key));
        checkTrue("contains(a)", redis.opsForSet().isMember(key, "a"));
        checkFalse("contains(z)", redis.opsForSet().isMember(key, "z"));

        redis.opsForSet().remove(key, "a");

        check("删除后 size", 2L, redis.opsForSet().size(key));
        checkFalse("删除后 contains(a)", redis.opsForSet().isMember(key, "a"));
    }

    @Test
    @Tag("set")
    @DisplayName("Set — members（陷阱：String 加引号）")
    void testSetMembers() {
        System.out.println("\n=== Set members（陷阱：String 加引号）===");
        String key = "test:set:members";

        redis.opsForSet().add(key, "java", "redis", "spring");

        Set<String> members = redis.opsForSet().members(key, String.class);

        check("members size", 3, members.size());
        // ⚠️ String 被 ObjectMapper 加引号存储
        checkTrue("members 包含 \"java\"", members.contains("\"java\""));
        checkTrue("members 包含 \"redis\"", members.contains("\"redis\""));
        checkTrue("members 包含 \"spring\"", members.contains("\"spring\""));
    }

    // ==================== Key 操作 ====================

    @Test
    @Tag("key")
    @DisplayName("Key 操作 — set / get / delete")
    void testKeyOps() {
        System.out.println("\n=== Key 操作 ===");

        redis.set("test:keyops", "hello");
        checkNotNull("set 后 get", redis.get("test:keyops", String.class));

        redis.delete("test:keyops");
        checkNull("delete 后 get", redis.get("test:keyops", String.class));
    }

    @Test
    @Tag("key")
    @DisplayName("set 带过期时间（陷阱：String 加引号）")
    void testSetWithTimeout() {
        System.out.println("\n=== 带过期时间（陷阱：String 加引号）===");

        redis.set("test:timeout", "temp", Duration.ofSeconds(10));
        // ⚠️ String 加引号
        check("get String（加引号）", "\"temp\"", redis.get("test:timeout", String.class));
    }

    // ==================== null 处理 ====================

    @Test
    @Tag("null")
    @DisplayName("null 处理 — 不存在的 key 返回 null")
    void testNullHandling() {
        System.out.println("\n=== null 处理 ===");

        checkNull("不存在的 key → Integer", redis.get("test:notexist", Integer.class));
        checkNull("不存在的 key → String", redis.get("test:notexist", String.class));
        checkNull("不存在的 key → LocalDateTime", redis.get("test:notexist", LocalDateTime.class));
    }

    @Test
    @Tag("null")
    @DisplayName("get 带默认值 — key 不存在返回默认值")
    void testGetWithDefault() {
        System.out.println("\n=== get 带默认值 ===");

        Integer defaultValue = -1;
        Integer result = redis.get("test:notexist", Integer.class, defaultValue);
        check("默认值", defaultValue, result);
    }

    // ==================== 综合场景 ====================

    @Test
    @Tag("integration")
    @DisplayName("综合场景 — 模拟用户信息 Hash")
    void testRealWorld() {
        System.out.println("\n=== 综合场景：用户信息 ===");
        String userKey = "test:user:1001";

        redis.opsForHash().put(userKey, "id", 1001);
        redis.opsForHash().put(userKey, "name", "张三");
        redis.opsForHash().put(userKey, "balance", new BigDecimal("8888.88"));
        redis.opsForHash().put(userKey, "active", true);
        redis.opsForHash().put(userKey, "lastLogin", LocalDateTime.of(2026, 8, 1, 10, 0));

        check("user.id", 1001, redis.opsForHash().get(userKey, "id", Integer.class));
        check("user.name（加引号）", "\"张三\"", redis.opsForHash().get(userKey, "name", String.class));
        check("user.balance", new BigDecimal("8888.88"), redis.opsForHash().get(userKey, "balance", BigDecimal.class));
        check("user.active", true, redis.opsForHash().get(userKey, "active", Boolean.class));
        checkNotNull("user.lastLogin", redis.opsForHash().get(userKey, "lastLogin", LocalDateTime.class));
    }

    // ==================== 错误用法 / 类型不匹配 ====================

    @Test
    @Tag("error")
    @DisplayName("类型不匹配 — 存 String 读 Integer 返回 null")
    void testMismatchStringToInteger() {
        System.out.println("\n=== 错误用法：存 String 读 Integer ===");

        redis.set("test:mismatch", "abc");

        // 读 String → 期望 "abc"
        String strResult = redis.get("test:mismatch", String.class);
        System.out.printf("  存 \"abc\" 读 String → 期望: abc, 结果: %s, %s%n",
                strResult, "abc".equals(strResult) ? "✅ 成立" : "❌ 不成立");

        // 读 Integer → 期望 null（类型不匹配，无法转换）
        Integer intResult = redis.get("test:mismatch", Integer.class);
        System.out.printf("  存 \"abc\" 读 Integer → 期望: null, 结果: %s, %s%n",
                intResult, intResult == null ? "✅ 成立（返回null）" : "❌ 不成立（应该返回null）");
        assertNull(intResult, "类型不匹配应返回 null");
    }

    @Test
    @Tag("error")
    @DisplayName("类型不匹配 — 存 Integer 读 String（加引号）")
    void testMismatchIntegerToString() {
        System.out.println("\n=== 错误用法：存 Integer 读 String ===");

        redis.set("test:int2str", 12345);

        // 读 Integer → 期望 12345
        Integer intResult = redis.get("test:int2str", Integer.class);
        System.out.printf("  存 12345 读 Integer → 期望: 12345, 结果: %s, %s%n",
                intResult, Integer.valueOf(12345).equals(intResult) ? "✅ 成立" : "❌ 不成立");

        // 读 String → 期望 "12345"（JSON 数字转字符串，加引号）
        String strResult = redis.get("test:int2str", String.class);
        System.out.printf("  存 12345 读 String → 期望: \"12345\", 结果: %s, %s%n",
                strResult, "\"12345\"".equals(strResult) ? "✅ 成立" : "❌ 不成立");
    }

    @Test
    @Tag("error")
    @DisplayName("类型不匹配 — 存 User2 读 String 返回 JSON")
    void testMismatchObjectType() {
        System.out.println("\n=== 错误用法：存 User2 读 String ===");

        User2 user = new User2();
        user.setName("tom");
        redis.set("test:user2str", user);

        // 读 User2 → 正常
        User2 userResult = redis.get("test:user2str", User2.class);
        System.out.printf("  存 User2 读 User2 → 期望: User2(name=tom), 结果: %s, %s%n",
                userResult, "tom".equals(userResult.getName()) ? "✅ 成立" : "❌ 不成立");

        // 读 String → 期望 JSON 字符串
        String strResult = redis.get("test:user2str", String.class);
        System.out.printf("  存 User2 读 String → 期望: JSON字符串, 结果: %s%n", strResult);
        checkNotNull("存对象读 String 不应为 null", strResult);
    }

    @Test
    @Tag("error")
    @DisplayName("JSON 损坏 — 读 Integer 返回 null，读 String 返回原始值")
    void testCorruptedJson() {
        System.out.println("\n=== 错误用法：JSON 损坏 ===");

        // 直接写入非法 JSON
        redis.set("test:corrupted", "this is not json {{{");

        // 读 Integer → 期望 null（转换失败）
        Integer intResult = redis.get("test:corrupted", Integer.class);
        System.out.printf("  存非法JSON 读 Integer → 期望: null, 结果: %s, %s%n",
                intResult, intResult == null ? "✅ 成立（返回null）" : "❌ 不成立");
        assertNull(intResult, "非法 JSON 应返回 null");

        // 读 String → 期望原始字符串
        String strResult = redis.get("test:corrupted", String.class);
        System.out.printf("  存非法JSON 读 String → 期望: 原字符串, 结果: %s%n", strResult);
    }

    @Test
    @Tag("error")
    @DisplayName("key 类型不匹配 — 存 String 用 Hash/List 读返回 null")
    void testWrongKeyType() {
        System.out.println("\n=== 错误用法：key 类型不匹配 ===");

        // 存 String 类型
        redis.set("test:keytype", "hello");

        // 用 Hash 读 → 期望 null（key 存在但不是 Hash）
        Object hashResult = redis.opsForHash().get("test:keytype", "field", String.class);
        System.out.printf("  存 String 用 Hash.get 读 → 期望: null, 结果: %s, %s%n",
                hashResult, hashResult == null ? "✅ 成立（类型不匹配返回null）" : "❌ 不成立");

        // 用 List 读 → 期望 null
        Object listResult = redis.opsForList().index("test:keytype", 0, String.class);
        System.out.printf("  存 String 用 List.index 读 → 期望: null, 结果: %s, %s%n",
                listResult, listResult == null ? "✅ 成立（类型不匹配返回null）" : "❌ 不成立");
    }

    @Test
    @Tag("error")
    @DisplayName("枚举值不存在 — 读枚举返回 null")
    void testEnumInvalidValue() {
        System.out.println("\n=== 错误用法：枚举值不存在 ===");

        // 存一个不存在的枚举值
        redis.set("test:enum:invalid", "NOT_EXIST");

        // 读枚举 → 期望 null（枚举值不存在）
        Status result = redis.get("test:enum:invalid", Status.class);
        System.out.printf("  存 \"NOT_EXIST\" 读 Status → 期望: null, 结果: %s, %s%n",
                result, result == null ? "✅ 成立（无效枚举返回null）" : "❌ 不成立");
        assertNull(result, "无效枚举值应返回 null");
    }

    @Test
    @Tag("datetime")
    @DisplayName("LocalDateTime.now() 纳秒丢失陷阱演示")
    void testDateNanosecondsLost() {
        System.out.println("\n=== 错误用法：LocalDateTime.now() 纳秒丢失 ===");

        // ❌ 错误用法：用 now()（含纳秒）
        LocalDateTime now = LocalDateTime.now();
        redis.set("test:nano", now);
        LocalDateTime result = redis.get("test:nano", LocalDateTime.class);

        System.out.printf("  存 now() → 期望: %s, 结果: %s%n", now, result);
        boolean match = now.equals(result);
        System.out.printf("  是否相等: %s%n", match ? "✅ 成立" : "❌ 不成立（纳秒丢失！）");

        // 说明：这个测试展示了为什么不能用 now()
        if (!match) {
            System.out.println("  ⚠️ 结论：纳秒部分丢失，秒级精度保留");
            System.out.println("     存: " + now + " (纳秒=" + now.getNano() + ")");
            System.out.println("     取: " + result + " (纳秒=" + result.getNano() + ")");
        }
    }
}
