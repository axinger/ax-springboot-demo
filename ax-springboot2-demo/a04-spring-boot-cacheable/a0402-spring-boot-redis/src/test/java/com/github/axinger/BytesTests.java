package com.github.axinger;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.axinger.model.User;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
public class BytesTests {

    final String key = "test:user:bytes:1";

    @Autowired
    @Qualifier("myBytesRedisTemplate")
    private RedisTemplate<String, byte[]> myBytesRedisTemplate;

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
    void testSetBytes() throws Exception {
        User user = getUser(1);
        byte[] bytes = objectMapper.writeValueAsBytes(user);
        myBytesRedisTemplate.opsForValue().set(key, bytes);

        byte[] result = myBytesRedisTemplate.opsForValue().get(key);
        assertNotNull(result);

        User deserialized = objectMapper.readValue(result, User.class);
        assertEquals(user.getId(), deserialized.getId());
        assertEquals(user.getName(), deserialized.getName());
    }

    @Test
    void testGetBytes() {
        byte[] bytes = myBytesRedisTemplate.opsForValue().get(key);
        if (bytes != null) {
            String s = new String(bytes, StandardCharsets.UTF_8);
            log.info("raw bytes = {}", s);
            assertTrue(s.contains("jim"));
        }
    }

    @Test
    void testHashBytes() throws Exception {
        String hashKey = "test:hash:bytes:1";
        User user = getUser(1);
        byte[] bytes = objectMapper.writeValueAsBytes(user);

        myBytesRedisTemplate.opsForHash().put(hashKey, "user", bytes);

        byte[] result = (byte[]) myBytesRedisTemplate.opsForHash().get(hashKey, "user");
        assertNotNull(result);

        User deserialized = objectMapper.readValue(result, User.class);
        assertEquals(1, deserialized.getId());
        assertEquals("jim", deserialized.getName());
    }
}
