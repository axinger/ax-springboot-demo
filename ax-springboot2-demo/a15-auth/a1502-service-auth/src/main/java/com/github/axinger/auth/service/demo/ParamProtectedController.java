package com.github.axinger.auth.service.demo;

import com.github.axinger.auth.service.common.ServiceAuthContext;
import com.github.axinger.auth.service.jwt.JwtParamInterceptor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 参数签名保护的接口示例 — B 服务
 *
 * <p>业务参数不在 URL/Body 中传递，而是从 JWT Payload 的 params 字段提取。</p>
 *
 * <p>A 服务调用时：</p>
 * <pre>
 * 原请求: POST /api/internal/transfer { from: "A", to: "B", amount: 100 }
 * 拦截器转换后:
 *   URL: POST /api/internal/transfer  (无 Body)
 *   Header: X-Service-Token: JWT({ params: { from:"A", to:"B", amount:100 }, iss, aud, exp... })
 * </pre>
 *
 * <p>B 服务 Controller 从 request.getAttribute("jwt.params") 获取参数。</p>
 */
@RestController
@RequestMapping("/api/internal")
public class ParamProtectedController {

    /**
     * 示例：转账接口（参数防篡改）
     *
     * <p>如果攻击者篡改 amount 从 100 → 10000，JWT 签名验证会失败。</p>
     */
    @PostMapping("/transfer")
    public Map<String, Object> transfer(HttpServletRequest request) {
        // 从 JWT Payload 提取业务参数
        @SuppressWarnings("unchecked")
        Map<String, Object> params = (Map<String, Object>) request.getAttribute(JwtParamInterceptor.PARAMS_ATTR_KEY);

        if (params == null) {
            params = new HashMap<>();
        }

        String from = (String) params.get("from");
        String to = (String) params.get("to");
        Object amount = params.get("amount");

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("from", from);
        result.put("to", to);
        result.put("amount", amount);
        result.put("callerService", ServiceAuthContext.getCallerService());
        result.put("callerServiceName", ServiceAuthContext.getCallerServiceName());
        result.put("authType", ServiceAuthContext.getAuthType());

        return result;
    }

    /**
     * 示例：退款接口（参数防篡改）
     */
    @GetMapping("/refund")
    public Map<String, Object> refund(HttpServletRequest request,
                                      javax.servlet.http.HttpServletResponse response) {
        @SuppressWarnings("unchecked")
        Map<String, Object> params = (Map<String, Object>) request.getAttribute(JwtParamInterceptor.PARAMS_ATTR_KEY);

        if (params == null) {
            params = new HashMap<>();
        }

        String orderId = (String) params.get("orderId");
        Object reason = params.get("reason");

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("orderId", orderId);
        result.put("reason", reason);
        result.put("refundNo", "RF" + System.currentTimeMillis());
        result.put("callerService", ServiceAuthContext.getCallerService());

        return result;
    }

    /**
     * 示例：查询接口（参数防篡改）
     */
    @GetMapping("/query")
    public Map<String, Object> query(HttpServletRequest request) {
        @SuppressWarnings("unchecked")
        Map<String, Object> params = (Map<String, Object>) request.getAttribute(JwtParamInterceptor.PARAMS_ATTR_KEY);

        Map<String, Object> result = new HashMap<>();
        result.put("params", params);
        result.put("callerService", ServiceAuthContext.getCallerService());
        result.put("authType", ServiceAuthContext.getAuthType());

        return result;
    }
}
