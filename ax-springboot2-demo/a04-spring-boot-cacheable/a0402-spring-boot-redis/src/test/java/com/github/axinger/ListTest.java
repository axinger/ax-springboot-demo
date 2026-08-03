package com.github.axinger;

import com.github.axinger.model.User;
import com.github.axinger.util.redis.RedisJsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
public class ListTest {

    @Autowired
    private RedisJsonUtil redis;

    @BeforeEach
    void clean() {
        redis.delete("test:list:*");
    }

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
    void listRightPush() {
        String key = "test:list:right";
        redis.listRightPush(key, getUser(1));
        redis.listRightPush(key, getUser(2));
        redis.listRightPush(key, getUser(3));

        assertEquals(3, redis.listSize(key));

        User first = redis.listGet(key, 0, User.class);
        assertEquals(1, first.getId());
    }

    @Test
    void listLeftPush() {
        String key = "test:list:left";
        // leftPush 是头部插入：连续 push 1, 2, 3 → List 实际是 [3, 2, 1]
        redis.listLeftPush(key, getUser(1));
        redis.listLeftPush(key, getUser(2));
        redis.listLeftPush(key, getUser(3));

        User first = redis.listGet(key, 0, User.class);
        assertEquals(3, first.getId());
    }

    @Test
    void listLeftPop() {
        String key = "test:list:pop";
        redis.listRightPush(key, getUser(1));
        redis.listRightPush(key, getUser(2));

        User popped = redis.listLeftPop(key, User.class);
        assertNotNull(popped);
        assertEquals(1, popped.getId());
        assertEquals(1, redis.listSize(key));
    }

    @Test
    void listRightPop() {
        String key = "test:list:rpop";
        redis.listRightPush(key, getUser(1));
        redis.listRightPush(key, getUser(2));

        User popped = redis.listRightPop(key, User.class);
        assertNotNull(popped);
        assertEquals(2, popped.getId());
    }
}
