package com.github.axinger;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;

/**
 * OAuth2 客户端应用启动类
 *
 * <p>排除 DataSource 自动配置，因为客户端不需要直接连接数据库。
 * 客户端通过 OAuth2 Access Token 调用资源服务器的 API 来获取数据。
 */
@SpringBootApplication(exclude = {DataSourceAutoConfiguration.class})
public class Oauth2ClientApplication {
    public static void main(String[] args) {
        SpringApplication.run(Oauth2ClientApplication.class, args);
    }
}
