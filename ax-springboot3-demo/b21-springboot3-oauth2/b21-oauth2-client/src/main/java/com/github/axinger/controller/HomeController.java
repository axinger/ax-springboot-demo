package com.github.axinger.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;

/**
 * 首页控制器 — OAuth2 客户端的入口页面
 *
 * <p>首页展示系统介绍和登录入口。Principal 由 Spring Security 注入：
 * <ul>
 *   <li>未登录时 principal 为 null，显示"OAuth2 登录"按钮</li>
 *   <li>登录后 principal 为 OAuth2AuthenticationToken，显示用户名和功能入口</li>
 * </ul>
 *
 * <p>点击登录按钮链接到 {@code /oauth2/authorization/messaging-client-oidc}，
 * 这是 Spring Security OAuth2 Client 的标准端点，用于触发授权码流程。
 */
@Controller
public class HomeController {

    /**
     * 首页 — 展示登录状态和导航入口
     * @param principal 当前认证用户（OAuth2 登录后为 OAuth2AuthenticationToken）
     */
    @GetMapping({"/", "/index"})
    public String index(Model model, Principal principal) {
        // 判断是否已认证（OAuth2 登录）
        model.addAttribute("loggedIn", principal != null);
        if (principal != null) {
            // principal.getName() 返回用户名（从 OAuth2 的 sub claim 获取）
            model.addAttribute("username", principal.getName());
        }
        return "index";
    }
}
