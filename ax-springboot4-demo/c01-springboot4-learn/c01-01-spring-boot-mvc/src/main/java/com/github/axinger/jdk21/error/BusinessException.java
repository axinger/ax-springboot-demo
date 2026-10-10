package com.github.axinger.jdk21.error;

import org.springframework.http.HttpStatus;

/**
 * 业务异常，携带 HTTP 状态码和错误类型。
 * 配合 GlobalExceptionHandler 统一转换为 ProblemDetail 响应。
 */
public class BusinessException extends RuntimeException {

    private final HttpStatus status;
    private final String type;

    public BusinessException(HttpStatus status, String type, String detail) {
        super(detail);
        this.status = status;
        this.type = type;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getType() {
        return type;
    }
}
