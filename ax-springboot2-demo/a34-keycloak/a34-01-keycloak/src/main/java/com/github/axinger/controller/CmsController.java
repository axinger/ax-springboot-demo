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
 * App1：商品管理系统 (Goods) - 参照 sa-token RBAC 模型
 *
 * 角色权限对照（与 a3001-sa-token-demo 一致）：
 *   SUPER_ADMIN / ROOT  → 全部放行
 *   GOODS_ADMIN         → 商品增删改查 + 报表
 *   GOODS_VIEWER        → 商品只读
 *   ACCOUNT             → 仅登录无权限
 *
 * 用户示例：
 *   jim(超管)  lucy(商品管理员)  jack(商品查看者)  tom(无商品角色)  eric(基础账号)
 */
@RestController
@RequestMapping("/goods")
@Slf4j
public class CmsController {

    /** 公开接口：无需登录 */
    @GetMapping("/public/list")
    public Map<String, Object> publicList() {
        Map<String, Object> result = new HashMap<>();
        result.put("app", "商品管理系统 (App1)");
        result.put("access", "公开访问");
        result.put("goods", List.of(
                Map.of("id", "G001", "name", "无线蓝牙耳机", "price", 299.00, "stock", 156),
                Map.of("id", "G002", "name", "机械键盘", "price", 459.00, "stock", 89)
        ));
        return result;
    }

    /** 查看商品：GOODS_VIEWER + GOODS_ADMIN + 超管 */
    @GetMapping("/get")
    public Map<String, Object> getGoods(Principal principal) {
        Map<String, Object> result = buildUserInfo(principal);
        if (result == null) return Map.of("error", "未登录", "code", 401);

        Set<String> roles = getRoles(principal);
        if (hasGoodsRead(roles)) {
            result.put("data", List.of(
                    Map.of("id", "G001", "name", "无线蓝牙耳机", "price", 299.00, "stock", 156),
                    Map.of("id", "G002", "name", "机械键盘", "price", 459.00, "stock", 89),
                    Map.of("id", "G003", "name", "4K显示器", "price", 1899.00, "stock", 23)
            ));
            result.put("permission", "goods:get");
        } else {
            result.put("error", "无权限（需要 GOODS_VIEWER 或 GOODS_ADMIN 角色）");
            result.put("code", 403);
        }
        return result;
    }

    /** 添加商品：仅 GOODS_ADMIN + 超管 */
    @GetMapping("/add")
    public Map<String, Object> addGoods(Principal principal) {
        Map<String, Object> result = buildUserInfo(principal);
        if (result == null) return Map.of("error", "未登录", "code", 401);

        Set<String> roles = getRoles(principal);
        if (hasGoodsAdmin(roles)) {
            result.put("message", "商品添加成功");
            result.put("permission", "goods:add");
            result.put("newGood", Map.of("id", "G004", "name", "新增商品", "price", 199.00));
        } else {
            result.put("error", "无权限（需要 GOODS_ADMIN 角色）");
            result.put("code", 403);
        }
        return result;
    }

    /** 删除商品：仅 GOODS_ADMIN + 超管 */
    @GetMapping("/del")
    public Map<String, Object> delGoods(Principal principal) {
        Map<String, Object> result = buildUserInfo(principal);
        if (result == null) return Map.of("error", "未登录", "code", 401);

        Set<String> roles = getRoles(principal);
        if (hasGoodsAdmin(roles)) {
            result.put("message", "商品 G001 已删除");
            result.put("permission", "goods:del");
        } else {
            result.put("error", "无权限（需要 GOODS_ADMIN 角色）");
            result.put("code", 403);
        }
        return result;
    }

    /** 修改商品：仅 GOODS_ADMIN + 超管 */
    @GetMapping("/update")
    public Map<String, Object> updateGoods(Principal principal) {
        Map<String, Object> result = buildUserInfo(principal);
        if (result == null) return Map.of("error", "未登录", "code", 401);

        Set<String> roles = getRoles(principal);
        if (hasGoodsAdmin(roles)) {
            result.put("message", "商品价格已更新");
            result.put("permission", "goods:update");
            result.put("updatedGood", Map.of("id", "G001", "name", "无线蓝牙耳机", "newPrice", 279.00));
        } else {
            result.put("error", "无权限（需要 GOODS_ADMIN 角色）");
            result.put("code", 403);
        }
        return result;
    }

    /** 商品报表：仅 GOODS_ADMIN + 超管（跨模块：订单组长也可看）*/
    @GetMapping("/report")
    public Map<String, Object> goodsReport(Principal principal) {
        Map<String, Object> result = buildUserInfo(principal);
        if (result == null) return Map.of("error", "未登录", "code", 401);

        Set<String> roles = getRoles(principal);
        // 商品报表：GOODS_ADMIN 或 ORDER_ADMIN（跨模块权限）或超管
        if (hasGoodsAdmin(roles) || roles.contains("ORDER_ADMIN") || isSuperAdmin(roles)) {
            result.put("report", "商品报表");
            result.put("stats", Map.of(
                    "totalGoods", 128,
                    "totalValue", 56800.00,
                    "lowStock", 12,
                    "topSeller", "无线蓝牙耳机"
            ));
            result.put("permission", "goods:report");
        } else {
            result.put("error", "无权限（需要 GOODS_ADMIN 或 ORDER_ADMIN 角色）");
            result.put("code", 403);
        }
        return result;
    }

    // ======================== 工具方法 ========================

    private boolean isSuperAdmin(Set<String> roles) {
        return roles.contains("SUPER_ADMIN") || roles.contains("ROOT");
    }

    private boolean hasGoodsRead(Set<String> roles) {
        return isSuperAdmin(roles) || roles.contains("GOODS_ADMIN") || roles.contains("GOODS_VIEWER");
    }

    private boolean hasGoodsAdmin(Set<String> roles) {
        return isSuperAdmin(roles) || roles.contains("GOODS_ADMIN");
    }

    private Map<String, Object> buildUserInfo(Principal principal) {
        if (!(principal instanceof KeycloakPrincipal)) return null;
        AccessToken accessToken = ((KeycloakPrincipal<?>) principal).getKeycloakSecurityContext().getToken();
        String username = accessToken.getPreferredUsername();
        Set<String> roles = accessToken.getRealmAccess().getRoles();

        Map<String, Object> result = new HashMap<>();
        result.put("app", "商品管理系统 (App1)");
        result.put("username", username);
        result.put("roles", roles.stream().filter(r ->
            r.startsWith("GOODS_") || r.equals("SUPER_ADMIN") || r.equals("ROOT")).toList());
        return result;
    }

    private Set<String> getRoles(Principal principal) {
        if (!(principal instanceof KeycloakPrincipal)) return Set.of();
        return ((KeycloakPrincipal<?>) principal).getKeycloakSecurityContext()
                .getToken().getRealmAccess().getRoles();
    }
}
