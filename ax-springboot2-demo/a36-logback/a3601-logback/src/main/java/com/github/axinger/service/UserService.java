package com.github.axinger.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 用户服务 - 演示自定义业务日志名称
 *
 * <p>使用方式：
 * <ol>
 *   <li>在 logback-business.xml 中定义 {@code <logger name="USER_LOG">}</li>
 *   <li>在 Java 代码中 {@code LoggerFactory.getLogger("USER_LOG")} 获取</li>
 *   <li>日志自动写入 user_info.log + user_error.log</li>
 * </ol>
 *
 * @author xing
 */
@Service
public class UserService {

    /**
     * 用户业务日志 - 输出到 user_info.log / user_error.log
     */
    private static final Logger userLog = LoggerFactory.getLogger("USER_LOG");

    /**
     * 通用日志 - 输出到 info.log / warn.log / error.log / all.log
     */
    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    public void login(String username) {
        log.info("用户登录请求 | username={}", username);
        userLog.info("用户登录开始 | username={}", username);

        // 模拟业务逻辑
        if (username == null || username.isEmpty()) {
            userLog.error("用户名不能为空");
            throw new IllegalArgumentException("用户名不能为空");
        }

        userLog.info("用户登录成功 | username={}", username);
    }

    public void logout(String userId) {
        userLog.info("用户登出 | userId={}", userId);
    }
}
