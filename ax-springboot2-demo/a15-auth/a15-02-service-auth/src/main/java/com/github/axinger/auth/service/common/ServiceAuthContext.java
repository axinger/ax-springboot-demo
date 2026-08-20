package com.github.axinger.auth.service.common;

/**
 * 服务间调用认证上下文 — 保存当前请求的服务身份信息
 *
 * <p>服务端拦截器解析 JWT 或 API Key 后，将调用方服务标识存入此上下文，
 * 业务代码可随时获取"是哪个服务在调用我"。</p>
 *
 * <p>使用 ThreadLocal 保证线程安全，需在请求结束时清理。</p>
 */
public class ServiceAuthContext {

    private static final ThreadLocal<String> CALLER_SERVICE = new ThreadLocal<>();

    /** 调用方服务名称 */
    private static final ThreadLocal<String> CALLER_SERVICE_NAME = new ThreadLocal<>();

    /** 调用方服务 IP */
    private static final ThreadLocal<String> CALLER_IP = new ThreadLocal<>();

    /** 认证方式：JWT / API_KEY */
    private static final ThreadLocal<String> AUTH_TYPE = new ThreadLocal<>();

    /** 扩展属性（如 JWT 原始 payload） */
    private static final ThreadLocal<java.util.Map<String, Object>> CLAIMS = new ThreadLocal<>();

    private ServiceAuthContext() {
    }

    public static void setCallerService(String serviceId) {
        CALLER_SERVICE.set(serviceId);
    }

    public static String getCallerService() {
        return CALLER_SERVICE.get();
    }

    public static void setCallerServiceName(String serviceName) {
        CALLER_SERVICE_NAME.set(serviceName);
    }

    public static String getCallerServiceName() {
        return CALLER_SERVICE_NAME.get();
    }

    public static void setCallerIp(String ip) {
        CALLER_IP.set(ip);
    }

    public static String getCallerIp() {
        return CALLER_IP.get();
    }

    public static void setAuthType(String authType) {
        AUTH_TYPE.set(authType);
    }

    public static String getAuthType() {
        return AUTH_TYPE.get();
    }

    public static void setClaims(java.util.Map<String, Object> claims) {
        CLAIMS.set(claims);
    }

    public static java.util.Map<String, Object> getClaims() {
        return CLAIMS.get();
    }

    /**
     * 清理当前线程的认证信息（防止线程池复用导致信息泄漏）
     */
    public static void clear() {
        CALLER_SERVICE.remove();
        CALLER_SERVICE_NAME.remove();
        CALLER_IP.remove();
        AUTH_TYPE.remove();
        CLAIMS.remove();
    }

    @Override
    public String toString() {
        return "ServiceAuthContext{" +
                "callerService='" + CALLER_SERVICE.get() + '\'' +
                ", callerServiceName='" + CALLER_SERVICE_NAME.get() + '\'' +
                ", callerIp='" + CALLER_IP.get() + '\'' +
                ", authType='" + AUTH_TYPE.get() + '\'' +
                '}';
    }
}
