package com.github.axinger;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.axinger.config.RedisTemplateConfig;
import com.github.axinger.model.User;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@Slf4j
@SpringBootTest
public class BytesTests {

    @Autowired
    @Qualifier(RedisTemplateConfig.myBytesRedisTemplate)
    private RedisTemplate<String, byte[]> myBytesRedisTemplate;


    @Autowired
    @Qualifier(RedisTemplateConfig.myStringRedisTemplate)
    private RedisTemplate<String, String> myStringRedisTemplate;


    @Autowired
    @Qualifier(RedisTemplateConfig.myJsonRedisTemplate)
    private RedisTemplate<String, Object> myJsonRedisTemplate;


    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RedisConnectionFactory redisConnectionFactory;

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


    private List<User> getUserList(Integer id) {
        List<User> list = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            final User.Book book = User.Book.builder()
                    .id(id)
                    .name("海底两万里")
                    .build();
            User user = User.builder()
                    .id(id)
                    .name("jim")
                    .age(21)
                    .date(new Date())
                    .books(List.of(book))
                    .build();
            list.add(user);
        }
        return list;
    }

    /// 存储152B
    @Test
    @Order(1)
    @DisplayName("对象转byte")
    void testSetBytes() throws Exception {


        User user = getUser(1);

        ///152B
        {
            final String key = "test:user:bytes:1";
            byte[] bytes = objectMapper.writeValueAsBytes(user);
//            String userStr = objectMapper.writeValueAsString(user);
//            byte[] bytes = StrUtil.bytes(userStr);
            myBytesRedisTemplate.opsForValue().set(key, bytes);
            byte[] result = myBytesRedisTemplate.opsForValue().get(key);
            assertNotNull(result, "redis数据为空");
            User user1 = objectMapper.readValue(result, User.class);
            System.out.println("user1 = " + user1);
        }

        ///152B
        {
            final String key = "test:user:string:1";
            String userStr = objectMapper.writeValueAsString(user);
            myStringRedisTemplate.opsForValue().set(key, userStr);
            String result = myStringRedisTemplate.opsForValue().get(key);
            User user2 = objectMapper.readValue(result, User.class);
            System.out.println("user2 = " + user2);
        }

        ///360B
        {
            final String key = "test:user:json:1";
            myJsonRedisTemplate.opsForValue().set(key, user);
            User user2 = (User) myJsonRedisTemplate.opsForValue().get(key);
            System.out.println("user2 = " + user2);
        }
    }
}