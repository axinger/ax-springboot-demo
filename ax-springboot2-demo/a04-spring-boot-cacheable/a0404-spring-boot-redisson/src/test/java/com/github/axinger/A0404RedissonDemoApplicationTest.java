package com.github.axinger;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.axinger.model.Student;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.redisson.api.*;
import org.redisson.codec.JacksonCodec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Redisson 数据结构 & 自定义对象 JSON 序列化测试
 *
 * <h3>两种序列化方案对比:</h3>
 * <pre>
 * 方案A: RBucket + JsonJacksonCodec (全局)
 *   Redis: {"@class":"...Student","id":1,"name":"张三","dateTime":"2026-07-03 22:32:00"}
 *   优点: 一行代码, 所有类型通用
 *   缺点: 带 @class, 非纯 JSON
 *
 * 方案B: RJsonBucket + JacksonCodec&lt;T&gt; (按类型)
 *   Redis: {"id":1,"name":"张三","age":25,"dateTime":"2026-07-03 22:32:00"}
 *   优点: 纯 JSON, 无 @class, 人工可读, 跨语言互通
 *   缺点: 每个类型需单独创建 JacksonCodec
 * </pre>
 */
@SpringBootTest
@RequiredArgsConstructor
class A0404RedissonDemoApplicationTest {

    @Autowired
    RedissonClient redissonClient;

    @Autowired
    ObjectMapper pureJsonObjectMapper;

    // ==================== 一、RBucket — 键值存储 ====================

    @Test
    @DisplayName("方案A: RBucket + JsonJacksonCodec → 带 @class 的类型安全 JSON")
    void test03_RBucket_jsonJackson() {
        Student s = createStudent(1L, "张三", 25);

        // 使用全局 JsonJacksonCodec, 一行代码存取
        RBucket<Student> bucket = redissonClient.getBucket("test:rbucket:student");
        bucket.set(s, 10, TimeUnit.MINUTES);

        Student loaded = bucket.get();
        assertNotNull(loaded);
        assertEquals(s.getId(), loaded.getId());
        assertEquals(s.getName(), loaded.getName());
        System.out.println("✅ [A-RBucket] " + loaded);
        // Redis 中: {"@class":"...Student","id":1,"name":"张三","age":25,"dateTime":"2026-07-03 22:32:00"}
    }

    @Test
    @DisplayName("方案B: RJsonBucket + JacksonCodec<T> → 纯 JSON, 无 @class")
    void test03_RJsonBucket_pureJson() {
        Student s = createStudent(2L, "李四", 30);
//        s.setDateTime(null); // JacksonCodec 内部 ObjectMapper 无 JavaTimeModule, 避免 LocalDateTime 序列化

        // 使用 JacksonCodec<Student>, 存纯 JSON (无 @class, 无类型数组)
        RJsonBucket<Student> bucket = redissonClient.getJsonBucket(
                "test:rjson:student",
                new JacksonCodec<>(pureJsonObjectMapper, Student.class)
        );
        bucket.set(s, 10, TimeUnit.MINUTES);

        Student loaded = bucket.get();
        assertNotNull(loaded);
        assertEquals(s.getId(), loaded.getId());
        assertEquals(s.getName(), loaded.getName());
        System.out.println("✅ [B-RJsonBucket] " + loaded);
        // Redis 中: {"id":2,"name":"李四","age":30,"dateTime":null} ← 纯 JSON

    }

    @Test
    @DisplayName("RBucket: 对象 List → JSON 数组序列化")
    void test04_objectList() {
        List<Student> list = Arrays.asList(
                createStudent(1L, "张三", 25),
                createStudent(2L, "李四", 30),
                createStudent(3L, "王五", 28)
        );

        RBucket<List<Student>> bucket = redissonClient.getBucket("test:obj:list");
        bucket.set(list, 5, TimeUnit.MINUTES);

        List<Student> loaded = bucket.get();
        assertNotNull(loaded);
        assertEquals(3, loaded.size());
        loaded.forEach(s -> System.out.println("  → " + s));
        System.out.println("✅ 对象List JSON序列化, size=" + loaded.size());
    }

    // ==================== 二、RMap — 散列 ====================

    @Test
    @DisplayName("RMap: String → String 散列")
    void test05_stringMap() {
        RMap<String, String> map = redissonClient.getMap("test:map:str");
        map.put("name", "张三");
        map.put("role", "admin");
        map.expire(5, TimeUnit.MINUTES);

        assertEquals("张三", map.get("name"));
        assertEquals(2, map.size());
        System.out.println("✅ String Map: " + map.readAllMap());
    }

    @Test
    @DisplayName("RMap: String → 自定义对象 (对象值自动 JSON)")
    void test06_objectMap() {
        RMap<String, Student> map = redissonClient.getMap("test:map:obj");
        map.put("user1", createStudent(1L, "张三", 25));
        map.put("user2", createStudent(2L, "李四", 30));

        Student user1 = map.get("user1");
        assertNotNull(user1);
        assertEquals("张三", user1.getName());

        System.out.println("✅ 对象Map:");
        map.forEach((k, v) -> System.out.println("  " + k + " → " + v));
    }

