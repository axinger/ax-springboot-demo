package com.github.axinger.jackson;

import com.axing.common.json.util.JsonUtil;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class JsonUtilTest {

    // 测试用的实体类
    static class User {
        public String name = "张三";
        public Integer age = null;
        public String email = "";
        public List<String> tags = new ArrayList<>();
        public int score = 0;
        public boolean enabled = false;
        public Optional<String> nickname = Optional.empty();
        public LocalDateTime createTime = LocalDateTime.of(2026, 7, 11, 10, 30, 0);
    }

    @Test
    void test_DEFAULT() {
        User user = new User();
        String json = JsonUtil.DEFAULT.toJsonStr(user);
        System.out.println("DEFAULT: " + json);
        assertTrue(json.contains("\"age\":null"));
        assertTrue(json.contains("\"email\":\"\""));
        assertTrue(json.contains("\"tags\":[]"));
        assertTrue(json.contains("\"score\":0"));
        assertTrue(json.contains("\"enabled\":false"));
    }

    @Test
    void test_NON_NULL() {
        User user = new User();
        String json = JsonUtil.NON_NULL.toJsonStr(user);
        System.out.println("NON_NULL: " + json);
        assertFalse(json.contains("\"age\""));
        assertTrue(json.contains("\"email\""));
        assertTrue(json.contains("\"tags\""));
        assertTrue(json.contains("\"score\""));
        assertTrue(json.contains("\"enabled\""));
    }

    @Test
    void test_NON_EMPTY() {
        User user = new User();
        String json = JsonUtil.NON_EMPTY.toJsonStr(user);
        System.out.println("NON_EMPTY: " + json);
        assertFalse(json.contains("\"age\""));
        assertFalse(json.contains("\"email\""));
        assertFalse(json.contains("\"tags\""));
        assertTrue(json.contains("\"score\""));
        assertTrue(json.contains("\"enabled\""));
    }

    @Test
    void test_NON_DEFAULT() {
        User user = new User();
        String json = JsonUtil.NON_DEFAULT.toJsonStr(user);
        System.out.println("NON_DEFAULT: " + json);

        // 被过滤的：age(null)、score(0)、enabled(false)、email("")、tags([])
        assertFalse(json.contains("\"age\""));
        assertFalse(json.contains("\"email\""));
        assertFalse(json.contains("\"tags\""));
        assertFalse(json.contains("\"score\""));
        assertFalse(json.contains("\"enabled\""));

        // 保留的：name("张三")、createTime、nickname
        assertTrue(json.contains("\"name\""));
        assertTrue(json.contains("\"createTime\""));
        assertTrue(json.contains("\"nickname\""));
    }

    @Test
    void test_NON_ABSENT() {
        User user = new User();
        String json = JsonUtil.NON_ABSENT.toJsonStr(user);
        System.out.println("NON_ABSENT: " + json);
        assertTrue(json.contains("\"nickname\""));
    }

    @Test
    void test_LocalDateTimeFormat() {
        User user = new User();
        String json = JsonUtil.DEFAULT.toJsonStr(user);
        System.out.println("LocalDateTime: " + json);
        // 验证日期格式是否符合 DateTimeFormatterUtil.dateFormat
        assertTrue(json.contains("2026-07-11 10:30:00"));
    }

    @Test
    void test_toBean() {
        String json = "{\"name\":\"李四\",\"age\":25,\"email\":\"lisi@example.com\"}";
        User user = JsonUtil.DEFAULT.toBean(json, User.class);
        assertEquals("李四", user.name);
        assertEquals(25, user.age);
        assertEquals("lisi@example.com", user.email);
    }

    @Test
    void test_toBeanList() {
        String json = "[{\"name\":\"张三\",\"age\":20},{\"name\":\"李四\",\"age\":25}]";
        List<User> users = JsonUtil.DEFAULT.toBeanList(json, User.class);
        assertEquals(2, users.size());
        assertEquals("张三", users.get(0).name);
        assertEquals("李四", users.get(1).name);
    }

    @Test
    void test_toPrettyPrinterJson() {
        User user = new User();
        String json = JsonUtil.DEFAULT.toPrettyPrinterJson(user);
        System.out.println("Pretty JSON:\n" + json);
        assertTrue(json.contains("\n"));
        assertTrue(json.contains("  "));
    }

    @Test
    void test_UnknownProperty() {
        // 测试 FAIL_ON_UNKNOWN_PROPERTIES = false 的效果
        String json = "{\"name\":\"张三\",\"unknownField\":\"unknownValue\"}";
        User user = JsonUtil.DEFAULT.toBean(json, User.class);
        assertEquals("张三", user.name);
        // 不会抛异常，未知字段被忽略
    }
}