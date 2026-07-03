package com.github.axinger;

import com.github.axinger.model.Student;
import com.github.axinger.service.JsonBucketService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.redisson.client.codec.StringCodec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JsonBucketService 测试 — 一行存取, 纯 JSON, 自动序列化
 *
 * <p>Redis 存储格式 (纯 JSON, 无 @class):
 * <pre>
 * String:      "Hello"
 * Integer:     42
 * Boolean:     true
 * BigDecimal:  99.99
 * Student:     {"id":1,"name":"张三","age":25,"dateTime":"2026-07-03T22:32:00"}
 * List:        [{"id":1,"name":"张三"},{"id":2,"name":"李四"}]
 * Map:         {"total":100,"name":"统计"}
 * </pre>
 */
@SpringBootTest
class JsonBucketServiceTest {

    @Autowired
    private JsonBucketService json;

    // ==================== 基本类型 ====================

    @Test
    @DisplayName("String — 字符串存取")
    void testString() {
        json.set("test-json:str", "Hello Redisson");
        assertEquals("Hello Redisson", json.get("test-json:str", String.class));
        System.out.println("✅ String: " + json.get("test-json:str", String.class));
    }

    @Test
    @DisplayName("Integer — 整数存取")
    void testInteger() {
        json.set("test-json:int", 42);
        assertEquals(Integer.valueOf(42), json.get("test-json:int", Integer.class));
        System.out.println("✅ Integer: " + json.get("test-json:int", Integer.class));
    }

    @Test
    @DisplayName("Long — 长整型存取")
    void testLong() {
        json.set("test-json:long", Long.MAX_VALUE / 2);
        assertEquals(Long.valueOf(Long.MAX_VALUE / 2), json.get("test-json:long", Long.class));
        System.out.println("✅ Long: " + json.get("test-json:long", Long.class));
    }

    @Test
    @DisplayName("Double — 浮点数存取")
    void testDouble() {
        json.set("test-json:double", 3.1415926);
        assertEquals(3.1415926, json.get("test-json:double", Double.class), 0.0001);
        System.out.println("✅ Double: " + json.get("test-json:double", Double.class));
    }

    @Test
    @DisplayName("Boolean — 布尔值存取")
    void testBoolean() {
        json.set("test-json:bool", true);
        assertTrue(json.get("test-json:bool", Boolean.class));
        System.out.println("✅ Boolean: " + json.get("test-json:bool", Boolean.class));
    }

    @Test
    @DisplayName("BigDecimal — 精确数值存取")
    void testBigDecimal() {
        // Jackson 浮点精度有限, 用合理位数即可
        json.set("test-json:bigdec", new BigDecimal("123456.78"));
        assertEquals(new BigDecimal("123456.78"),
                json.get("test-json:bigdec", BigDecimal.class));
        System.out.println("✅ BigDecimal: " + json.get("test-json:bigdec", BigDecimal.class));
    }

    @Test
    @DisplayName("LocalDateTime — Java8 日期 ✅ (已注册 JavaTimeModule)")
    void testLocalDateTime() {
        LocalDateTime now = LocalDateTime.now().withNano(0);
        json.set("test-json:ldt", now);
        assertEquals(now, json.get("test-json:ldt", LocalDateTime.class));
        System.out.println("✅ LocalDateTime: " + json.get("test-json:ldt", LocalDateTime.class));
    }

    // ==================== 自定义对象 ====================

    @Test
    @DisplayName("Student — 自定义对象存取")
    void testStudent() {
        Student s = new Student();
        s.setId(1L);
        s.setName("张三");
        s.setAge(25);
        s.setDateTime(LocalDateTime.now().withNano(0));

        json.set("test-json:student", s);
        Student loaded = json.get("test-json:student", Student.class);

        assertEquals(s.getId(), loaded.getId());
        assertEquals(s.getName(), loaded.getName());
        assertEquals(s.getAge(), loaded.getAge());
        assertEquals(s.getDateTime(), loaded.getDateTime());
        System.out.println("✅ Student: " + loaded);
    }

