package com.github.axinger.controller;

import lombok.extern.slf4j.Slf4j;
import org.keycloak.KeycloakPrincipal;
import org.keycloak.representations.AccessToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * App2：订单管理系统 (Order) - 参照 sa-token RBAC 模型
 *
 * 角色权限对照（与 a3001-sa-token-demo 一致）：
 *   SUPER_ADMIN / ROOT  → 全部放行
 *   ORDER_ADMIN         → 订单增删改查 + 报表
 *   ORDER_VIEWER        → 订单只读
 *   ACCOUNT             → 仅登录无权限
 *
 * 用户示例：
 *   jim(超管)  tom(订单管理员)  alice(订单查看者)  lucy(无订单角色)  eric(基础账号)
 */
@RestController
@RequestMapping("/orders")
@Slf4j
public class OrderController {

    /** 公开接口：无需登录 */
    @GetMapping("/public/info")
    public Map<String, Object> publicInfo() {
        Map<String, Object> result = new HashMap<>();
        result.put("app", "订单管理系统 (App2)");
        result.put("access", "公开访问");
        result.put("notice", "登录后可查看您的订单");
        return result;
    }

    /** 查看订单：ORDER_VIEWER + ORDER_ADMIN + 超管 */
    @GetMapping("/get")
    public Map<String, Object> getOrders(Principal principal) {
        Map<String, Object> result = buildUserInfo(principal);
        if (result == null) return Map.of("error", "未登录", "code", 401);

        Set<String> roles = getRoles(principal);
        if (hasOrderRead(roles)) {
            result.put("data", List.of(
                    Map.of("orderId", "ORD-20260811-001", "product", "无线蓝牙耳机", "status", "已发货", "amount", 299.00),
                    Map.of("orderId", "ORD-20260810-002", "product", "机械键盘", "status", "待发货", "amount", 459.00)
            ));
            result.put("permission", "orders:get");
        } else {
            result.put("error", "无权限（需要 ORDER_VIEWER 或 ORDER_ADMIN 角色）");
            result.put("code", 403);
        }
        return result;
    }

    /** 添加订单：仅 ORDER_ADMIN + 超管 */
    @GetMapping("/add")
    public Map<String, Object> addOrder(Principal principal) {
        Map<String, Object> result = buildUserInfo(principal);
        if (result == null) return Map.of("error", "未登录", "code", 401);

        Set<String> roles = getRoles(principal);
        if (hasOrderAdmin(roles)) {
            result.put("message", "订单创建成功");
            result.put("permission", "orders:add");
            result.put("newOrder", Map.of("orderId", "ORD-20260811-003", "product", "4K显示器", "status", "待支付", "amount", 1899.00));
        } else {
            result.put("error", "无权限（需要 ORDER_ADMIN 角色）");
            result.put("code", 403);
        }
        return result;
    }

    /** 删除订单：仅 ORDER_ADMIN + 超管 */
    @GetMapping("/del")
    public Map<String, Object> delOrder(Principal principal) {
        Map<String, Object> result = buildUserInfo(principal);
        if (result == null) return Map.of("error", "未登录", "code", 401);

        Set<String> roles = getRoles(principal);
        if (hasOrderAdmin(roles)) {
            result.put("message", "订单 ORD-20260811-001 已删除");
            result.put("permission", "orders:del");
        } else {
            result.put("error", "无权限（需要 ORDER_ADMIN 角色）");
            result.put("code", 403);
        }
        return result;
    }

    /** 修改订单：仅 ORDER_ADMIN + 超管 */
    @GetMapping("/update")
    public Map<String, Object> updateOrder(Principal principal) {
        Map<String, Object> result = buildUserInfo(principal);
        if (result == null) return Map.of("error", "未登录", "code", 401);

        Set<String> roles = getRoles(principal);
        if (hasOrderAdmin(roles)) {
            result.put("message", "订单状态已更新");
            result.put("permission", "orders:update");
            result.put("updatedOrder", Map.of("orderId", "ORD-20260810-002", "product", "机械键盘", "newStatus", "已发货"));
        } else {
            result.put("error", "无权限（需要 ORDER_ADMIN 角色）");
            result.put("code", 403);
        }
        return result;
    }

    /** 订单报表：仅 ORDER_ADMIN + 超管（跨模块：商品管理员也可看）*/
    @GetMapping("/report")
    public Map<String, Object> orderReport(Principal principal) {
        Map<String, Object> result = buildUserInfo(principal);
        if (result == null) return Map.of("error", "未登录", "code", 401);

        Set<String> roles = getRoles(principal);
        // 订单报表：ORDER_ADMIN 或 GOODS_ADMIN（跨模块权限）或超管
        if (hasOrderAdmin(roles) || roles.contains("GOODS_ADMIN") || isSuperAdmin(roles)) {
            result.put("report", "订单报表");
            result.put("stats", Map.of(
                    "totalOrders", 2568,
                    "pendingShipment", 42,
                    "pendingRefund", 8,
                    "todayRevenue", 35680.50
            ));
            result.put("permission", "orders:report");
        } else {
            result.put("error", "无权限（需要 ORDER_ADMIN 或 GOODS_ADMIN 角色）");
            result.put("code", 403);
        }
        return result;
    }

    // ======================== 工具方法 ========================

    private boolean isSuperAdmin(Set<String> roles) {
        return roles.contains("SUPER_ADMIN") || roles.contains("ROOT");
    }

    private boolean hasOrderRead(Set<String> roles) {
        return isSuperAdmin(roles) || roles.contains("ORDER_ADMIN") || roles.contains("ORDER_VIEWER");
    }

    private boolean hasOrderAdmin(Set<String> roles) {
        return isSuperAdmin(roles) || roles.contains("ORDER_ADMIN");
    }

    private Map<String, Object> buildUserInfo(Principal principal) {
        if (!(principal instanceof KeycloakPrincipal)) return null;
        AccessToken accessToken = ((KeycloakPrincipal<?>) principal).getKeycloakSecurityContext().getToken();
        String username = accessToken.getPreferredUsername();
        Set<String> roles = accessToken.getRealmAccess().getRoles();

        Map<String, Object> result = new HashMap<>();
        result.put("app", "订单管理系统 (App2)");
        result.put("username", username);
        result.put("roles", roles.stream().filter(r ->
            r.startsWith("ORDER_") || r.equals("SUPER_ADMIN") || r.equals("ROOT")).toList());
        return result;
    }

    private Set<String> getRoles(Principal principal) {
        if (!(principal instanceof KeycloakPrincipal)) return Set.of();
        return ((KeycloakPrincipal<?>) principal).getKeycloakSecurityContext()
                .getToken().getRealmAccess().getRoles();
    }
}
