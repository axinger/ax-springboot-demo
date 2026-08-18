package com.github.axinger.controller;

import com.github.axinger.service.ResourceServerClient;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Map;

/**
 * 用户信息控制器 — 展示 OAuth2 登录用户的信息
 *
 * <p>本控制器演示了两种获取用户信息的方式：
 * <ol>
 *   <li><b>从客户端 SecurityContext 获取</b>：通过 {@code @AuthenticationPrincipal OAuth2User} 注入，
 *       这是 Spring Security OAuth2 Client 在授权码流程成功后自动解析的 ID Token 中的用户属性</li>
 *   <li><b>通过 Access Token 调用资源服务器获取</b>：使用 {@link ResourceServerClient} 携带 Token
 *       调用 {@code /api/user/info}，展示 Token 的实际使用</li>
 * </ol>
 *
 * <h3>两种方式的区别</h3>
 * <ul>
 *   <li>OAuth2User 属性：来自 ID Token，是客户端本地解析的，无需网络调用</li>
 *   <li>资源服务器返回：通过 Access Token 远程获取，需要网络调用，可获取更丰富的用户信息</li>
 * </ul>
 */
@Controller
@RequiredArgsConstructor
public class UserController {

    private final ResourceServerClient resourceServerClient;

    /**
     * 用户信息页面
     * @param oauth2User 当前 OAuth2 登录用户（从 ID Token 解析）
     * @param authentication OAuth2 认证令牌（包含客户端注册ID等信息）
     */
    @GetMapping("/user")
    public String user(Model model,
                       @AuthenticationPrincipal OAuth2User oauth2User,
                       OAuth2AuthenticationToken authentication) {
        if (oauth2User != null) {
            // oauth2User.getAttributes() 包含 ID Token 中的 claims（如 sub, name, email 等）
            model.addAttribute("oauth2User", oauth2User.getAttributes());
            // 客户端注册ID，如 "messaging-client-oidc"
            model.addAttribute("clientName", authentication.getAuthorizedClientRegistrationId());
        }

        // 通过 Access Token 调用资源服务器获取用户信息（演示 Token 的实际使用）
        try {
            Map<String, Object> userInfo = resourceServerClient.getUserInfo();
            model.addAttribute("resourceUserInfo", userInfo);
        } catch (Exception e) {
            model.addAttribute("resourceError", "无法从资源服务器获取用户信息: " + e.getMessage());
        }

        return "user";
    }
}
