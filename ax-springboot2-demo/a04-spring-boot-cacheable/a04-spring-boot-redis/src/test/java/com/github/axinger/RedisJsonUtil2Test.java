package com.github.axinger;

import com.github.axinger.model.User2;
import com.github.axinger.util.redis.RedisJsonUtil2;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RedisJsonUtil 测试 — 纯 JSON 存取, Jackson 自动类型转换
 */
@Slf4j
@SpringBootTest
public class RedisJsonUtil2Test {

    @Resource
    private RedisJsonUtil2 util;

    @Test
    @DisplayName("清理测试数据")
    void testClean() {
        Long n = util.delPattern("demo0402:test2:*");
        log.info("清理了 {} 个key", n);
    }

    // ==================== 基本类型 ====================

    @Test
    @DisplayName("Boolean 存取")
    void testBoolean() {
        util.set("demo0402:test2:bool", true);
        assertTrue(util.get("demo0402:test2:bool", Boolean.class));
        log.info("✅ Boolean");

        util.setString("demo0402:test2:bool", "false");
        assertFalse(util.get("demo0402:test2:bool", Boolean.class));
    }

    @Test
    @DisplayName("Integer / Long / Double / Float 存取")
    void testNumbers() {
        util.set("demo0402:test2:int", 42);
        assertEquals(Integer.valueOf(42), util.get("demo0402:test2:int", Integer.class));
        assertEquals(42, (int) util.get("demo0402:test2:int", int.class));

        util.set("demo0402:test2:long", 9999L);
        assertEquals(Long.valueOf(9999), util.get("demo0402:test2:long", Long.class));

        util.set("demo0402:test2:double", 3.14);
        assertEquals(3.14, util.get("demo0402:test2:double", Double.class), 0.001);

        log.info("✅ Numbers: int={}, long={}, double={}",
                util.get("demo0402:test2:int", Integer.class),
                util.get("demo0402:test2:long", Long.class),
                util.get("demo0402:test2:double", Double.class));
    }

    @Test
    @DisplayName("BigDecimal / BigInteger 存取")
    void testBigNumbers() {
        util.set("demo0402:test2:bigdec", new BigDecimal("1234.56"));
        assertEquals(new BigDecimal("1234.56"), util.get("demo0402:test2:bigdec", BigDecimal.class));

        util.set("demo0402:test2:bigint", new BigInteger("1234567890"));
        assertEquals(new BigInteger("1234567890"), util.get("demo0402:test2:bigint", BigInteger.class));

        log.info("✅ BigNumbers: bigdec={}, bigint={}",
                util.get("demo0402:test2:bigdec", BigDecimal.class),
                util.get("demo0402:test2:bigint", BigInteger.class));
    }

    // ==================== 日期时间 ====================

    @Test
    @DisplayName("LocalDateTime / LocalDate / LocalTime 存取")
    void testJavaTime() {
        LocalDateTime ldt = LocalDateTime.of(2024, 1, 1, 10, 30);
        util.set("demo0402:test2:ldt", ldt);
        assertEquals(ldt, util.get("demo0402:test2:ldt", LocalDateTime.class));

        LocalDate ld = LocalDate.of(2024, 6, 15);
        util.set("demo0402:test2:ld", ld);
        assertEquals(ld, util.get("demo0402:test2:ld", LocalDate.class));

        LocalTime lt = LocalTime.of(14, 30);
        util.set("demo0402:test2:lt", lt);
        assertEquals(lt, util.get("demo0402:test2:lt", LocalTime.class));

        log.info("✅ Java8 Time: ldt={}, date={}, time={}",
                util.get("demo0402:test2:ldt", LocalDateTime.class),
                util.get("demo0402:test2:ld", LocalDate.class),
                util.get("demo0402:test2:lt", LocalTime.class));
    }

    @Test
    @DisplayName("Date / Instant 存取")
    void testDateAndInstant() {
        Date now = new Date();
        util.set("demo0402:test2:date", now);
        assertNotNull(util.get("demo0402:test2:date", Date.class));

        Instant instant = Instant.now();
        util.set("demo0402:test2:instant", instant);
        assertNotNull(util.get("demo0402:test2:instant", Instant.class));

        log.info("✅ Date & Instant");
    }

    // ==================== 复杂对象 ====================

    @Test
    @DisplayName("自定义对象存取")
    void testCustomObject() {
        User2 dto = new User2();
        dto.setName("tom");
        dto.setBirthday(LocalDateTime.now());

        util.set("demo0402:test2:user", dto);
        User2 result = util.get("demo0402:test2:user", User2.class);

        assertNotNull(result);
        assertEquals("tom", result.getName());
        log.info("✅ CustomObject: {}", result);
    }

