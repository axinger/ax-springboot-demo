package com.github.axinger.config;


import com.axing.starter.service.HelloService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 演示：使用者通过自定义 Bean 覆盖 Starter 的默认实现
 * <p>
 * 由于 Starter 中的 HelloServiceAutoConfiguration 使用了
 * {@code @ConditionalOnMissingBean(HelloService.class)}，
 * 当此处定义了自己的 HelloService Bean 后，Starter 的默认实现将不会生效。
 */
@Slf4j
@Configuration
public class HelloService2AutoConfiguration {

    @Bean
    public HelloService helloService() {
        HelloService helloService = new HelloService2();
        log.info("自定义覆盖 HelloService={}", helloService);
        return helloService;
    }

}
