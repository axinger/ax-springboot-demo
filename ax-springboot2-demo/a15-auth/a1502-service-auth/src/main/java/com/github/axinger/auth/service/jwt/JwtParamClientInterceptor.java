package com.github.axinger.auth.service.jwt;

import cn.hutool.core.util.StrUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 参数签名客户端拦截器 — A 服务使用
 *
 * <p>将请求中的 Query 参数和 Body 参数提取出来，放入 JWT Payload，
 * 然后替换原请求：URL 去掉参数，Body 清空，JWT 放入 Header。</p>
 *
 * <p><b>效果：</b></p>
 * <pre>
 * 原请求: GET /api/refund?id=1&amount=99
 * 转换后: GET /api/refund
 *         Header: X-Service-Token = JWT({ params: { id:1, amount:99 }, iss, aud, exp ... })
 * </pre>
 *
 * <p>这样 B 服务从 JWT 取出参数执行业务，参数篡改会导致 JWT 签名验证失败。</p>
 */
public class JwtParamClientInterceptor implements ClientHttpRequestInterceptor {

    private static final Logger log = LoggerFactory.getLogger(JwtParamClientInterceptor.class);

    private final JwtParamAuthUtil jwtParamUtil;
    private final JwtServiceAuthProperties properties;
    private final String serviceId;
    private final String serviceName;

    public JwtParamClientInterceptor(JwtParamAuthUtil jwtParamUtil,
                                     JwtServiceAuthProperties properties,
                                     String serviceId) {
        this(jwtParamUtil, properties, serviceId, null);
    }

    public JwtParamClientInterceptor(JwtParamAuthUtil jwtParamUtil,
                                     JwtServiceAuthProperties properties,
                                     String serviceId,
                                     String serviceName) {
        this.jwtParamUtil = jwtParamUtil;
        this.properties = properties;
        this.serviceId = serviceId;
        this.serviceName = serviceName;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body,
                                        ClientHttpRequestExecution execution) throws IOException {

        Map<String, Object> params = new HashMap<>();

        // 1. 提取 URL Query 参数
        URI uri = request.getURI();
        if (StrUtil.isNotBlank(uri.getQuery())) {
            UriComponentsBuilder.fromUri(uri).build().getQueryParams()
                    .forEach((key, values) -> {
                        if (values != null && !values.isEmpty()) {
                            params.put(key, values.get(0));
                        }
                    });
        }

        // 2. 提取 Body 参数（JSON 格式）
        if (body != null && body.length > 0) {
            try {
                String bodyStr = new String(body, java.nio.charset.StandardCharsets.UTF_8);
                // 简单 JSON 解析（可用 Hutool JSON 或 Jackson）
                Map<String, Object> bodyMap = cn.hutool.json.JSONUtil.toBean(bodyStr, Map.class);
                if (bodyMap != null) {
                    params.putAll(bodyMap);
                }
            } catch (Exception e) {
                // Body 不是 JSON，保留原始 body 不提取
                log.debug("Body 不是 JSON 格式，保留原始 body");
            }
        }

        // 3. 将参数放入 JWT
        Map<String, Object> extraClaims = new HashMap<>();
        if (serviceName != null) {
            extraClaims.put("svc_name", serviceName);
        }

        String token = jwtParamUtil.generateToken(serviceId, params, extraClaims);

        // 4. 替换请求：去掉 URL 参数，清空 Body，JWT 入 Header
        //    重建无参数的 URI
        URI cleanUri = UriComponentsBuilder.fromUri(uri)
                .replaceQuery(null)
                .build(true)
                .toUri();

        HttpRequestWrapper wrappedRequest = new HttpRequestWrapper(request, cleanUri);
        wrappedRequest.getHeaders().set(properties.getHeaderName(), token);

        if (log.isDebugEnabled()) {
            log.debug("参数放入 JWT: {} {}, params={}, token={}...",
                    request.getMethod(), cleanUri, params, token.substring(0, 50));
        }

        // 5. 发送无 Body 的请求（参数已在 JWT 中）
        return execution.execute(wrappedRequest, null);
    }

    /**
     * HttpRequest 包装器 — 支持替换 URI
     */
    private static class HttpRequestWrapper implements HttpRequest {
        private final HttpRequest delegate;
        private final URI uri;

        HttpRequestWrapper(HttpRequest delegate, URI uri) {
            this.delegate = delegate;
            this.uri = uri;
        }

        @Override
        public String getMethodValue() {
            return delegate.getMethodValue();
        }

        @Override
        public URI getURI() {
            return uri;
        }

        @Override
        public HttpHeaders getHeaders() {
            return delegate.getHeaders();
        }
    }
}
