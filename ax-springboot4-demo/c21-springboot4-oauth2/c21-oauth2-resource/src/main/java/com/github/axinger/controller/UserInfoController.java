package com.github.axinger.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户信息控制器 — 通过 JWT 令牌获取当前用户信息
 *
 * <p>本控制器演示了资源服务器如何从 JWT 令牌中提取用户信息，
 * 而无需再次查询数据库或调用授权服务器。
 *
 * <p>使用 {@code @AuthenticationPrincipal Jwt jwt} 注入当前请求的 JWT 对象。
 * Spring Security 在验证 JWT 后，将其解码为 {@link org.springframework.security.oauth2.jwt.Jwt} 对象并放入 SecurityContext。
 *
 * <h3>JWT 标准声明（Registered Claims）</h3>
 * <ul>
 *   <li>{@code sub} — Subject，用户唯一标识</li>
 *   <li>{@code iss} — Issuer，令牌签发者（授权服务器地址）</li>
 *   <li>{@code aud} — Audience，令牌受众（应包含资源服务器标识）</li>
 *   <li>{@code exp} — Expiration Time，过期时间</li>
 *   <li>{@code iat} — Issued At，签发时间</li>
 *   <li>{@code scope} — 用户授权的权限范围</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/user")
public class UserInfoController {

    /**
     * 获取当前用户基本信息
     * <p>从 JWT 令牌中提取关键声明信息，无需查询数据库。
     * 需要 {@code SCOPE_profile} 权限。
     */
    @GetMapping("/info")
    @PreAuthorize("hasAuthority('SCOPE_profile')")
    public Map<String, Object> userInfo(@AuthenticationPrincipal Jwt jwt) {
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("sub", jwt.getSubject());
        userInfo.put("username", jwt.getClaimAsString("sub"));
        userInfo.put("issuer", jwt.getIssuer().toString());
        userInfo.put("expiresAt", jwt.getExpiresAt());
        userInfo.put("scopes", jwt.getClaimAsStringList("scope"));
        return userInfo;
    }

    /**
     * 获取 JWT 令牌中的全部声明信息
     * <p>返回完整的 JWT claims 集合，用于调试和理解 JWT 结构。
     * 需要 {@code SCOPE_profile} 权限。
     */
    @GetMapping("/profile")
    @PreAuthorize("hasAuthority('SCOPE_profile')")
    public Map<String, Object> profile(@AuthenticationPrincipal Jwt jwt) {
        return jwt.getClaims();
    }
}
