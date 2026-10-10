package com.github.axinger.jdk21.context;

import org.slf4j.MDC;

/**
 * 04: 别再把请求信息藏在随手的 ThreadLocal 里
 * <p>
 * 旧写法: 静态 ThreadLocal，谁调用 remove？通常没人，在错误路径上。
 * 虚拟线程下更危险——每个请求拿到全新线程，旧的对池化线程的假设不再成立。
 * <p>
 * 新写法: ScopedValue，块结束时自动清理。你没法忘。
 * <p>
 * 用法:
 * <pre>
 * ScopedValue.where(RequestContext.TENANT, tenantId)
 *            .where(RequestContext.REQUEST_ID, requestId)
 *            .run(() -> chain.doFilter(req, res));
 * </pre>
 */
public final class RequestContext {

    /** 当前租户 ID */
    public static final ScopedValue<String> TENANT = ScopedValue.newInstance();

    /** 当前请求 ID */
    public static final ScopedValue<String> REQUEST_ID = ScopedValue.newInstance();

    /** 当前用户 ID */
    public static final ScopedValue<String> USER_ID = ScopedValue.newInstance();

    private RequestContext() {
    }

    /**
     * 初始化 MDC，方便日志中输出。
     * 在 Filter 或 Interceptor 中调用。
     */
    public static void initMdc() {
        String requestId = REQUEST_ID.orElse("unknown");
        String tenant = TENANT.orElse("unknown");
        MDC.put("requestId", requestId);
        MDC.put("tenant", tenant);
    }

    /**
     * 清理 MDC，在请求结束时调用。
     */
    public static void clearMdc() {
        MDC.clear();
    }
}
