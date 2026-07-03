package com.github.axinger;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching //开启缓存注解功能
@MapperScan(value = {"com.github.axinger.mapper"})
public class A0406RedisApplication {
    public static void main(String[] args) {
        SpringApplication.run(A0406RedisApplication.class, args);
    }
}
