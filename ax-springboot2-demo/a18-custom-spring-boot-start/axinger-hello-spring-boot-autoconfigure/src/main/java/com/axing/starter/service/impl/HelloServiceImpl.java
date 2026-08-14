package com.axing.starter.service.impl;

import com.axing.starter.bean.HelloProperties;
import com.axing.starter.service.HelloService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;

/**
 * HelloService 默认实现类
 * <p>
 * 保持纯净，不依赖任何 Spring 注解，由 {@link com.axing.starter.auto.HelloServiceAutoConfiguration}
 * 负责将其注册为 Spring Bean。
 *
 * @author xing
 */
@Slf4j
@RequiredArgsConstructor
public class HelloServiceImpl implements HelloService {

    private final HelloProperties helloProperties;

//    public HelloServiceImpl(HelloProperties helloProperties) {
//        this.helloProperties = helloProperties;
//    }

    @Override
    public Map<String, Object> sayHello(String param) {
        Map<String, Object> map = new HashMap<>();
        map.put("param", param);
        map.put("name", helloProperties.getName());
        map.put("prefix", helloProperties.getPrefix());
        map.put("suffix", helloProperties.getSuffix());
        map.put("age", helloProperties.getAge());
        return map;
    }
}
