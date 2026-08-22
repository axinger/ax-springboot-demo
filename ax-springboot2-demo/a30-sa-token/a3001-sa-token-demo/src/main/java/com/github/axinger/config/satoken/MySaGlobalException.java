package com.github.axinger.config.satoken;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.SaTokenException;
import com.axing.common.response.dto.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * @author xing
 * ${axing.response.base-packages:} 有问题
 */
@Slf4j
@ResponseBody
@RestControllerAdvice
@RequiredArgsConstructor
public class MySaGlobalException {
    @ExceptionHandler(SaTokenException.class)
    @ResponseBody
    public Result<?> saTokenException(SaTokenException nle) {
        return Result.fail(nle.getMessage());
    }

    @ExceptionHandler(NotLoginException.class)
    @ResponseBody
    public Result<?> handlerNotLoginException(NotLoginException nle) {
        String message = switch (nle.getType()) {
            case NotLoginException.INVALID_TOKEN -> "token 无效";
            case NotLoginException.TOKEN_TIMEOUT -> "token 已过期";
            case NotLoginException.KICK_OUT -> "token 已被踢下线";
            default -> nle.getMessage();
        };
        return Result.fail(message);
    }
}
