package com.github.axinger.config;

import cn.hutool.core.util.IdUtil;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * MDC 拦截器 - 自动设置 traceId 和 userId 到日志上下文
 * <p>
 * 生产环境注意事项：
 * 1. traceId 优先从请求头获取（支持上游传入），没有则生成
 * 2. userId 从请求头 X-User-Id 获取，不再硬编码
 * 3. 异步场景需在子线程中手动传递 MDC（使用 MdcTaskDecorator）
 *
 * @author xing
 */
@Component
public class MdcInterceptor implements HandlerInterceptor {

    public static final String TRACE_ID_KEY = "traceId";
    public static final String USER_ID_KEY = "userId";
    public static final String HEADER_TRACE_ID = "X-Trace-Id";
    public static final String HEADER_USER_ID = "X-User-Id";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 从请求头获取 traceId（支持链路穿透），没有则生成新的
        String traceId = request.getHeader(HEADER_TRACE_ID);
        if (traceId == null || traceId.isEmpty()) {
            traceId = IdUtil.fastSimpleUUID();
        }

        // 从请求头获取 userId，不再硬编码
        String userId = request.getHeader(HEADER_USER_ID);
        if (userId == null || userId.isEmpty()) {
            userId = "anonymous";
        }

        MDC.put(TRACE_ID_KEY, traceId);
        MDC.put(USER_ID_KEY, userId);

        // 将 traceId 添加到响应头，便于调用方追踪
        response.setHeader(HEADER_TRACE_ID, traceId);

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 请求完成后清理 MDC，防止内存泄漏（线程池复用场景尤其重要）
        MDC.clear();
    }
}
