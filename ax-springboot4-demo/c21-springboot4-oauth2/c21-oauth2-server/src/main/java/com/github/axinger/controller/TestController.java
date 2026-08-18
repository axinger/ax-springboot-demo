package com.github.axinger.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 测试模块控制器
 *
 * <p>仅需登录即可访问（无需特定权限码）。
 * 所有已登录用户（包括 eric 基础账号）均可访问。
 */
@RestController
@RequestMapping("/test")
public class TestController {

    /**
     * 测试接口1 — 需登录
     * <p>✅ 所有已登录用户
     */
    @GetMapping("/test1")
    public Map<String, Object> test1() {
        Map<String, Object> map = new HashMap<>();
        map.put("path", "test1");
        map.put("data", "测试接口1 — 仅需登录");
        map.put("currentUser", getCurrentUsername());
        return map;
    }

    /**
     * 测试接口2 — 需登录
     */
    @GetMapping("/test2")
    public Map<String, Object> test2() {
        Map<String, Object> map = new HashMap<>();
        map.put("path", "test2");
        map.put("data", "测试接口2 — 仅需登录");
        map.put("currentUser", getCurrentUsername());
        return map;
    }

    /**
     * 测试接口3 — 需登录
     */
    @GetMapping("/test3")
    public Map<String, Object> test3() {
        Map<String, Object> map = new HashMap<>();
        map.put("path", "test3");
        map.put("data", "测试接口3 — 仅需登录");
        map.put("currentUser", getCurrentUsername());
        return map;
    }

    /**
     * 测试接口4 — 需登录
     */
    @GetMapping("/test4")
    public Map<String, Object> test4() {
        Map<String, Object> map = new HashMap<>();
        map.put("path", "test4");
        map.put("data", "测试接口4 — 仅需登录");
        map.put("currentUser", getCurrentUsername());
        return map;
    }

    private String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : "anonymous";
    }
}
