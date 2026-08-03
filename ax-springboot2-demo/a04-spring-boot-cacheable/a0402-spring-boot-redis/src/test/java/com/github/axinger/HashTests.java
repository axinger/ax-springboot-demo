package com.github.axinger;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.axinger.model.User;
import com.github.axinger.util.redis.RedisJsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
public class HashTests {

    @Autowired
    private RedisJsonUtil redis;

    @Autowired
    private ObjectMapper objectMapper;

    private User getUser(Integer id) {
        final User.Book book = User.Book.builder()
                .id(id)
                .name("海底两万里")
                .build();

        return User.builder()
                .id(id)
                .name("jim")
                .age(21)
                .date(new Date())
                .books(List.of(book))
                .build();
    }

    @Test
    void hashSet_basicTypes() {
        String key = "test:hash:basic";
        redis.hashSet(key, "name", "jim");
        redis.hashSet(key, "age", 10);

        assertEquals("jim", redis.hashGet(key, "name", String.class));
        assertEquals(10, redis.hashGet(key, "age", Integer.class));
    }

    @Test
    void hashSet_pojo() {
        String key = "test:hash:pojo";
        User user = getUser(1);
        redis.hashSet(key, "user", user);

        User result = redis.hashGet(key, "user", User.class);
        assertNotNull(result);
        assertEquals(1, result.getId());
        assertEquals("jim", result.getName());
    }

    @Test
    void hashSet_list() {
        String key = "test:hash:list";
        redis.hashSet(key, "users", List.of(getUser(1), getUser(2)));

        List<User> users = redis.hashGetList(key, "users", User.class);
        assertNotNull(users);
        assertEquals(2, users.size());
    }

    @Test
    void hashGetAll() {
        String key = "test:hash:getAll";
        redis.hashSet(key, "name", "jim");
        redis.hashSet(key, "age", 25);

        var map = redis.hashGetAll(key);
        assertFalse(map.isEmpty());
        assertEquals("jim", map.get("name"));
    }
}
