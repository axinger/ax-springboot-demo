package com.github.axinger.controller;

// 权限/角色校验已移到拦截器由 api-path-list 配置驱动，注解不再使用
// import cn.dev33.satoken.annotation.SaCheckPermission;
// import cn.dev33.satoken.annotation.SaCheckRole;
import com.axing.common.response.dto.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;


@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrdersController {

    String name = "orders";

    // 由拦截器 api-path-list 配置驱动（orders:get 权限）
    @RequestMapping("/get")
    public Result<?> get() {
        Map<String, String> map = new HashMap<>();
        map.put("name", name);
        map.put("path", "get");
        return Result.success(map);
    }

    // 由拦截器 api-path-list 配置驱动（orders:add 权限）
    @RequestMapping("/add")
    public Result<?> add() {
        Map<String, String> map = new HashMap<>();
        map.put("name", name);
        map.put("path", "add");
        return Result.success(map);
    }

    @RequestMapping("/del")
    public Result<?> del() {
        Map<String, String> map = new HashMap<>();
        map.put("name", name);
        map.put("path", "del");
        return Result.success(map);
    }

    // 由拦截器 api-path-list 配置驱动（ORDERS-LEADER 角色）
    @RequestMapping("/update")
    public Result<?> update() {
        Map<String, String> map = new HashMap<>();
        map.put("name", name);
        map.put("path", "update");
        return Result.success(map);
    }

    /**
     * 订单报表 — 跨模块共享接口
     * 业务场景：商品管理员需要看订单趋势，但不能操作订单
     * 鉴权：拦截器 api-path-list 通过 permission goods:report 授权（万能钥匙）
     */
    @RequestMapping("/report")
    public Result<?> report() {
        Map<String, Object> map = new HashMap<>();
        map.put("name", name);
        map.put("path", "report");
        map.put("data", "订单报表：今日新增 45 笔，成交 38 笔，退单 2 笔，GMV ¥12,680");
        return Result.success(map);
    }
}
