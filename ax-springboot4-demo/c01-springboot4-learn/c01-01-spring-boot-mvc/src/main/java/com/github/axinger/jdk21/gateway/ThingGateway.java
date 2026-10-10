package com.github.axinger.jdk21.gateway;

import com.github.axinger.jdk21.dto.CustomerDto;

/**
 * 01: 别再用 RestTemplate 开新集成
 * <p>
 * Controller 只跟一个普通 Java 接口打交道，根本不知道 HTTP 参与其中。
 * 超时、错误映射都放在 Gateway 实现里，想知道配置只需要打开一个文件。
 */
public interface ThingGateway {

    CustomerDto byId(String id);
}
