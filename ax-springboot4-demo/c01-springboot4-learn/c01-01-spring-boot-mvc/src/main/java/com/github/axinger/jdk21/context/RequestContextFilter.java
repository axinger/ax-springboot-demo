package com.github.axinger.jdk21.context;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * 04: 使用 ScopedValue 传播请求上下文。
 * <p>
 * 在 Filter 入口处设置 ScopedValue，整个请求链都能访问。
 * 块结束时自动清理，不可能泄漏到下一个请求。
 */
@Component
public class RequestContextFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        String requestId = UUID.randomUUID().toString().substring(0, 8);
        String tenant = request.getHeader("X-Tenant");
        String userId = request.getHeader("X-User");

        // ScopedValue: 块结束时自动清理，你没法忘
        ScopedValue.where(RequestContext.REQUEST_ID, requestId)
                .where(RequestContext.TENANT, tenant != null ? tenant : "default")
                .where(RequestContext.USER_ID, userId != null ? userId : "anonymous")
                .run(() -> {
                    RequestContext.initMdc();
                    try {
                        chain.doFilter(request, response);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    } finally {
                        RequestContext.clearMdc();
                    }
                });
    }
}
