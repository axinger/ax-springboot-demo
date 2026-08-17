package com.github.axinger.controller;

import com.github.axinger.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 认证接口 —— 登录/注册
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;

    // 模拟用户数据库
    private static final Map<String, String> USERS = new HashMap<>();

    static {
        // 预设用户: admin/123456, user1/123456
        USERS.put("admin", "123456");
        USERS.put("user1", "123456");
        USERS.put("user2", "123456");
    }

    /**
     * 用户登录
     * POST /auth/login
     * Body: { "username": "admin", "password": "123456" }
     */
    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> request) {
        String username = request.get("username");
        String password = request.get("password");

        // 校验用户名密码
        if (username != null && USERS.containsKey(username) && USERS.get(username).equals(password)) {
            String token = jwtUtil.generateToken(username);
            return Map.of(
                    "success", true,
                    "token", token,
                    "username", username,
                    "message", "登录成功"
            );
        }

        return Map.of("success", false, "message", "用户名或密码错误");
    }

    /**
     * 获取当前用户信息
     */
    @GetMapping("/info")
    public Map<String, Object> info(@RequestHeader("Authorization") String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            if (jwtUtil.validateToken(token)) {
                String username = jwtUtil.getUsernameFromToken(token);
                return Map.of("username", username, "valid", true);
            }
        }
        return Map.of("valid", false);
    }
}