    // ==================== 三、RList — 列表 ====================

    @Test
    @DisplayName("RList: 自定义对象列表 (JSON 数组)")
    void test07_objectList() {
        RList<Student> list = redissonClient.getList("test:list:obj");
        list.delete();

        list.add(createStudent(1L, "张三", 25));
        list.add(createStudent(2L, "李四", 30));
        list.add(0, createStudent(0L, "插队", 20));

        assertEquals(3, list.size());
        assertEquals("插队", list.get(0).getName());

        list.forEach(s -> System.out.println("  [" + list.indexOf(s) + "] " + s));
        System.out.println("✅ 对象List: size=" + list.size());

        list.delete();
    }

    // ==================== 四、RSet / RSortedSet — 集合 ====================

    @Test
    @DisplayName("RSet: 自定义对象集合 — 自动去重 (equals/hashCode)")
    void test08_objectSet() {
        RSet<Student> set = redissonClient.getSet("test:set:obj");
        set.delete();

        set.add(createStudent(1L, "张三", 25));
        set.add(createStudent(1L, "张三", 25)); // 重复
        set.add(createStudent(2L, "李四", 30));

        assertEquals(2, set.size(), "相同对象应去重");
        System.out.println("✅ 对象Set (已自动去重):");
        set.forEach(s -> System.out.println("  → " + s));

        set.delete();
    }

    @Test
    @DisplayName("RSortedSet: 有序集合 — 按 id 排序")
    void test09_sortedSet() {
        RSortedSet<Student> sortedSet = redissonClient.getSortedSet("test:sorted:obj");
        sortedSet.delete();

        sortedSet.add(createStudent(3L, "王五", 28));
        sortedSet.add(createStudent(1L, "张三", 25));
        sortedSet.add(createStudent(2L, "李四", 30));

        assertEquals(Long.valueOf(1L), sortedSet.first().getId());
        assertEquals(Long.valueOf(3L), sortedSet.last().getId());

        System.out.println("✅ 有序集合(按id排序):");
        sortedSet.forEach(s -> System.out.println("  → id=" + s.getId() + " " + s.getName()));

        sortedSet.delete();
    }

    // ==================== 五、Atomic — 原子操作 ====================

    @Test
    @DisplayName("RAtomicLong: 分布式自增 ID")
    void test10_atomicId() {
        RAtomicLong atomic = redissonClient.getAtomicLong("test:atomic:orderId");
        atomic.set(1000);

        long id1 = atomic.incrementAndGet();
        long id2 = atomic.incrementAndGet();
        long id3 = atomic.addAndGet(10);

        assertEquals(1001, id1);
        assertEquals(1002, id2);
        assertEquals(1012, id3);

        System.out.println("✅ 分布式自增ID: " + id1 + " → " + id2 + " → " + id3);

        atomic.delete();
    }

    // ==================== 六、布隆过滤器 ====================

    @Test
    @DisplayName("RBloomFilter: 布隆过滤器")
    void test11_bloomFilter() {
        RBloomFilter<String> bloom = redissonClient.getBloomFilter("test:bloom");
        bloom.tryInit(10000, 0.01);

        bloom.add("user:100");
        bloom.add("user:200");
        bloom.add("user:300");

        assertTrue(bloom.contains("user:100"));
        assertTrue(bloom.contains("user:200"));
        assertFalse(bloom.contains("user:999"), "未加入的key应返回false(有小概率误判)");

        System.out.println("✅ 布隆过滤器: count=" + bloom.count());
    }

    // ==================== 七、分布式锁 ====================

    @Test
    @DisplayName("RLock: tryLock")
    void test12_lock() throws InterruptedException {
        RLock lock = redissonClient.getLock("test:lock:demo");

        boolean acquired = lock.tryLock(3, 30, TimeUnit.SECONDS);
        assertTrue(acquired, "应成功获取锁");

        try {
            System.out.println("✅ 获取锁成功");
            TimeUnit.MILLISECONDS.sleep(100);
        } finally {
            lock.unlock();
            System.out.println("  已释放锁");
        }
    }

    // ==================== 八、键管理 ====================

    @Test
    @DisplayName("RKeys: 查看所有 test: 开头的 key")
    void test13_listKeys() {
        Iterable<String> keys = redissonClient.getKeys().getKeysByPattern("test:*");
        System.out.println("✅ 所有 test:* 键:");
        keys.forEach(k -> System.out.println("  → " + k));
    }

    // ==================== 辅助方法 ====================

    private static Student createStudent(Long id, String name, Integer age) {
        Student s = new Student();
        s.setId(id);
        s.setName(name);
        s.setAge(age);
        s.setDateTime(LocalDateTime.now());
        return s;
    }
}
