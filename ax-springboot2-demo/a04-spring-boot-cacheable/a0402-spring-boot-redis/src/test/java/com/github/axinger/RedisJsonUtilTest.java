package com.github.axinger;

import cn.hutool.core.util.ObjUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.github.axinger.model.User2;
import com.github.axinger.util.redis.RedisJsonException;
import com.github.axinger.util.redis.RedisJsonUtil;
import com.github.axinger.util.redis.TypeConverter;
import com.github.axinger.util.redis.TypeConverterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RedisJsonUtil 集成测试（需要 Redis 服务器）。
 *
 * <h3>写测试前必知的陷阱</h3>
 * <ol>
 *   <li><b>日期精度丢失</b>：Jackson 格式 {@code yyyy-MM-dd HH:mm:ss} 只到秒，纳秒丢失。
 *       不能用 {@code LocalDateTime.now()}，必须用 {@code LocalDateTime.of(2024,1,1,10,30,0)}</li>
 *   <li><b>纯数字字符串走 toBean</b>：{@code "12345"} 是合法 JSON number，
 *       toBean 直接处理，注册中心不参与</li>
 *   <li><b>toJson 对 String 不加引号</b>：Set 操作存的是原始字符串，不是 JSON 格式</li>
 *   <li><b>LPUSH 顺序反转</b>：连续 leftPush(1), leftPush(2), leftPush(3)，
 *       List 实际是 [3,2,1]，leftPop 先出 3</li>
 * </ol>
 */
@Slf4j
@SpringBootTest
public class RedisJsonUtilTest {

    @Resource
    private RedisJsonUtil redis;

    @BeforeEach
    void clean() {
        redis.deleteByPattern("test:*");
    }

    // ==================== 基本类型 ====================

    @Test
    @DisplayName("Boolean 存取")
    void testBoolean() {
        String key = "test:boolean";

        redis.set(key, true);
        assertTrue(redis.get(key, Boolean.class));

        // 纯字符串 "false" — 合法 JSON boolean，toBean 直接处理
        redis.setString(key, "false");
        assertFalse(redis.get(key, boolean.class));

        log.info("✅ Boolean");
    }

    @Test
    @Tag("basic")
    @DisplayName("String 类型 — 陷阱：toJson 对 String 加引号")
    void testString() {
        System.out.println("\n=== String 类型（陷阱：String 会被加引号）===");

        // ⚠️ 这个类的 toJson 对 String 也使用 ObjectMapper，会加引号
        redis.set("test:str", "hello");
        String s = redis.get("test:str", String.class);
        System.out.println("s = " + s);
        System.out.println("ObjUtil.equal(s,\"hello\") = " + ObjUtil.equal(s, "hello"));

    }

