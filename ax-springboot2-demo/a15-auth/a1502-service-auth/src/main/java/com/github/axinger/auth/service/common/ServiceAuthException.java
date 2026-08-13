package com.github.axinger.auth.service.common;

/**
 * 服务间认证异常
 */
public class ServiceAuthException extends RuntimeException {

    private final int code;

    public ServiceAuthException(String message) {
        this(401, message);
    }

    public ServiceAuthException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
