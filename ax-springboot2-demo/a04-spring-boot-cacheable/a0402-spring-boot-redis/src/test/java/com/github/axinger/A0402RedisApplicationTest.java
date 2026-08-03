package com.github.axinger;

import com.github.axinger.model.Order;
import com.github.axinger.model.User;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.RedisTemplate;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
public class A0402RedisApplicationTest {

    @Autowired
    @Qualifier("myJsonRedisTemplate")
    private RedisTemplate<String, User> redisTemplateUser;

    @Autowired
    @Qualifier("myJsonRedisTemplate")
    private RedisTemplate<String, Order> redisTemplateOrder;

    @Test
    void test_redisTemplateUser() {

        final User.Book book = User.Book.builder()
                .id(1)
                .name("海底两万里")
                .build();

        final User user = User.builder()
                .id(1)
                .name("jim")
                .age(21)
                .date(new Date())
                .books(List.of(book))
                .build();

        final String key = "test:bean:user:1:User";
        redisTemplateUser.delete(key);
        this.redisTemplateUser.opsForValue().set(key, user, 1, TimeUnit.HOURS);

        final User user2 = this.redisTemplateUser.opsForValue().get(key);
        log.info("user2 = {}", user2);
        assertNotNull(user2);
        assertEquals("jim", user2.getName());
    }

    @Test
    void test_map_to_user() {
        final String key = "test:user:1:Map";
        User user = redisTemplateUser.opsForValue().get(key);
        log.info("user = {}", user);
    }

    @Test
    void test_Cacheable() {
        String result = getByKey(1L);
        log.info("getByKey(1L) = {}", result);
        assertNotNull(result);
    }

    @Cacheable(key = "#id")
    public String getByKey(final Long id) {
        return "我的jim" + id;
    }

    @Test
    public void testOrder() {
        final String key = "test-order:2";
        Order order = Order.builder()
                .id("1")
                .name("jim")
                .dateTime(LocalDateTime.now())
                .build();
        redisTemplateOrder.opsForValue().set(key, order);

        Object order1 = redisTemplateOrder.opsForValue().get(key);
        log.info("order1 = {}", order1);
        if (order1 instanceof Order order2) {
            log.info("order2 = {}", order2);
            assertEquals("1", order2.getId());
        }
    }
}
