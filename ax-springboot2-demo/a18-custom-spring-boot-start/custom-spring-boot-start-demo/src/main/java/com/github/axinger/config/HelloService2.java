package com.github.axinger.config;

import com.axing.starter.service.HelloService;

import java.util.Map;

/**
 * 演示：使用者自定义 HelloService 实现，覆盖 Starter 默认实现
 */
public class HelloService2 implements HelloService {
    @Override
    public Map<String, Object> sayHello(String param) {
        return Map.of("param", param, "from", "自定义覆盖实现");
    }
}