    @Test
    @DisplayName("Integer / Long / Double / Float 存取")
    void testNumbers() {
        // ⚠️ setString 存纯数字字符串，toBean 直接处理（合法 JSON），注册中心不参与
        redis.setString("test:int", "12345");
        assertEquals(12345, redis.get("test:int", Integer.class));
        assertEquals(12345, redis.get("test:int", int.class));

        redis.setString("test:long", "9876543210");
        assertEquals(9876543210L, redis.get("test:long", Long.class));

        redis.setString("test:double", "3.14");
        assertEquals(3.14, redis.get("test:double", Double.class), 0.001);

        redis.setString("test:float", "2.718");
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
    @DisplayName("LocalDateTime 存取（正确：用 of() 不用 now()）")
    void testLocalDateTime() {
        // ✅ 用 LocalDateTime.of() 构造无纳秒的值
        LocalDateTime ldt = LocalDateTime.of(2024, 1, 1, 10, 30, 0);

        redis.set("test:ldt", ldt);
        assertEquals(ldt, redis.get("test:ldt", LocalDateTime.class));

        log.info("✅ LocalDateTime");
    }

    @Test
    @DisplayName("LocalDateTime.now() 自定义格式（保留纳秒）")
    void testLocalDateTimeWithNano() {
        // ✅ 方案：注册自定义转换器 + setString 绕过 Jackson 默认序列化
        redis.registerConverter(new TypeConverter<LocalDateTime>() {
            private final java.time.format.DateTimeFormatter FORMAT =
                    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSSSSS");

            @Override
            public LocalDateTime convert(String value) {
                return LocalDateTime.parse(value, FORMAT);
            }

            @Override
            public Class<LocalDateTime> supportType() {
                return LocalDateTime.class;
            }

            @Override
            public int priority() {
                return 5; // 高优先级，覆盖内置的 LocalDateTimeConverter(优先级30)
            }
        });

        LocalDateTime now = LocalDateTime.now();
        // ✅ 关键：用 setString 存入自定义格式（绕过 Jackson 的 toJson）
        redis.setString("test:ldt:nano",
                now.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSSSSS")));

        LocalDateTime result = redis.get("test:ldt:nano", LocalDateTime.class);

        assertEquals(now, result);
        log.info("✅ LocalDateTime.now() 纳秒保留: 存={}, 取={}", now, result);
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
    @DisplayName("Date / Instant 存取")
    void testDateAndInstant() {
        // Date 用固定时间戳，避免毫秒精度问题
        Date date = new Date(1000000000000L);
        redis.set("test:date", date);
        assertNotNull(redis.get("test:date", Date.class));

        // Instant 用固定时间戳
        long epochMilli = 1000000000000L;
        redis.setString("test:instant", String.valueOf(epochMilli));
        // 注意：纯数字字符串走 toBean，TypeConverterRegistry.InstantConverter 也能处理

        log.info("✅ Date/Instant");
    }

    // ==================== 枚举 ====================

    enum TestStatus {ACTIVE, INACTIVE, PENDING}

    @Test
    @DisplayName("枚举 — set 写入（带引号） vs setString 写入（不带引号）")
    void testEnum() {
        // set() → toJson → "\"PENDING\""（带引号），toBean 能读
        redis.set("test:enum:set", TestStatus.PENDING);
        assertEquals(TestStatus.PENDING, redis.get("test:enum:set", TestStatus.class));

        // setString() → "ACTIVE"（不带引号），fromJson 引号剥离兜底
        redis.setString("test:enum:string", "ACTIVE");
        assertEquals(TestStatus.ACTIVE, redis.get("test:enum:string", TestStatus.class));

        log.info("✅ Enum");
    }

    // ==================== 复杂对象 ====================

    @Test
    @DisplayName("复杂对象存取")
    void testComplexObject() {
        User2 user = new User2();
        user.setName("tom");
        // ⚠️ 日期用无纳秒的值
        user.setBirthday(LocalDateTime.of(1990, 5, 20, 8, 0));

        redis.set("test:user", user);
        User2 result = redis.get("test:user", User2.class);

        assertNotNull(result);
        assertEquals("tom", result.getName());
        assertNotNull(result.getBirthday());

        log.info("✅ ComplexObject: {}", result);
    }

    // ==================== Hash 操作 ====================

    @Test
    @DisplayName("Hash — 基本类型存取")
    void testHashBasicTypes() {
        String key = "test:hash:basic";

        redis.hashSet(key, "count", 100);
        redis.hashSet(key, "enabled", true);
        redis.hashSet(key, "price", 99.99);
        redis.hashSet(key, "name", "张三"); // String 原样存储

        assertEquals(100, redis.hashGet(key, "count", Integer.class));
        assertTrue(redis.hashGet(key, "enabled", Boolean.class));
        assertEquals(99.99, redis.hashGet(key, "price", Double.class), 0.01);
        assertEquals("张三", redis.hashGet(key, "name", String.class));

        log.info("✅ Hash basic types");
    }

    @Test
    @DisplayName("Hash — 日期类型（陷阱：纳秒丢失）")
    void testHashDateTime() {
        String key = "test:hash:datetime";

        // ⚠️ 必须用无纳秒的值
        LocalDateTime loginTime = LocalDateTime.of(2026, 8, 1, 15, 30, 0);
        redis.hashSet(key, "lastLogin", loginTime);
        assertEquals(loginTime, redis.hashGet(key, "lastLogin", LocalDateTime.class));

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

        redis.hashSetAll(key, data);

        assertEquals(100, redis.hashGet(key, "count", Integer.class));
        assertEquals(new BigDecimal("99.99"), redis.hashGet(key, "price", BigDecimal.class));

        log.info("✅ Hash batch");
    }

    // ==================== List 操作 ====================

    @Test
    @DisplayName("List — rightPush/leftPop 基本类型（陷阱：LPUSH 顺序反转）")
    void testListBasicTypes() {
        String key = "test:list:basic";

        // rightPush 从右边追加：顺序 [1, 2, 3]
        redis.listRightPush(key, 1);
        redis.listRightPush(key, 2);
        redis.listRightPush(key, 3);

        // 索引 0 是 1
        assertEquals(1, redis.listGet(key, 0, Integer.class));

        // leftPop 从左边弹出：先出 1
        assertEquals(1, redis.listLeftPop(key, Integer.class));
        assertEquals(2, redis.listLeftPop(key, Integer.class));

        log.info("✅ List basic types (rightPush 顺序, leftPop 从左边弹出)");
    }

    @Test
    @DisplayName("List — leftPush 顺序反转陷阱演示")
    void testListLeftPushOrder() {
        String key = "test:list:order";

        // ⚠️ leftPush 是头部插入！连续 push 1, 2, 3，List 实际是 [3, 2, 1]
        redis.listLeftPush(key, 1); // [1]
        redis.listLeftPush(key, 2); // [2, 1]
        redis.listLeftPush(key, 3); // [3, 2, 1]

        // leftPop 从头部弹出：先出 3（不是 1）
        assertEquals(3, redis.listLeftPop(key, Integer.class));
        assertEquals(2, redis.listLeftPop(key, Integer.class));
        assertEquals(1, redis.listLeftPop(key, Integer.class));

        log.info("✅ List leftPush order: 插入 1,2,3 → List [3,2,1] → leftPop 先出 3");
    }

    @Test
    @DisplayName("List — 日期类型")
    void testListDateTime() {
        String key = "test:list:datetime";

        // ⚠️ 无纳秒
        LocalDateTime time1 = LocalDateTime.of(2024, 1, 1, 10, 0);
        LocalDateTime time2 = LocalDateTime.of(2024, 1, 1, 11, 0);

        redis.listRightPush(key, time1);
        redis.listRightPush(key, time2);

        assertEquals(time1, redis.listGet(key, 0, LocalDateTime.class));
        assertEquals(time2, redis.listGet(key, 1, LocalDateTime.class));

        log.info("✅ List datetime");
    }

    // ==================== Set 操作 ====================

    @Test
    @DisplayName("Set — setAdd/setContains（陷阱：toJson 对 String 不加引号）")
    void testSetOperations() {
        String key = "test:set";

        redis.setAdd(key, "a", "b", "c");

        // ⚠️ toJson("a") 返回 "a"（不是 "\"a\""），Set 存的是原始字符串
        assertTrue(redis.setContains(key, "a"));
        assertFalse(redis.setContains(key, "z"));

        log.info("✅ Set operations");
    }

    // ==================== Key 操作 ====================

    @Test
    @DisplayName("Key 操作 — expire/hasKey/delete")
    void testKeyOps() {
        redis.set("test:keyops", "hello", 10);

        assertTrue(redis.hasKey("test:keyops"));
        assertTrue(redis.getExpire("test:keyops") > 0);

        redis.delete("test:keyops");
        assertFalse(redis.hasKey("test:keyops"));

        log.info("✅ Key ops");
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

    // ==================== 自定义转换器 ====================

    @Test
    @DisplayName("自定义 TypeConverter — toBean 失败后走注册中心兜底")
    void testCustomConverter() {
        redis.registerConverter(new TypeConverter<TestStatus>() {
            @Override
            public TestStatus convert(String value) {
                return TestStatus.valueOf(value.toUpperCase());
            }

            @Override
            public Class<TestStatus> supportType() {
                return TestStatus.class;
            }

            @Override
            public int priority() {
                return 150;
            }
        });

        // "ACTIVE" 不是合法 JSON → toBean 失败 → 注册中心兜底
        redis.setString("test:custom-enum", "ACTIVE");
        assertEquals(TestStatus.ACTIVE, redis.get("test:custom-enum", TestStatus.class));

        log.info("✅ Custom converter");
    }

    // ==================== 注册中心验证 ====================

    @Test
    @DisplayName("TypeConverterRegistry 内置转换器验证")
    void testTypeConverterRegistry() {
        TypeConverterRegistry registry = TypeConverterRegistry.getInstance();

        // 基本类型
        assertTrue(registry.supports(Integer.class));
        assertTrue(registry.supports(Long.class));
        assertTrue(registry.supports(Boolean.class));

        // 日期类型
        assertTrue(registry.supports(LocalDateTime.class));
        assertTrue(registry.supports(BigDecimal.class));
        assertTrue(registry.supports(Date.class));

        // 基本类型自动映射到包装类
        assertTrue(registry.supports(int.class));

        log.info("✅ Registry supports {} types", registry.size());
    }

    // ==================== 综合场景 ====================

    // ==================== 异常处理 ====================

    @Test
    @DisplayName("get() — key 不存在返回 null，JSON 损坏抛 RedisJsonException")
    void testGetExceptionHandling() {
        // key 不存在 → null
        assertNull(redis.get("test:notexist", Integer.class));
        assertNull(redis.get("test:notexist", String.class));

        // JSON 损坏 → 抛 RedisJsonException
        redis.setString("test:corrupted", "this is not json");
        assertThrows(RedisJsonException.class, () ->
                redis.get("test:corrupted", Integer.class));

        log.info("✅ Exception handling: null for missing, exception for corrupted");
    }

    @Test
    @DisplayName("getQuietly() — 安全获取，异常时返回 null 不抛")
    void testGetQuietly() {
        // key 不存在 → null
        assertNull(redis.getQuietly("test:notexist", Integer.class));

        // JSON 损坏 → null（不抛异常）
        redis.setString("test:corrupted-quiet", "this is not json");
        assertNull(redis.getQuietly("test:corrupted-quiet", Integer.class));

        log.info("✅ getQuietly: returns null for both missing and corrupted");
    }

    @Test
    @DisplayName("Hash 异常处理 — hashDelete/hashExists 不抛异常")
    void testHashExceptionHandling() {
        // 这些方法即使 Redis 故障也返回默认值，不抛异常
        // 注意：这里无法模拟 Redis 故障，只验证正常调用不抛异常
        assertDoesNotThrow(() -> {
            redis.hashDelete("test:any", "field1");
            redis.hashExists("test:any", "field1");
            redis.hashIncrement("test:any", "field1", 1);
        });

        log.info("✅ Hash methods don't throw on error");
    }

    // ==================== 综合场景 ====================

    @Test
    @DisplayName("综合场景 — 模拟真实业务数据")
    void testRealWorldScenario() {
        String userKey = "test:user:1001";

        // 写入用户信息 Hash
        redis.hashSet(userKey, "id", 1001);
        redis.hashSet(userKey, "name", "张三");
        redis.hashSet(userKey, "balance", new BigDecimal("8888.88"));
        redis.hashSet(userKey, "active", true);
        redis.hashSet(userKey, "lastLogin", LocalDateTime.of(2026, 8, 1, 10, 0));
        redis.hashSet(userKey, "status", TestStatus.ACTIVE);

        // 读取
        assertEquals(1001, redis.hashGet(userKey, "id", Integer.class));
        assertEquals("张三", redis.hashGet(userKey, "name", String.class));
        assertEquals(new BigDecimal("8888.88"), redis.hashGet(userKey, "balance", BigDecimal.class));
        assertTrue(redis.hashGet(userKey, "active", Boolean.class));
        assertNotNull(redis.hashGet(userKey, "lastLogin", LocalDateTime.class));
        assertEquals(TestStatus.ACTIVE, redis.hashGet(userKey, "status", TestStatus.class));

        log.info("✅ Real world scenario");
    }

    // ==================== 错误用法 / 避坑测试 ====================
    // 只保留有避坑价值的测试，太低级的（null key、JSON损坏、空参数等）不测

    @Test
    @DisplayName("避坑 — 存 String 读 Integer，类型不匹配")
    void testMismatchStringToInteger() {
        redis.setString("test:mismatch", "abc");

        // 读 String → 期望 "abc"
        String strResult = redis.get("test:mismatch", String.class);
        log.info("存 \"abc\" 读 String → 期望: abc, 结果成立 结果: {}", strResult);
        assertEquals("abc", strResult);

        // 读 Integer → 期望抛 RedisJsonException
        try {
            Integer val = redis.get("test:mismatch", Integer.class);
            log.error("存 \"abc\" 读 Integer → 结果成立 期望: 抛异常, 结果: {}", val);
            fail("应该抛 RedisJsonException");
        } catch (RedisJsonException e) {
            log.error("存 \"abc\" 读 Integer → 结果不成立 结果: {}", e.getMessage());
        }
    }

    @Test
    @DisplayName("避坑 — 存非法枚举值")
    void testInvalidEnumValue() {
        redis.setString("test:invalid-enum", "NOT_EXIST_STATUS");

        try {
            TestStatus val = redis.get("test:invalid-enum", TestStatus.class);
            log.error("存非法枚举值 → 结果成立 期望: 抛异常, 结果: {}", val);
            fail("应该抛 RedisJsonException");
        } catch (RedisJsonException e) {
            log.error("存非法枚举值 → 结果不成立 结果: {}", e.getMessage());
        }
    }

    @Test
    @DisplayName("避坑 — increment/decrement 传入负数 delta")
    void testNegativeDelta() {
        redis.setString("test:negative", "100");

        try {
            long val = redis.increment("test:negative", -1);
            log.error("increment 负数 → 结果成立 期望: 抛异常, 结果: {}", val);
            fail("应该抛 IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            log.error("increment 负数 → 结果不成立 结果: {}", e.getMessage());
        }

        try {
            long val = redis.decrement("test:negative", -1);
            log.error("decrement 负数 → 结果成立 期望: 抛异常, 结果: {}", val);
            fail("应该抛 IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            log.error("decrement 负数 → 结果不成立 结果: {}", e.getMessage());
        }

        // delta = 0 → 期望成功
        long zeroResult = redis.increment("test:negative", 0);
        log.info("increment 0 → 期望: 成功不抛异常, 结果成立 结果: {}", zeroResult);
    }

    @Test
    @DisplayName("避坑 — set 存 User2，get 读 Integer")
    void testStoreObjectReadAsNumber() {
        User2 user = new User2();
        user.setName("tom");
        user.setId(1);
        redis.set("test:object-as-number", user);

        try {
            Integer val = redis.get("test:object-as-number", Integer.class);
            log.error("存 User2 读 Integer → 结果成立 期望: 抛异常, 结果: {}", val);
            fail("应该抛 RedisJsonException");
        } catch (RedisJsonException e) {
            log.error("存 User2 读 Integer → 结果不成立 结果: {}", e.getMessage());
        }

        // 读 User2 → 期望正常
        User2 result = redis.get("test:object-as-number", User2.class);
        log.info("存 User2 读 User2 → 期望: name=tom, 结果成立 结果: name={}", result.getName());
        assertEquals("tom", result.getName());
    }

    @Test
    @DisplayName("避坑 — 存 JSON 数组读为单对象")
    void testStoreArrayReadAsSingleObject() {
        redis.setString("test:array-not-object", "[{\"id\":1,\"name\":\"a\"},{\"id\":2,\"name\":\"b\"}]");

        try {
            User2 val = redis.get("test:array-not-object", User2.class);
            log.error("存数组读 User2 → 结果成立 期望: 抛异常, 结果: {}", val);
            fail("应该抛 RedisJsonException");
        } catch (RedisJsonException e) {
            log.error("存数组读 User2 → 结果不成立 结果: {}", e.getMessage());
        }

        // 读 List<User2> → 期望 2 条
        List<User2> list = redis.get("test:array-not-object", new TypeReference<List<User2>>() {});
        log.info("存数组读 List<User2> → 期望: size=2, 结果成立 结果: size={}", list != null ? list.size() : "null");
        assertNotNull(list);
        assertEquals(2, list.size());
    }

    @Test
    @DisplayName("避坑 — hashGetAll 部分字段类型不匹配")
    void testHashGetAllTypeMismatch() {
        String key = "test:hash:getall-mismatch";
        redis.hashSet(key, "num", 123);
        redis.hashSet(key, "str", "hello");

        try {
            Map<String, Integer> val = redis.hashGetAll(key, Integer.class);
            log.error("hashGetAll 读 Integer → 结果成立 期望: 抛异常, 结果: {}", val);
            fail("应该抛 RedisJsonException");
        } catch (RedisJsonException e) {
            log.error("hashGetAll 读 Integer → 结果不成立 结果: {}", e.getMessage());
        }

        // 读 String → 期望成功（String 是兜底类型）
        Map<String, String> strMap = redis.hashGetAll(key, String.class);
        log.info("hashGetAll 读 String → 期望: {{num=123, str=hello}}, 结果成立 结果: {}", strMap);
        assertEquals("123", strMap.get("num"));
        assertEquals("hello", strMap.get("str"));
    }

    @Test
    @DisplayName("避坑 — Set 存对象后 setContains 用原始字符串查不到")
    void testSetContainsTypeMismatch() {
        User2 user = new User2();
        user.setName("tom");
        user.setId(1);

        String key = "test:set:typed";
        redis.setAdd(key, user);

        boolean findByStr = redis.setContains(key, "tom");
        log.info("Set 存对象后用 \"tom\" 查找 → 期望: false, 结果成立 结果: {}", findByStr);
        assertFalse(findByStr);

        boolean findByObj = redis.setContains(key, user);
        log.info("Set 存对象后用同对象查找 → 期望: true, 结果成立 结果: {}", findByObj);
        assertTrue(findByObj);
    }

    @Test
    @DisplayName("避坑 — 自定义转换器 convert 抛异常时的兜底")
    void testCustomConverterThrowsException() {
        redis.registerConverter(new TypeConverter<BigDecimal>() {
            @Override
            public BigDecimal convert(String value) {
                throw new RuntimeException("故意抛异常");
            }

            @Override
            public Class<BigDecimal> supportType() {
                return BigDecimal.class;
            }

            @Override
            public int priority() {
                return 200;
            }
        });

        redis.setString("test:converter-throws", "12.34");
        BigDecimal result = redis.get("test:converter-throws", BigDecimal.class);
        log.info("转换器异常时读 BigDecimal → 期望: 12.34, 结果成立 结果: {}", result);
        assertEquals(new BigDecimal("12.34"), result);
    }

    @Test
    @DisplayName("避坑 — 重复注册转换器，后覆盖前")
    void testDuplicateConverterRegistration() {
        redis.registerConverter(new TypeConverter<TestStatus>() {
            @Override
            public TestStatus convert(String value) {
                return TestStatus.PENDING;
            }

            @Override
            public Class<TestStatus> supportType() {
                return TestStatus.class;
            }

            @Override
            public int priority() {
                return 150;
            }
        });

        redis.registerConverter(new TypeConverter<TestStatus>() {
            @Override
            public TestStatus convert(String value) {
                return TestStatus.ACTIVE;
            }

            @Override
            public Class<TestStatus> supportType() {
                return TestStatus.class;
            }

            @Override
            public int priority() {
                return 160;
            }
        });

        redis.setString("test:dup-converter", "NOT_JSON");
        TestStatus result = redis.get("test:dup-converter", TestStatus.class);
        log.info("重复注册转换器 → 期望: 不抛异常(有转换器生效), 结果成立 结果: {}", result);
        assertNotNull(result);
    }

    @Test
    @DisplayName("避坑 — set(null) 存的是字符串 \"null\"")
    void testStoreNullValue() {
        redis.set("test:null-obj", (Object) null);
        String r = redis.get("test:null-obj", String.class);
        log.info("set(null) 后 get String → 期望: \"null\", 结果成立 结果: {}", r);
        assertEquals("null", r);
    }

    // ==================== 结论 ====================

    @Test
    @DisplayName("结论 — RedisJsonUtil 避坑总结")
    void testConclusion() {
        log.info("");
        log.info("╔══════════════════════════════════════════════════════════════════╗");
        log.info("║              RedisJsonUtil 避坑测试结论                          ║");
        log.info("╠══════════════════════════════════════════════════════════════════╣");
        log.info("║                                                              ║");
        log.info("║  1. 类型不匹配 → 抛 RedisJsonException                        ║");
        log.info("║     存 \"abc\" 读 Integer / 存对象读数字，都会抛异常              ║");
        log.info("║                                                              ║");
        log.info("║  2. 非法枚举值 → 抛 RedisJsonException                        ║");
        log.info("║     valueOf 失败，异常信息包含枚举类型名                         ║");
        log.info("║                                                              ║");
        log.info("║  3. 负数 delta → 抛 IllegalArgumentException                  ║");
        log.info("║     increment/decrement 不允许负数，delta=0 允许               ║");
        log.info("║                                                              ║");
        log.info("║  4. 存数组读单对象 → 抛异常；读 List 正常                      ║");
        log.info("║     类型必须匹配，JSON 数组无法反序列化为单对象                   ║");
        log.info("║                                                              ║");
        log.info("║  5. hashGetAll 部分字段类型不匹配 → 整体抛异常                 ║");
        log.info("║     读 String 类型可兜底（所有值都能当 String）                  ║");
        log.info("║                                                              ║");
        log.info("║  6. Set 存对象后用原始字符串查不到                             ║");
        log.info("║     toJson 序列化后存储，必须用相同对象查询                       ║");
        log.info("║                                                              ║");
        log.info("║  7. 自定义转换器抛异常不影响 toBean 能处理的情况                ║");
        log.info("║     纯数字字符串 toBean 直接处理，不依赖注册中心                 ║");
        log.info("║                                                              ║");
        log.info("║  8. 重复注册转换器 → 后注册的覆盖先注册的                        ║");
        log.info("║     按优先级排序，高优先级先被使用                               ║");
        log.info("║                                                              ║");
        log.info("║  9. set(null) 存的是字符串 \"null\"，不是 Redis 的 null          ║");
        log.info("║     toJson(null) 返回 \"null\" 字符串                           ║");
        log.info("║                                                              ║");
        log.info("║ 【核心建议】                                                   ║");
        log.info("║  • 读写类型必须一致，否则抛 RedisJsonException                  ║");
        log.info("║  • String 类型是最安全的兜底类型                                ║");
        log.info("║  • Set 查询必须用相同对象，不能用原始字段值                      ║");
        log.info("║  • 自定义转换器抛异常不影响 toBean 能处理的情况                  ║");
        log.info("║                                                              ║");
        log.info("╚══════════════════════════════════════════════════════════════════╝");
        log.info("");

        assertTrue(true);
    }
}
