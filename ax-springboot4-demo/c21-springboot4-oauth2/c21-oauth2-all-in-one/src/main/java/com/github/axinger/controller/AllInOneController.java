package com.github.axinger.controller;

import com.github.axinger.entity.SysMessage;
import com.github.axinger.service.SysMessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.security.Principal;
import java.util.List;

/**
 * All-in-One 单体应用 Web UI 控制器
 *
 * <p>单体模式下，授权服务器和资源服务器合并部署在同一个进程（端口 9003）。
 * 用户通过表单登录（而非跨服务 OAuth2 流程）直接认证，然后访问受保护的资源。
 *
 * <h3>单体模式 vs 微服务模式的区别</h3>
 * <pre>
 * 微服务模式（3个进程）                     单体模式（1个进程）
 * ─────────────────────                  ─────────────────────
 * 1. 用户到授权服务器登录                    1. 用户在 allinone 登录
 * 2. 授权服务器签发 JWT                     2. 授权服务器签发 JWT（同一进程）
 * 3. 客户端用 JWT 跨服务调用资源服务器          3. 直接调用本地 Service（无需 HTTP + Token）
 *
 * 优点：完整体验 OAuth2 流程                 优点：部署简单，适合开发测试
 * 缺点：需要启动多个服务                     缺点：无法演示跨服务 Token 传递
 * </pre>
 *
 * <p>单体模式通过 {@code spring.profiles.active=allinone} 激活，
 * 此时 {@code @Profile("!allinone")} 的 ResourceServerConfig 不会加载，
 * 统一由授权服务器的 defaultSecurityFilterChain 处理认证。
 */
@Controller
@RequiredArgsConstructor
public class AllInOneController {

    private final SysMessageService messageService;

    /**
     * 首页 — 展示登录状态
     * @param principal 表单登录后的用户（UsernamePasswordAuthenticationToken）
     */
    @GetMapping({"/", "/index"})
    public String index(Model model, Principal principal) {
        model.addAttribute("loggedIn", principal != null);
        if (principal != null) {
            model.addAttribute("username", principal.getName());
        }
        return "index";
    }

    /**
     * 消息列表页面
     * <p>单体模式下直接调用本地 Service，无需通过 HTTP + Token 调用远程资源服务器。
     */
    @GetMapping("/messages")
    public String messages(Model model) {
        List<SysMessage> messages = messageService.list();
        model.addAttribute("messages", messages);
        return "messages";
    }

    /**
     * 创建消息
     */
    @PostMapping("/messages")
    public String createMessage(
            @RequestParam String title,
            @RequestParam String content,
            @RequestParam(required = false, defaultValue = "NORMAL") String messageType,
            Principal principal) {
        SysMessage message = new SysMessage();
        message.setTitle(title);
        message.setContent(content);
        message.setMessageType(messageType);
        message.setStatus("PUBLISHED");
        message.setAuthorId(1L);
        messageService.save(message);
        return "redirect:/messages";
    }
}