    // ==================== 集合类型 ====================

    @Test
    @DisplayName("List<String> — 字符串列表")
    @SuppressWarnings({"unchecked", "rawtypes"})
    void testStringList() {
        List<String> list = Arrays.asList("java", "redis", "redisson", "spring");
        json.set("test-json:list:str", list);

        List loaded = (List) json.get("test-json:list:str", List.class);
        assertEquals(4, loaded.size());
        assertTrue(loaded.contains("redis"));
        System.out.println("✅ List<String>: " + loaded);
    }

    @Test
    @DisplayName("TypeReference — 泛型 List<Student> 完整还原 ✅")
    void testTypeRefStudentList() {
        List<Student> list = Arrays.asList(
                createStudent(1L, "张三", 25),
                createStudent(2L, "李四", 30)
        );
        json.set("test-json:typeref:list", list);

        // TypeReference 方式 — 泛型不丢失, 直接拿到 List<Student>
        List<Student> loaded = json.get("test-json:typeref:list",
                new com.fasterxml.jackson.core.type.TypeReference<List<Student>>() {
                });
        assertEquals(2, loaded.size());
        assertEquals("张三", loaded.get(0).getName());
        assertEquals(Long.valueOf(2L), loaded.get(1).getId());
        System.out.println("✅ TypeReference List<Student>: " + loaded);
    }

    @Test
    @DisplayName("TypeReference — 泛型 Map<String, Student> 完整还原 ✅")
    void testTypeRefStudentMap() {
        Map<String, Student> map = Map.of(
                "a", createStudent(1L, "张三", 25),
                "b", createStudent(2L, "李四", 30)
        );
        json.set("test-json:typeref:map", map);

        Map<String, Student> loaded = json.get("test-json:typeref:map",
                new com.fasterxml.jackson.core.type.TypeReference<Map<String, Student>>() {
                });
        assertEquals(2, loaded.size());
        assertEquals("张三", loaded.get("a").getName());
        System.out.println("✅ TypeReference Map<String,Student>: " + loaded);
    }

    @Test
    @DisplayName("Map — 键值对存取")
    void testMap() {
        Map<String, Object> map = Map.of("name", "张三", "age", 25, "role", "admin");
        json.set("test-json:map", map);

        @SuppressWarnings("rawtypes")
        Map loaded = json.get("test-json:map", Map.class);
        assertEquals("张三", loaded.get("name"));
        assertEquals(25, loaded.get("age"));
        System.out.println("✅ Map: " + loaded);
    }

    // ==================== TTL 过期时间 ====================

    @Test
    @DisplayName("TTL — 带过期时间存取")
    void testWithTTL() throws InterruptedException {
        json.bucket("test-json:ttl:student", Student.class)
                .set(createStudent(99L, "临时用户", 20), 2, TimeUnit.SECONDS);

        // 2 秒内还在
        assertNotNull(json.get("test-json:ttl:student", Student.class));
        System.out.println("✅ TTL 设置成功, 2秒后过期");

        Thread.sleep(2500);
        // 2 秒后过期
        assertNull(json.get("test-json:ttl:student", Student.class));
        System.out.println("✅ TTL 已过期, key 自动删除");
    }

    // ==================== 边界场景 ====================

    @Test
    @DisplayName("null — 查不存在的 key 返回 null")
    void testNull() {
        assertNull(json.get("test-json:nonexist:key", Student.class));
        System.out.println("✅ 不存在: null");
    }

    @Test
    @DisplayName("覆盖 — 同一 key 写两次, 后者覆盖")
    void testOverride() {
        json.set("test-json:override", "旧值");
        json.set("test-json:override", "新值");
        assertEquals("新值", json.get("test-json:override", String.class));
        System.out.println("✅ 覆盖成功: " + json.get("test-json:override", String.class));
    }

    // ==================== helper ====================

    private static Student createStudent(Long id, String name, Integer age) {
        Student s = new Student();
        s.setId(id);
        s.setName(name);
        s.setAge(age);
        s.setDateTime(LocalDateTime.now().withNano(0));
        return s;
    }
}
