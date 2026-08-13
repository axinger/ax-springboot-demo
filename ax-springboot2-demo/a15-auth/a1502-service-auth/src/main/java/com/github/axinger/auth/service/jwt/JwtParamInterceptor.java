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
 * JWT 参数签名服务端拦截器 — B 服务使用
 *
 * <p>从 Header 提取 JWT → 验证签名 → 从 Payload 提取业务参数 → 放入 Request Attribute。</p>
 *
 * <p>业务 Controller 通过 {@code request.getAttribute("jwt.params")} 获取参数，
 * 或直接从 {@link ServiceAuthContext} 获取调用方身份。</p>
 *
 * <p><b>效果：</b>参数篡改 → JWT 签名验证失败 → 401 拒绝请求。</p>
 */
public class JwtParamInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(JwtParamInterceptor.class);

    /** Request Attribute Key：存放从 JWT 提取的业务参数 */
    public static final String PARAMS_ATTR_KEY = "jwt.params";

    /** Request Attribute Key：存放从 JWT 提取的完整 claims */
    public static final String CLAIMS_ATTR_KEY = "jwt.claims";

    private final JwtParamAuthUtil jwtParamUtil;
    private final JwtServiceAuthProperties properties;

    public JwtParamInterceptor(JwtParamAuthUtil jwtParamUtil, JwtServiceAuthProperties properties) {
        this.jwtParamUtil = jwtParamUtil;
        this.properties = properties;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 1. 从请求头提取 Token
        String token = request.getHeader(properties.getHeaderName());
        if (token == null || token.isEmpty()) {
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                token = authHeader.substring(7);
            }
        }

        if (token == null || token.isEmpty()) {
            throw new ServiceAuthException("缺少 JWT 参数签名 Token（Header: " + properties.getHeaderName() + "）");
        }

        // 2. 验证签名（参数篡改则失败）
        JWT jwt = jwtParamUtil.parseAndVerify(token);

        // 3. 提取业务参数，放入 Request Attribute
        Map<String, Object> params = jwtParamUtil.getParams(jwt);
        request.setAttribute(PARAMS_ATTR_KEY, params);

        // 4. 提取完整 claims
        Map<String, Object> claims = new HashMap<>();
        JSONObject claimsJson = jwt.getPayload().getClaimsJson();
        claimsJson.forEach(claims::put);
        request.setAttribute(CLAIMS_ATTR_KEY, claims);

        // 5. 设置认证上下文
        String serviceId = jwtParamUtil.getServiceId(jwt);
        ServiceAuthContext.setCallerService(serviceId);
        ServiceAuthContext.setCallerServiceName((String) jwt.getPayload("svc_name"));
        ServiceAuthContext.setCallerIp(getClientIp(request));
        ServiceAuthContext.setAuthType("JWT_PARAM");

        log.debug("JWT 参数签名验证通过，调用方: {}, params: {}", serviceId, params.keySet());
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
