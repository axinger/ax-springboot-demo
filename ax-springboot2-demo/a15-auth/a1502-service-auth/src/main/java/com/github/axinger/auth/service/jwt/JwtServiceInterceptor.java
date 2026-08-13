package com.github.axinger.auth.service.jwt;

import cn.hutool.jwt.JWT;
import cn.hutool.json.JSONObject;
import com.github.axinger.auth.service.common.ServiceAuthContext;
import com.github.axinger.auth.service.common.ServiceAuthException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 服务端拦截器 — B 服务使用
 *
 * <p>一次性完成：提取 Token → 验证签名 → 校验有效期 → 解析服务身份 → 放入上下文</p>
 *
 * <p>使用方式：在 B 服务的 WebMvcConfigurer 中注册此拦截器。</p>
 */
public class JwtServiceInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(JwtServiceInterceptor.class);

    private final JwtServiceAuthUtil jwtUtil;
    private final JwtServiceAuthProperties properties;

    public JwtServiceInterceptor(JwtServiceAuthUtil jwtUtil, JwtServiceAuthProperties properties) {
        this.jwtUtil = jwtUtil;
        this.properties = properties;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 1. 从请求头提取 Token
        String token = request.getHeader(properties.getHeaderName());
        if (token == null || token.isEmpty()) {
            // 兼容 Bearer 前缀
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                token = authHeader.substring(7);
            }
        }

        if (token == null || token.isEmpty()) {
            throw new ServiceAuthException("缺少服务认证 Token（Header: " + properties.getHeaderName() + "）");
        }

        // 2. 验证签名 + 有效期
        JWT jwt = jwtUtil.parseAndVerify(token);

        // 3. 解析调用方身份，放入上下文
        String serviceId = jwtUtil.getServiceId(jwt);
        ServiceAuthContext.setCallerService(serviceId);
        ServiceAuthContext.setCallerServiceName((String) jwt.getPayload("svc_name"));
        ServiceAuthContext.setCallerIp(getClientIp(request));
        ServiceAuthContext.setAuthType("JWT");

        // 4. 将完整 claims 放入上下文（业务层可按需使用）
        Map<String, Object> claims = new HashMap<>();
        JSONObject claimsJson = jwt.getPayload().getClaimsJson();
        claimsJson.forEach(claims::put);
        ServiceAuthContext.setClaims(claims);

        log.debug("JWT 服务认证通过，调用方: {}", serviceId);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        // 清理 ThreadLocal，防止线程池复用导致信息泄漏
        ServiceAuthContext.clear();
    }

    /**
     * 获取客户端真实 IP（兼容代理）
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 多级代理取第一个
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
