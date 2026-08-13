package com.github.axinger.auth.service.jwt;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 客户端拦截器 — A 服务使用
 *
 * <p>通过 RestTemplate 自动附加 JWT Token 到每次请求头中。</p>
 *
 * <p>使用方式：</p>
 * <pre>{@code
 * RestTemplate restTemplate = new RestTemplate();
 * restTemplate.getInterceptors().add(new JwtServiceClientInterceptor(jwtUtil, properties));
 * }</pre>
 *
 * <p>一次性流程：每次调 B 服务 → 生成 Token → 放入 Header → B 服务拦截器验证</p>
 */
public class JwtServiceClientInterceptor implements ClientHttpRequestInterceptor {

    private static final Logger log = LoggerFactory.getLogger(JwtServiceClientInterceptor.class);

    private final JwtServiceAuthUtil jwtUtil;
    private final JwtServiceAuthProperties properties;

    /** 调用方服务标识（通常从配置读取，如 spring.application.name） */
    private final String serviceId;

    /** 可选：服务显示名称 */
    private final String serviceName;

    public JwtServiceClientInterceptor(JwtServiceAuthUtil jwtUtil,
                                       JwtServiceAuthProperties properties,
                                       String serviceId) {
        this(jwtUtil, properties, serviceId, null);
    }

    public JwtServiceClientInterceptor(JwtServiceAuthUtil jwtUtil,
                                       JwtServiceAuthProperties properties,
                                       String serviceId,
                                       String serviceName) {
        this.jwtUtil = jwtUtil;
        this.properties = properties;
        this.serviceId = serviceId;
        this.serviceName = serviceName;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body,
                                        ClientHttpRequestExecution execution) throws IOException {
        // 生成 Token（每次请求生成新 Token，保证时效性）
        Map<String, Object> extraClaims = new HashMap<>();
        if (serviceName != null) {
            extraClaims.put("svc_name", serviceName);
        }

        String token = jwtUtil.generateToken(serviceId, extraClaims);

        // 附加到请求头
        request.getHeaders().set(properties.getHeaderName(), token);

        if (log.isDebugEnabled()) {
            log.debug("附加 JWT Token 到请求: {} {}, 调用方: {}",
                    request.getMethod(), request.getURI(), serviceId);
        }

        return execution.execute(request, body);
    }
}
