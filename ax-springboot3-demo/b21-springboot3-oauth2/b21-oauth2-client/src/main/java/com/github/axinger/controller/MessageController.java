package com.github.axinger.controller;

import com.github.axinger.service.ResourceServerClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 消息管理控制器 — 通过 Access Token 调用资源服务器 API 的完整演示
 *
 * <p>本控制器是 OAuth2 客户端核心价值的体现：用户登录后，客户端使用获取到的 Access Token
 * 代表用户去调用资源服务器的受保护 API，实现"用户授权第三方应用访问其资源"的 OAuth2 核心场景。
 *
 * <h3>调用链路</h3>
 * <pre>
 * 用户访问 /messages
 *     → MessageController 调用 ResourceServerClient.getMessages()
 *     → ResourceServerClient 从 SecurityContext 获取 Access Token
 *     → 发送 HTTP 请求到资源服务器: GET /api/messages + Bearer Token
 *     → 资源服务器验证 JWT 签名和 scope 权限
 *     → 返回消息列表 JSON
 *     → 客户端渲染为 HTML 页面展示给用户
 * </pre>
 */
@Controller
@RequiredArgsConstructor
public class MessageController {

    private final ResourceServerClient resourceServerClient;

    /**
     * 消息列表页面 — GET /messages
     * <p>调用资源服务器的 {@code GET /api/messages}，需要 {@code message.read} scope。
     */
    @GetMapping("/messages")
    public String messages(Model model) {
        try {
            // 使用 Access Token 调用资源服务器 API
            List<Map<String, Object>> messages = resourceServerClient.getMessages();
            model.addAttribute("messages", messages);
        } catch (Exception e) {
            model.addAttribute("error", "获取消息失败: " + e.getMessage());
        }
        return "messages";
    }

    /**
     * 创建消息 — POST /messages
     * <p>调用资源服务器的 {@code POST /api/messages}，需要 {@code message.write} scope。
     */
    @PostMapping("/messages")
    public String createMessage(@RequestParam String title,
                                @RequestParam String content,
                                @RequestParam(required = false, defaultValue = "NORMAL") String messageType) {
        Map<String, Object> message = new HashMap<>();
        message.put("title", title);
        message.put("content", content);
        message.put("messageType", messageType);
        message.put("status", "PUBLISHED");
        message.put("authorId", 1);
        // 使用 Access Token 调用资源服务器创建消息
        resourceServerClient.createMessage(message);
        return "redirect:/messages";
    }
}
