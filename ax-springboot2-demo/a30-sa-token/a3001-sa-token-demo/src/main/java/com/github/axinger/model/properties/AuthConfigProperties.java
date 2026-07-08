package com.github.axinger.model.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * 鉴权路径配置（从 application.yml 读取）
 *
 * <p>接口权限已迁移到 MySQL sys_menu 表控制，本配置仅保留：
 * <ul>
 *   <li>超管角色列表（匹配 sys_role.role_key）</li>
 *   <li>登录校验白名单/忽略路径</li>
 * </ul>
 */
@Data
@ConfigurationProperties(prefix = "auth-config")
public class AuthConfigProperties {

    /**
     * 超管角色标识列表（role_key）
     * 拥有其中任一角色直接放行，不走 sys_menu perms 校验
     */
    private List<String> superAdminRoles;

    /** 完全跳过拦截器的路径（Swagger、静态资源等） */
    private List<String> ignorePathList;

    /** 需要登录校验的路径 */
    private List<String> matchPathList;

    /** 登录白名单（在 match 中但免登录） */
    private List<String> notMatchPathList;
}
