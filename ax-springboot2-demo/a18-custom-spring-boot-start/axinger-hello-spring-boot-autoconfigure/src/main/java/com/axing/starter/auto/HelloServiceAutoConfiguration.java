package com.axing.starter.auto;


import com.axing.starter.bean.HelloProperties;
import com.axing.starter.service.HelloService;
import com.axing.starter.service.impl.HelloServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@EnableConfigurationProperties(HelloProperties.class)// 默认把HelloProperties 放入容器中
/*
  条件注解：通过配置控制整个 Hello 功能是否加载
  <p>
  各参数说明：
  - prefix = "axinger.hello"      配置前缀，对应 yml 中的 axinger.hello 层级
  - name = "enabled"              属性名，完整配置路径即 axinger.hello.enabled
  - havingValue = "true"          当属性值等于 "true" 时才加载此配置类
  - matchIfMissing = true         当配置文件中未指定此属性时，默认视为匹配（即默认启用）
  <p>
  使用示例：
  axinger:
    hello:
      enabled: true     # 启用（默认）
      enabled: false    # 关闭，整个 HelloServiceAutoConfiguration 不会加载
 */
@ConditionalOnProperty(prefix = "axinger.hello", name = "enabled", havingValue = "true", matchIfMissing = true)
public class HelloServiceAutoConfiguration {


    /*
     * 将 HelloServiceImpl 注册为 Spring Bean
     * <p>
     * @ConditionalOnMissingBean(HelloService.class) 说明：
     * - 只有当容器中不存在 HelloService 类型的 Bean 时，才会创建这个 Bean
     * - 如果使用者自己定义了 HelloService 的实现并注册为 Bean，此默认实现会被跳过
     * - 这是"约定优于配置，但保留覆盖权"的核心机制
     */
    @Bean
    @ConditionalOnMissingBean(HelloService.class)
    public HelloService helloService(HelloProperties helloProperties) {
        HelloService helloService = new HelloServiceImpl(helloProperties);
        log.info("加载自定义 HelloService={}", helloService);
        return helloService;
    }

}
