package com.github.axinger.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 管理模块控制器（账号管理）
 *
 * <p>演示基于角色级权限的访问控制。
 * 管理模块仅 ACCOUNT_ADMIN 角色可访问。
 */
@RestController
@RequestMapping("/admin")
public class AdminController {

    private static final String NAME = "admin";

    /**
     * 查看管理员 — 需 admin:get 权限
     * <p>✅ jim(SUPER_ADMIN) dave(ACCOUNT_ADMIN)
     * <p>❌ 其他全部
     */
    @PreAuthorize("hasAuthority('admin:get')")
    @GetMapping("/get")
    public Map<String, String> get() {
        Map<String, String> map = new HashMap<>();
        map.put("name", NAME);
        map.put("path", "get");
        map.put("data", "管理员列表：jim(超管) dave(账号管理员)");
        return map;
    }

    /**
     * 添加管理员 — 需 admin:add 权限
     * <p>✅ jim(SUPER_ADMIN) dave(ACCOUNT_ADMIN)
     * <p>❌ 其他全部
     */
    @PreAuthorize("hasAuthority('admin:add')")
    @GetMapping("/add")
    public Map<String, String> add() {
        Map<String, String> map = new HashMap<>();
        map.put("name", NAME);
        map.put("path", "add");
        map.put("data", "管理员添加成功");
        return map;
    }

    /**
     * 删除管理员 — 需 admin:del 权限
     * <p>✅ jim(SUPER_ADMIN) dave(ACCOUNT_ADMIN)
     * <p>❌ 其他全部
     */
    @PreAuthorize("hasAuthority('admin:del')")
    @GetMapping("/del")
    public Map<String, String> del() {
        Map<String, String> map = new HashMap<>();
        map.put("name", NAME);
        map.put("path", "del");
        map.put("data", "管理员删除成功");
        return map;
    }

    /**
     * 修改管理员 — 需 admin:update 权限
     * <p>✅ jim(SUPER_ADMIN) dave(ACCOUNT_ADMIN)
     * <p>❌ 其他全部
     */
    @PreAuthorize("hasAuthority('admin:update')")
    @GetMapping("/update")
    public Map<String, String> update() {
        Map<String, String> map = new HashMap<>();
        map.put("name", NAME);
        map.put("path", "update");
        map.put("data", "管理员修改成功");
        return map;
    }
}
