package com.github.axinger.jdk21.error;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;

/**
 * 05: 别让每个 Controller 返回不同形状的错误
 * 10: 别让框架异常变成你的公开 API
 * <p>
 * 统一错误响应格式: RFC 7807 ProblemDetail。
 * 每个错误都有: type、title、status、detail、requestId。
 * <p>
 * 框架异常（如 DataIntegrityViolationException）不会泄漏堆栈跟踪和数据库 schema，
 * 而是返回故意模糊的错误信息，完整细节留在日志里。
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 05: 统一业务异常 → ProblemDetail (409 Conflict, 404 Not Found 等)
     */
    @ExceptionHandler(BusinessException.class)
    public ProblemDetail handleBusiness(BusinessException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(ex.getStatus(), ex.getMessage());
        pd.setType(URI.create("https://api.example.com/problems/" + ex.getType()));
        pd.setProperty("requestId", MDC.get("requestId"));
        return pd;
    }

    /**
     * 10: DataIntegrityViolationException → 409 Conflict
     * 故意模糊的 detail，不泄漏数据库 schema、约束名、包结构。
     * 完整细节留在日志里。
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleConflict(DataIntegrityViolationException ex) {
        log.warn("constraint violation", ex); // 完整细节留在日志里

        ProblemDetail pd = ProblemDetail.forStatus(HttpStatusCode.valueOf(409));
        pd.setType(URI.create("https://api.example.com/problems/conflict"));
        pd.setDetail("The resource conflicts with existing data.");
        pd.setProperty("requestId", MDC.get("requestId"));
        return pd;
    }

    /**
     * 外部服务超时 → 504 Gateway Timeout
     */
    @ExceptionHandler(ResourceAccessException.class)
    public ProblemDetail handleTimeout(ResourceAccessException ex) {
        log.error("downstream timeout", ex);

        ProblemDetail pd = ProblemDetail.forStatus(HttpStatusCode.valueOf(504));
        pd.setType(URI.create("https://api.example.com/problems/downstream-timeout"));
        pd.setDetail("The upstream service did not respond in time.");
        pd.setProperty("requestId", MDC.get("requestId"));
        return pd;
    }

    /**
     * 兜底: 未知异常 → 500，不泄漏任何内部信息
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnknown(Exception ex) {
        log.error("unexpected error", ex);

        ProblemDetail pd = ProblemDetail.forStatus(HttpStatusCode.valueOf(500));
        pd.setType(URI.create("https://api.example.com/problems/internal-error"));
        pd.setDetail("An unexpected error occurred. Please contact support with the request ID.");
        pd.setProperty("requestId", MDC.get("requestId"));
        return pd;
    }
}
