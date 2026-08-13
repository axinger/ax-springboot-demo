package com.github.axinger.auth.service.demo;

import com.github.axinger.auth.service.common.ServiceAuthContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 内部服务接口示例 — B 服务的受保护接口
 *
 * <p>被 JWT 或 API Key 拦截器保护，业务代码可直接从 ServiceAuthContext 获取调用方身份。</p>
 */
@RestController
@RequestMapping("/api/internal")
public class InternalApiController {

    /**
     * 示例：获取当前用户信息（内部服务间调用）
     */
    @GetMapping("/user-info")
    public Map<String, Object> getUserInfo(Long userId) {
        Map<String, Object> result = new HashMap<>();

        // 从认证上下文获取调用方身份
        result.put("callerService", ServiceAuthContext.getCallerService());
        result.put("callerServiceName", ServiceAuthContext.getCallerServiceName());
        result.put("callerIp", ServiceAuthContext.getCallerIp());
        result.put("authType", ServiceAuthContext.getAuthType());

        // 业务逻辑...
        result.put("userId", userId);
        result.put("userName", "用户" + userId);
        result.put("data", "这是 B 服务的业务数据");

        return result;
    }

    /**
     * 示例：订单查询（内部服务间调用）
     */
    @GetMapping("/order-detail")
    public Map<String, Object> getOrderDetail(String orderId) {
        Map<String, Object> result = new HashMap<>();
        result.put("callerService", ServiceAuthContext.getCallerService());
        result.put("authType", ServiceAuthContext.getAuthType());
        result.put("orderId", orderId);
        result.put("orderStatus", "PAID");
        result.put("amount", 99.00);
        return result;
    }
}
