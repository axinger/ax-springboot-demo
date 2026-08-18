package com.github.axinger.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 订单模块控制器
 *
 * <p>演示基于权限码（perms）的细粒度访问控制。
 *
 * <h3>权限要求</h3>
 * <ul>
 *   <li>orders/get — 需 orders:get 权限（ORDER_VIEWER + ORDER_ADMIN）</li>
 *   <li>orders/add — 需 orders:add 权限（仅 ORDER_ADMIN）</li>
 *   <li>orders/del — 需 orders:del 权限（仅 ORDER_ADMIN）</li>
 *   <li>orders/update — 需 orders:update 权限（仅 ORDER_ADMIN）</li>
 *   <li>orders/report — 需 orders:report 权限（ORDER_ADMIN + 跨模块）</li>
 * </ul>
 */
@RestController
@RequestMapping("/orders")
public class OrdersController {

    private static final String NAME = "orders";

    /**
     * 查看订单 — 需 orders:get 权限
     * <p>✅ jim(SUPER_ADMIN) tom(ORDER_ADMIN) alice(ORDER_VIEWER) bob(双查看者) charlie(订单管理)
     * <p>❌ lucy(GOODS_ADMIN) jack(GOODS_VIEWER) dave(ACCOUNT_ADMIN) eric(ACCOUNT)
     */
    @PreAuthorize("hasAuthority('orders:get')")
    @GetMapping("/get")
    public Map<String, String> get() {
        Map<String, String> map = new HashMap<>();
        map.put("name", NAME);
        map.put("path", "get");
        map.put("data", "订单列表：#2024001、#2024002、#2024003");
        return map;
    }

    /**
     * 添加订单 — 需 orders:add 权限
     * <p>✅ jim(SUPER_ADMIN) tom(ORDER_ADMIN)
     * <p>❌ 其他全部
     */
    @PreAuthorize("hasAuthority('orders:add')")
    @GetMapping("/add")
    public Map<String, String> add() {
        Map<String, String> map = new HashMap<>();
        map.put("name", NAME);
        map.put("path", "add");
        map.put("data", "订单添加成功");
        return map;
    }

    /**
     * 删除订单 — 需 orders:del 权限
     * <p>✅ jim(SUPER_ADMIN) tom(ORDER_ADMIN)
     * <p>❌ 其他全部
     */
    @PreAuthorize("hasAuthority('orders:del')")
    @GetMapping("/del")
    public Map<String, String> del() {
        Map<String, String> map = new HashMap<>();
        map.put("name", NAME);
        map.put("path", "del");
        map.put("data", "订单删除成功");
        return map;
    }

    /**
     * 修改订单 — 需 orders:update 权限
     * <p>✅ jim(SUPER_ADMIN) tom(ORDER_ADMIN)
     * <p>❌ 其他全部
     */
    @PreAuthorize("hasAuthority('orders:update')")
    @GetMapping("/update")
    public Map<String, String> update() {
        Map<String, String> map = new HashMap<>();
        map.put("name", NAME);
        map.put("path", "update");
        map.put("data", "订单修改成功");
        return map;
    }

    /**
     * 订单报表 — 跨模块共享接口
     * <p>业务场景：商品管理员需要看订单趋势，但不能操作订单
     * <p>✅ jim(SUPER_ADMIN) tom(ORDER_ADMIN) lucy(有orders:report万能钥匙) admin(ROOT超管)
     * <p>❌ jack alice(订单VIEWER但无权限码) bob charlie dave eric
     */
    @PreAuthorize("hasAuthority('orders:report')")
    @GetMapping("/report")
    public Map<String, Object> report() {
        Map<String, Object> map = new HashMap<>();
        map.put("name", NAME);
        map.put("path", "report");
        map.put("data", "订单报表：今日新增 45 笔，成交 38 笔，退单 2 笔，GMV ¥12,680");
        return map;
    }
}
