package com.github.axinger.auth.service.apikey;

import cn.hutool.core.util.StrUtil;
import com.github.axinger.auth.service.common.ServiceAuthContext;
import com.github.axinger.auth.service.common.ServiceAuthException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * API Key 服务端拦截器 — B 服务使用
 *
 * <p>一次性完成：提取 Key + Timestamp + Signature → 查找 Secret → 验证签名 → 校验时间戳</p>
 */
public class ApiKeyServiceInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(ApiKeyServiceInterceptor.class);

    private final ApiKeyServiceAuthUtil authUtil;
    private final ApiKeyServiceAuthProperties properties;

    public ApiKeyServiceInterceptor(ApiKeyServiceAuthUtil authUtil, ApiKeyServiceAuthProperties properties) {
        this.authUtil = authUtil;
        this.properties = properties;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 1. 提取请求头
        String apiKey = request.getHeader(properties.getHeaderApiKey());
        String timestamp = request.getHeader(properties.getHeaderTimestamp());
        String signature = request.getHeader(properties.getHeaderSignature());

        if (StrUtil.hasBlank(apiKey, timestamp, signature)) {
            throw new ServiceAuthException(
                    "缺少服务认证头：" + properties.getHeaderApiKey() + ", "
                            + properties.getHeaderTimestamp() + ", " + properties.getHeaderSignature());
        }

        // 2. 验证签名 + 时间戳
        ApiKeyServiceAuthProperties.TrustedService service =
                authUtil.verify(apiKey, timestamp, signature);

        if (service == null) {
            throw new ServiceAuthException(403, "服务认证失败：无效的 API Key 或签名");
        }

        // 3. 放入上下文
        ServiceAuthContext.setCallerService(service.getKey());
        ServiceAuthContext.setCallerServiceName(service.getName());
        ServiceAuthContext.setCallerIp(getClientIp(request));
        ServiceAuthContext.setAuthType("API_KEY");

        log.debug("API Key 服务认证通过，调用方: {} ({})", service.getKey(), service.getName());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        ServiceAuthContext.clear();
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
