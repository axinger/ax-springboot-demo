package com.github.axinger.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.UUID;

/**
 * 安全工具类
 * 获取当前登录用户信息
 *
 * @author xing
 */
@Slf4j
public class SecurityUtils {

    /**
     * 获取当前用户ID
     * 如果未登录，返回默认用户（开发环境）
     *
     * @return 当前用户ID
     */
    public static String getCurrentUserId() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof UserDetails userDetails) {
                return userDetails.getUsername();
            }
            if (authentication != null && authentication.getPrincipal() instanceof String principal) {
                return principal;
            }
        } catch (Exception e) {
            log.warn("获取当前用户ID失败: {}", e.getMessage());
        }
        // 开发环境默认返回 admin
        return "admin";
    }

    /**
     * 生成业务主键
     *
     * @return 业务主键
     */
    public static String generateBusinessKey() {
        return "BIZ_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 8);
    }

    /**
     * 生成流程实例ID
     *
     * @return 流程实例ID
     */
    public static String generateProcessInstanceId() {
        return "PROC_" + System.currentTimeMillis();
    }
}
