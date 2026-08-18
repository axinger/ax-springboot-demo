package com.github.axinger.controller;

import com.github.axinger.entity.SysUser;
import com.github.axinger.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 认证模块控制器
 *
 * <p>提供登录状态查询、当前用户信息查询等认证相关接口。
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final SysUserService sysUserService;

    /**
     * 查询登录状态（需登录）
     */
    @GetMapping("/isLogin")
    public Map<String, Object> isLogin() {
        Map<String, Object> map = new HashMap<>();
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        map.put("isLogin", auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal()));
        map.put("username", auth != null ? auth.getName() : null);
        return map;
    }

    /**
     * 查询当前用户详细信息（含角色和权限码）
     */
    @GetMapping("/userInfo")
    public Map<String, Object> userInfo() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Map<String, Object> map = new HashMap<>();
        if (auth != null && auth.isAuthenticated()) {
            String username = auth.getName();
            SysUser user = sysUserService.findByUsername(username);
            map.put("username", user.getUsername());
            map.put("nickName", user.getNickName());
            map.put("email", user.getEmail());
            map.put("status", user.getStatus());
            if (user.getRoles() != null) {
                map.put("roles", user.getRoles().stream()
                        .map(r -> Map.of("roleId", r.getRoleId(), "roleName", r.getRoleName(), "roleKey", r.getRoleKey()))
                        .toList());
            }
            map.put("authorities", auth.getAuthorities().stream()
                    .map(a -> a.getAuthority()).toList());
        }
        return map;
    }

    /**
     * 查询当前用户角色和权限码
     */
    @GetMapping("/roles")
    public Map<String, Object> roles() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Map<String, Object> map = new HashMap<>();
        if (auth != null) {
            map.put("roles", auth.getAuthorities().stream()
                    .map(a -> a.getAuthority())
                    .filter(a -> !a.contains(":"))
                    .toList());
            map.put("permissions", auth.getAuthorities().stream()
                    .map(a -> a.getAuthority())
                    .filter(a -> a.contains(":"))
                    .toList());
        }
        return map;
    }
}
