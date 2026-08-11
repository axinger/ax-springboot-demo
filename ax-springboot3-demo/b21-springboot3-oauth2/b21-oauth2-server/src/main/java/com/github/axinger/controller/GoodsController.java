package com.github.axinger.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 商品模块控制器
 *
 * <p>演示基于权限码（perms）的细粒度访问控制。
 * 使用 Spring Security 的 @PreAuthorize 注解进行权限校验。
 *
 * <h3>权限要求</h3>
 * <ul>
 *   <li>goods/get — 需 goods:get 权限（GOODS_VIEWER + GOODS_ADMIN）</li>
 *   <li>goods/add — 需 goods:add 权限（仅 GOODS_ADMIN）</li>
 *   <li>goods/del — 需 goods:del 权限（仅 GOODS_ADMIN）</li>
 *   <li>goods/update — 需 goods:update 权限（仅 GOODS_ADMIN）</li>
 *   <li>goods/report — 需 goods:report 权限（GOODS_ADMIN + 跨模块）</li>
 * </ul>
 *
 * <p>超管角色（SUPER_ADMIN、ROOT）拥有全部权限，自动放行。
 */
@RestController
@RequestMapping("/goods")
public class GoodsController {

    private static final String NAME = "goods";

    /**
     * 查看商品 — 需 goods:get 权限
     * <p>✅ jim(SUPER_ADMIN) lucy(GOODS_ADMIN) jack(GOODS_VIEWER) bob(双查看者) charlie(商品查看)
     * <p>❌ tom(ORDER_ADMIN) alice(ORDER_VIEWER) dave(ACCOUNT_ADMIN) eric(ACCOUNT)
     */
    @PreAuthorize("hasAuthority('goods:get')")
    @GetMapping("/get")
    public Map<String, String> get() {
        Map<String, String> map = new HashMap<>();
        map.put("name", NAME);
        map.put("path", "get");
        map.put("data", "商品列表：iPhone 15、MacBook Pro、AirPods Pro");
        return map;
    }

    /**
     * 添加商品 — 需 goods:add 权限
     * <p>✅ jim(SUPER_ADMIN) lucy(GOODS_ADMIN)
     * <p>❌ 其他全部
     */
    @PreAuthorize("hasAuthority('goods:add')")
    @GetMapping("/add")
    public Map<String, String> add() {
        Map<String, String> map = new HashMap<>();
        map.put("name", NAME);
        map.put("path", "add");
        map.put("data", "商品添加成功");
        return map;
    }

    /**
     * 删除商品 — 需 goods:del 权限
     * <p>✅ jim(SUPER_ADMIN) lucy(GOODS_ADMIN)
     * <p>❌ 其他全部
     */
    @PreAuthorize("hasAuthority('goods:del')")
    @GetMapping("/del")
    public Map<String, String> del() {
        Map<String, String> map = new HashMap<>();
        map.put("name", NAME);
        map.put("path", "del");
        map.put("data", "商品删除成功");
        return map;
    }

    /**
     * 修改商品 — 需 goods:update 权限
     * <p>✅ jim(SUPER_ADMIN) lucy(GOODS_ADMIN)
     * <p>❌ 其他全部
     */
    @PreAuthorize("hasAuthority('goods:update')")
    @GetMapping("/update")
    public Map<String, String> update() {
        Map<String, String> map = new HashMap<>();
        map.put("name", NAME);
        map.put("path", "update");
        map.put("data", "商品修改成功");
        return map;
    }

    /**
     * 商品报表 — 跨模块共享接口
     * <p>业务场景：订单组长需要看商品流转数据，但不能操作商品
     * <p>✅ jim(SUPER_ADMIN) lucy(GOODS_ADMIN) tom(有goods:report万能钥匙) admin(ROOT超管)
     * <p>❌ jack(商品VIEWER但无权限码) alice bob charlie dave eric
     */
    @PreAuthorize("hasAuthority('goods:report')")
    @GetMapping("/report")
    public Map<String, Object> report() {
        Map<String, Object> map = new HashMap<>();
        map.put("name", NAME);
        map.put("path", "report");
        map.put("data", "商品销售报表：今日出库 120 件，入库 80 件，库存 350 件");
        return map;
    }
}
