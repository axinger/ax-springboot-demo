package com.github.axinger.jackson;

import com.axing.common.json.util.JsonUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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


    @Data
    public static class StudentExt {
        private String school;
        private Integer grade;
    }

    @Data
    public static class StudentExt2 {
        private String school;
        private Integer grade;
    }

    @Test
    void test_toJson() {


        StudentExt studentExt = new StudentExt();
        studentExt.setSchool("南京大学");
        studentExt.setGrade(3);


// 对象 → Map
        Map map = JsonUtil.DEFAULT.convertValue(studentExt, Map.class);
        System.out.println("map = " + map);
// {school=南京大学, grade=3}

// Map → 对象
        StudentExt ext = JsonUtil.DEFAULT.convertValue(map, StudentExt.class);
        System.out.println("ext = " + ext);

// 对象 → JSON节点
        JsonNode node = JsonUtil.DEFAULT.convertValue(studentExt, JsonNode.class);
        System.out.println("node = " + node);

        StudentExt2 studentExt2 = JsonUtil.DEFAULT.convertValue(map, StudentExt2.class);
        System.out.println("studentExt2 = " + studentExt2);

    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Address {
        private String city;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Source {
        private String name;
        private Address address;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Target {
        private String name;
        private Address address;
    }

    @Test
    void test_toJson2() {

        Source src = new Source();
        src.setName("张三");
        src.setAddress(new Address("南京"));

        // BeanCopy —— 浅拷贝，address 是同一个引用
        Target t1 = new Target();
        BeanUtils.copyProperties(src, t1);
        t1.getAddress().setCity("北京");
        System.out.println(src.getAddress().getCity()); // "北京" ← 原对象被修改了！

        // convertValue —— 深拷贝，address 是新对象
        Source src2 = new Source();
        src2.setName("张三");
        src2.setAddress(new Address("南京"));
        Target t2 = JsonUtil.DEFAULT.convertValue(src2, Target.class);
        t2.getAddress().setCity("上海");
        System.out.println(src2.getAddress().getCity()); // "南京" ← 原对象不受影响


// convertValue —— ✅
        Map<String, Object> map = JsonUtil.DEFAULT.convertValue(src, new TypeReference<>() {
        });
        System.out.println("map = " + map);
        Source user2 = JsonUtil.DEFAULT.convertValue(map, Source.class);
        System.out.println("user2 = " + user2);
    }
}