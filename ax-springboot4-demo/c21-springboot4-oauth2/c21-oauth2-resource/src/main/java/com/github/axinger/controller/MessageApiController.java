package com.github.axinger.controller;

import com.github.axinger.entity.SysMessage;
import com.github.axinger.service.SysMessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 消息管理 REST API 控制器 — OAuth2 保护的核心业务接口
 *
 * <p>这是资源服务器对外暴露的受保护 API，所有端点都需要携带有效的 JWT Access Token 才能访问。
 * 权限控制通过 {@code @PreAuthorize} 注解实现，检查 JWT 令牌中的 scope 声明。
 *
 * <h3>Scope 与权限的映射关系</h3>
 * <p>授权服务器在 JWT 的 {@code scope} claim 中写入用户授权的 scope（如 {@code message.read}）。
 * Spring Security 自动将 scope 转换为 {@code SCOPE_} 前缀的 {@code GrantedAuthority}：
 * <pre>
 * JWT claim:  "scope": ["message.read", "message.write"]
 *             ↓ Spring Security 自动转换
 * Authority:  ["SCOPE_message.read", "SCOPE_message.write"]
 *             ↓ @PreAuthorize 检查
 * 注解:       hasAuthority('SCOPE_message.read')
 * </pre>
 *
 * <h3>调用示例</h3>
 * <pre>
 * GET /api/messages
 * Authorization: Bearer eyJhbGciOiJSUzI1NiJ9.xxxx
 *
 * 响应 200: [{"id":1,"title":"系统公告","content":"欢迎使用..."}]
 * 响应 401: Token 缺失或无效
 * 响应 403: Token 有效但缺少 SCOPE_message.read 权限
 * </pre>
 */
@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageApiController {

    private final SysMessageService messageService;

    /**
     * 获取消息列表
     * <p>需要 JWT 令牌中包含 {@code message.read} scope（即 {@code SCOPE_message.read} 权限）。
     */
    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_message.read')")
    public List<SysMessage> list() {
        return messageService.list();
    }

    /**
     * 获取单个消息
     * <p>需要 {@code SCOPE_message.read} 权限。
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_message.read')")
    public SysMessage getById(@PathVariable Long id) {
        return messageService.getById(id);
    }

    /**
     * 创建消息
     * <p>需要 {@code SCOPE_message.write} 权限。
     */
    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_message.write')")
    public boolean save(@RequestBody SysMessage message) {
        return messageService.save(message);
    }

    /**
     * 更新消息
     * <p>需要 {@code SCOPE_message.write} 权限。
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_message.write')")
    public boolean update(@PathVariable Long id, @RequestBody SysMessage message) {
        message.setId(id);
        return messageService.updateById(message);
    }

    /**
     * 删除消息
     * <p>需要 {@code SCOPE_message.write} 权限。
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_message.write')")
    public boolean delete(@PathVariable Long id) {
        return messageService.removeById(id);
    }
}
