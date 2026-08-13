package com.github.axinger.auth.service.config;

import com.github.axinger.auth.service.common.ServiceAuthException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

/**
 * 服务认证全局异常处理
 */
@RestControllerAdvice
public class ServiceAuthGlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ServiceAuthGlobalExceptionHandler.class);

    @ExceptionHandler(ServiceAuthException.class)
    public ResponseEntity<Map<String, Object>> handleServiceAuthException(ServiceAuthException e) {
        log.warn("服务间认证失败: {}", e.getMessage());

        Map<String, Object> body = new HashMap<>();
        body.put("code", e.getCode());
        body.put("message", e.getMessage());
        body.put("timestamp", System.currentTimeMillis());

        return ResponseEntity.status(e.getCode()).body(body);
    }
}
