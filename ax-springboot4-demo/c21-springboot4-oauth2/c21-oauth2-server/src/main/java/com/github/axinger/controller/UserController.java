package com.github.axinger.controller;

import com.github.axinger.entity.SysUser;
import com.github.axinger.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.HashMap;
import java.util.Map;

/**
 * OIDC 用户信息端点（UserInfo Endpoint）
 *
 * <p>这是 OpenID Connect 协议的标准端点，允许客户端通过 Access Token 获取用户的基本信息。
 * 对应 OIDC 的 {@code openid} scope。
 *
 * <h3>调用方式</h3>
 * <pre>
 * GET /userinfo
 * Authorization: Bearer {access_token}
 * </pre>
 *
 * <h3>返回的 Claims</h3>
 * <ul>
 *   <li>{@code sub} — 用户唯一标识（Subject Identifier）</li>
 *   <li>{@code name} — 用户名</li>
 *   <li>{@code email} — 邮箱</li>
 *   <li>{@code phone} — 手机号</li>
 *   <li>{@code real_name} — 真实姓名</li>
 *   <li>{@code roles} — 角色编码列表</li>
 * </ul>
 */
@RestController
@RequiredArgsConstructor
public class UserController {

    private final SysUserService sysUserService;

    /**
     * OIDC 用户信息端点
     * <p>客户端使用 Access Token 调用此端点，获取当前令牌对应用户的详细信息。
     * Spring Security 会自动验证 Bearer Token 的有效性，并将用户信息注入为 Principal。
     */
    @GetMapping("/userinfo")
    public ResponseEntity<Map<String, Object>> userInfo(Principal principal) {
        SysUser user = sysUserService.findByUsername(principal.getName());
        Map<String, Object> userInfo = new HashMap<>();
        // sub 是 OIDC 标准 claim，表示用户唯一标识
        userInfo.put("sub", user.getUserId().toString());
        userInfo.put("name", user.getUsername());
        userInfo.put("email", user.getEmail());
        userInfo.put("phone", user.getPhoneNumber());
        userInfo.put("nick_name", user.getNickName());
        if (user.getRoles() != null) {
            userInfo.put("roles", user.getRoles().stream().map(r -> r.getRoleKey()).toList());
        }
        return ResponseEntity.ok(userInfo);
    }
}
