package com.github.axinger.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 登录与授权确认页面控制器
 *
 * <p>在 OAuth2 授权码流程中涉及两个关键页面：
 * <ol>
 *   <li><b>登录页（/login）</b>：用户输入用户名密码进行身份认证（Authentication）。
 *       由 Spring Security 的表单登录机制处理，认证成功后生成 Session。</li>
 *   <li><b>授权确认页（/oauth2/consent）</b>：用户确认授予客户端哪些权限（Authorization）。
 *       展示客户端请求的 scope 列表，用户勾选后提交。此页面体现了 OAuth2 的核心思想：
 *       <b>用户授权 ≠ 用户认证</b>，认证是证明"你是谁"，授权是是同意"你能做什么"。</li>
 * </ol>
 *
 * <h3>登录页流程</h3>
 * <pre>
 * 用户访问 /oauth2/authorize → 未认证 → 重定向到 /login
 *     → 用户输入 admin/123456 → POST /login → 认证成功
 *     → 重定向回 /oauth2/authorize（携带原请求参数）
 *     → 已认证 → 进入授权确认页 /oauth2/consent
 * </pre>
 *
 * <h3>授权确认页流程</h3>
 * <pre>
 * /oauth2/consent 接收参数：
 *   - client_id: 请求授权的客户端ID
 *   - state: 防CSRF的随机状态值
 *   - scopes: 请求的权限范围列表
 *
 * 用户点击"同意授权" → POST /oauth2/consent（携带勾选的 scope）
 *     → 授权服务器生成 code → 重定向回客户端 redirect_uri
 *
 * 用户点击"拒绝" → POST /oauth2/consent（不携带 scope）
 *     → 重定向回客户端，携带 error=access_denied
 * </pre>
 */
@Controller
public class LoginController {

    /**
     * 登录页面
     * <p>渲染 Thymeleaf 模板 login.html，提供用户名密码输入表单。
     * 表单提交到 {@code POST /login}（由 Spring Security 自动处理）。
     */
    @GetMapping("/login")
    public String login() {
        return "login";
    }

    /**
     * 自定义授权确认页面（GET 请求，展示 scope 列表供用户确认）
     * <p>此页面替代 Spring Authorization Server 默认的 consent 页面。
     * 通过 {@link com.github.axinger.config.AuthorizationConfig#CUSTOM_CONSENT_PAGE_URI} 配置。
     * <p>注意：路径为 {@code /consent} 而非 {@code /oauth2/consent}，
     * 避免与 Spring Authorization Server 过滤器链冲突（/oauth2/* 由 AS 过滤器链处理）。
     */
    @GetMapping("/consent")
    public String consent(@RequestParam String client_id,
                          @RequestParam String state,
                          @RequestParam List<String> scope,
                          Model model) {
        model.addAttribute("clientId", client_id);
        model.addAttribute("scopes", scope);
        model.addAttribute("state", state);
        return "consent";
    }

}
