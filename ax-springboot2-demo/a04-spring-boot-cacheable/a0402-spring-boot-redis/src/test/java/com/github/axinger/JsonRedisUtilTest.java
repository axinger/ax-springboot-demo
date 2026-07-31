package com.github.axinger;

import com.github.axinger.model.User;
import com.github.axinger.util.JsonRedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

@Slf4j
@SpringBootTest
public class JsonRedisUtilTest {

    @Autowired
    private JsonRedisUtil jsonRedisUtil;


    @Order(1)
    @Test
    @DisplayName("字符串-json")
    void test1() {

        final User.Book book = User.Book.builder()
                .id(1)
                .name("海底两万里")
                .build();

        final User user = User.builder()
                .id(1)
                .name("jim")
                .age(21)
                .date(new Date())
                .updateTime(LocalDateTime.now())
                .books(List.of(book))
                .build();

        final String key = "test:json:user:1:User";
        jsonRedisUtil.delete(key);
        jsonRedisUtil.opsForValue().set(key, user, Duration.ofHours(1));


        String json = jsonRedisUtil.opsForValue().get(key);
        User user1 = jsonRedisUtil.opsForValue().get(key, User.class);
        System.out.println("json = " + json);
        System.out.println("user1 = " + user1);
    }
}
