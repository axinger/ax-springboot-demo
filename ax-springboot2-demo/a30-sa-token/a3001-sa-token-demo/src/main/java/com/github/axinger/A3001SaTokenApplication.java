package com.github.axinger;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.dao.SaTokenDaoForRedisTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@Slf4j
@SpringBootApplication(exclude = {SaTokenDaoForRedisTemplate.class})
//@SpringBootApplication
public class A3001SaTokenApplication {
    public static void main(String[] args) {
        SpringApplication.run(A3001SaTokenApplication.class, args);
        log.debug("启动成功：Sa-Token配置如下：{}", SaManager.getConfig());
    }
}
