package com.github.axinger.jdk21.gateway;

import com.github.axinger.jdk21.dto.CustomerDto;
import com.github.axinger.jdk21.dto.Tier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 01: 别再用 RestTemplate 开新集成
 * <p>
 * 所有重要的东西——超时、认证、重试、错误处理——都集中在这个适配器里。
 * Controller 只调用 ThingGateway.byId()，不需要知道底层是 HTTP。
 */
@Component
public class HttpThingGateway implements ThingGateway {

    private final RestClient client;

    public HttpThingGateway(RestClient.Builder builder) {
        this.client = builder
                .baseUrl("http://localhost:20101")
                .build();
    }

    @Override
    public CustomerDto byId(String id) {
        return client.get()
                .uri("/modern/customers/{id}", id)
                .retrieve()
                .body(CustomerDto.class);
    }
}
