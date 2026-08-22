package com.github.axinger.config;

import com.axing.common.response.dto.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.web.servlet.error.ErrorAttributes;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class CustomErrorController implements ErrorController {

    private final ErrorAttributes errorAttributes;


    /**
     * 专门处理 JSON 格式的错误响应
     */
    @RequestMapping("${server.error.path:/error}")
    public ResponseEntity<?> handleError(HttpServletRequest request) {
        // 1. 获取 HTTP 状态码
        HttpStatus status = getStatus(request);

        // 2. 如果是 404 错误，进行自定义处理
//        if (status == HttpStatus.NOT_FOUND) {

        if (status.is4xxClientError()) {
            // 【核心修改点】：将 HttpServletRequest 包装为 ServletWebRequest
            WebRequest webRequest = new ServletWebRequest(request);

            // 使用 ErrorAttributes 获取标准的错误信息 map
            Map<String, Object> errorAttributesMap = this.errorAttributes.getErrorAttributes(
                    webRequest,
                    org.springframework.boot.web.error.ErrorAttributeOptions.of(
                            org.springframework.boot.web.error.ErrorAttributeOptions.Include.MESSAGE,
                            org.springframework.boot.web.error.ErrorAttributeOptions.Include.BINDING_ERRORS
                    )
            );

            String path = (String) errorAttributesMap.get("path");

            // 返回你项目统一的 Result 格式
            return ResponseEntity.status(HttpStatus.OK)
                    .body(Result.builder()
                            .code(status.value())
                            .msg("请求路径不存在: " + path)
                            .build());
//            return Result.fail(status.value(), "请求路径不存在: " + path);
        }

        // 3. 对于非 404 错误，返回 null，让 Spring Boot 的默认 BasicErrorController 处理
        return ResponseEntity.status(HttpStatus.OK)
                .body(Result.fail(status.value(), "未知错误"));

//        return Result.fail(status.value(), "未知错误");
    }

    /**
     * 从 request 中获取 HttpStatus
     */
    private HttpStatus getStatus(HttpServletRequest request) {

        Integer statusCode = (Integer) request.getAttribute("javax.servlet.error.status_code");
        if (statusCode == null) {
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }
        try {
            return HttpStatus.valueOf(statusCode);
        } catch (Exception ex) {
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }
    }
}