    // ==================== 枚举 (Jackson 原生支持) ====================

    enum Status {ACTIVE, INACTIVE, PENDING}

    @Test
    @DisplayName("Enum 存取 — Jackson 原生支持, 无需自定义转换器")
    void testEnum() {
        // Jackson 根据枚举名自动匹配
        util.setString("demo0402:test2:enum", "ACTIVE");
        assertEquals(Status.ACTIVE, util.get("demo0402:test2:enum", Status.class));

        util.set("demo0402:test2:enum:obj", Status.PENDING);
        assertEquals(Status.PENDING, util.get("demo0402:test2:enum:obj", Status.class));

        log.info("✅ Enum: {}",
                util.get("demo0402:test2:enum", Status.class));
    }

    // ==================== Hash 操作 ====================

    @Test
    @DisplayName("Hash — 基本类型存取")
    void testHashBasic() {
        util.hSet("demo0402:test2:hash", "count", 100);
        util.hSet("demo0402:test2:hash", "enabled", true);
        util.hSet("demo0402:test2:hash", "price", 99.99);

        assertEquals(Integer.valueOf(100), util.hGet("demo0402:test2:hash", "count", Integer.class));
        assertTrue(util.hGet("demo0402:test2:hash", "enabled", Boolean.class));
        assertEquals(99.99, util.hGet("demo0402:test2:hash", "price", Double.class), 0.01);

        log.info("✅ Hash basic: count={}, enabled={}, price={}",
                util.hGet("demo0402:test2:hash", "count", Integer.class),
                util.hGet("demo0402:test2:hash", "enabled", Boolean.class),
                util.hGet("demo0402:test2:hash", "price", Double.class));
    }

    @Test
    @DisplayName("Hash — 日期类型存取")
    void testHashDateTime() {
        LocalDateTime now = LocalDateTime.now();
        util.hSet("demo0402:test2:hash:dt", "lastLogin", now);

        assertNotNull(util.hGet("demo0402:test2:hash:dt", "lastLogin", LocalDateTime.class));
        log.info("✅ Hash datetime: {}", util.hGet("demo0402:test2:hash:dt", "lastLogin", LocalDateTime.class));
    }

    @Test
    @DisplayName("Hash — 批量操作")
    void testHashBatch() {
        Map<String, Object> data = new HashMap<>();
        data.put("count", 100);
        data.put("name", "张三");
        data.put("price", new BigDecimal("99.99"));

        util.hSetAll("demo0402:test2:hash:batch", data);

        assertEquals(Integer.valueOf(100), util.hGet("demo0402:test2:hash:batch", "count", Integer.class));
        assertEquals("张三", util.hGet("demo0402:test2:hash:batch", "name", String.class));
        assertEquals(new BigDecimal("99.99"), util.hGet("demo0402:test2:hash:batch", "price", BigDecimal.class));

        log.info("✅ Hash batch");
        util.hDelAll("demo0402:test2:hash:batch");
    }

    // ==================== List 操作 ====================

    @Test
    @DisplayName("List — 对象存取")
    void testList() {
        util.lPush("demo0402:test2:list", 1);
        util.lPush("demo0402:test2:list", 2);
        util.lPush("demo0402:test2:list", 3);

        assertEquals(Integer.valueOf(1), util.lIndex("demo0402:test2:list", 0, Integer.class));
        assertEquals(Integer.valueOf(1), util.lPop("demo0402:test2:list", Integer.class));
        assertEquals(2, util.lSize("demo0402:test2:list"));

        log.info("✅ List: size={}", util.lSize("demo0402:test2:list"));
    }

    // ==================== 边界场景 ====================

    @Test
    @DisplayName("null 处理 — 不存在的 key 返回 null")
    void testNullHandling() {
        assertNull(util.get("demo0402:test2:notexist", Integer.class));
        assertNull(util.getString("demo0402:test2:notexist"));
        assertNull(util.get("demo0402:test2:notexist", LocalDateTime.class));
        log.info("✅ Null handling");
    }

    @Test
    @DisplayName("Key 操作 — 过期/存在/删除")
    void testKeyOps() {
        util.set("demo0402:test2:keyops", "hello", 10);
        assertTrue(util.hasKey("demo0402:test2:keyops"));
        assertTrue(util.getExpire("demo0402:test2:keyops") > 0);

        util.del("demo0402:test2:keyops");
        assertFalse(util.hasKey("demo0402:test2:keyops"));

        log.info("✅ Key ops");
    }
}
