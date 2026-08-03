package com.github.axinger;

import com.github.axinger.model.Student;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RedisTemplate 泛型测试 — 验证 List&lt;Student&gt; 直接存取
 *
 * <p>注意: RedisTemplate&lt;String, List&lt;Student&gt;&gt; 使用 Jackson 序列化,
 * 要求 Student 实现 Serializable 且注册 JavaTimeModule 以支持 LocalDateTime.
 */
@SpringBootTest
class RedisTemplateTests {

    @Autowired
    private RedisTemplate<String, List<Student>> redisTemplate;

    @Test
    @DisplayName("RedisTemplate: List<Student> 存取 (含 LocalDateTime)")
    void testListStudent() {
        List<Student> list = new ArrayList<>();

        Student s1 = new Student();
        s1.setId(1L);
        s1.setName("张三");
        s1.setAge(18);
        list.add(s1);

        Student s2 = new Student();
        s2.setId(2L);
        s2.setName("李四");
        s2.setAge(20);
        s2.setDateTime(LocalDateTime.now());
        list.add(s2);

        redisTemplate.opsForValue().set("test:redis:template:list", list);

        List<Student> loaded = redisTemplate.opsForValue().get("test:redis:template:list");
        assertNotNull(loaded);
        assertEquals(2, loaded.size());
        assertEquals("张三", loaded.get(0).getName());
        assertEquals("李四", loaded.get(1).getName());
        assertNotNull(loaded.get(1).getDateTime());
        System.out.println("✅ RedisTemplate List<Student>: " + loaded);
    }
}
