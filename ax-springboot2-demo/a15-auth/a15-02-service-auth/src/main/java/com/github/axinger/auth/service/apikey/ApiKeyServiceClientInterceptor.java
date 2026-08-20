package com.github.axinger.auth.service.apikey;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

/**
 * API Key 客户端拦截器 — A 服务使用
 *
 * <p>通过 RestTemplate 自动附加 API Key + Timestamp + Signature 到每次请求头中。</p>
 *
 * <p>使用方式：</p>
 * <pre>{@code
 * RestTemplate restTemplate = new RestTemplate();
 * restTemplate.getInterceptors().add(
 *     new ApiKeyServiceClientInterceptor(authUtil, properties, "order-service-key-001"));
 * }</pre>
 */
public class ApiKeyServiceClientInterceptor implements ClientHttpRequestInterceptor {

    private static final Logger log = LoggerFactory.getLogger(ApiKeyServiceClientInterceptor.class);

    private final ApiKeyServiceAuthUtil authUtil;
    private final ApiKeyServiceAuthProperties properties;
    private final String apiKey;
    private final String apiSecret;

    public ApiKeyServiceClientInterceptor(ApiKeyServiceAuthUtil authUtil,
                                          ApiKeyServiceAuthProperties properties,
                                          String apiKey,
                                          String apiSecret) {
        this.authUtil = authUtil;
        this.properties = properties;
        this.apiKey = apiKey;
        this.apiSecret = apiSecret;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body,
                                        ClientHttpRequestExecution execution) throws IOException {
        // 生成当前时间戳
        long timestamp = System.currentTimeMillis();

        // 计算签名
        String signature = authUtil.generateSignature(apiKey, apiSecret, timestamp);

        // 附加到请求头
        request.getHeaders().set(properties.getHeaderApiKey(), apiKey);
        request.getHeaders().set(properties.getHeaderTimestamp(), String.valueOf(timestamp));
        request.getHeaders().set(properties.getHeaderSignature(), signature);

        if (log.isDebugEnabled()) {
            log.debug("附加 API Key 认证到请求: {} {}, apiKey: {}",
                    request.getMethod(), request.getURI(), apiKey);
        }

        return execution.execute(request, body);
    }
}
