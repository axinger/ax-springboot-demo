package com.axing.common.json.config;

import com.axing.common.json.bean.JsonProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.Optional;

/**
 * Jackson ObjectMapper 配置
 * 适配 Spring Boot 4.x (Jackson 3.x)
 *
 * 注意: Jackson 3.x 的 API 与 2.x 有重大变化:
 * - 包名从 com.fasterxml.jackson 变为 tools.jackson
 * - JsonMapper.Builder 使用 enable/disable + Feature 枚举
 * - 移除了 JsonInclude, WRITE_DATES_AS_TIMESTAMPS 等
 * - 复杂的序列化器注册需要通过 Module 方式
 *
 * 这里仅做配置加载,具体 Jackson 配置需要根据 Jackson 3.x 文档重新实现
 */
@Slf4j
@Configuration
@EnableConfigurationProperties(JsonProperties.class)
public class ObjectMapperConfig {

    @Autowired
    private JsonProperties properties;

    @jakarta.annotation.PostConstruct
    public void init() {
        if (Optional.ofNullable(properties).isPresent()) {
            log.info("Jackson config loaded, dateFormat={}", properties.getDateFormat());
        }
    }

}
