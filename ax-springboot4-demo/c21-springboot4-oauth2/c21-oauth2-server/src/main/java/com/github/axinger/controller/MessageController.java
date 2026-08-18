package com.github.axinger.controller;

import com.github.axinger.entity.SysMessage;
import com.github.axinger.service.SysMessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 授权服务器内部消息管理控制器（演示用途）
 *
 * <p>此控制器部署在授权服务器内部（路径前缀 {@code /server/}），
 * 用于演示授权服务器也可以同时提供受保护的 REST API。
 *
 * <p>访问此接口需要用户已通过表单登录或 JWT 认证（由 defaultSecurityFilterChain 保护）。
 * 注意：这不是 OAuth2 资源服务器接口，而是授权服务器自身的内部管理接口。
 */
@RestController
@RequestMapping("/server/messages")
@RequiredArgsConstructor
public class MessageController {

    private final SysMessageService messageService;

    /** 获取消息列表 — 需要已认证 */
    @GetMapping
    public List<SysMessage> list() {
        return messageService.list();
    }

    /** 获取单个消息 — 需要已认证 */
    @GetMapping("/{id}")
    public SysMessage getById(@PathVariable Long id) {
        return messageService.getById(id);
    }

    /** 创建消息 — 需要已认证 */
    @PostMapping
    public boolean save(@RequestBody SysMessage message) {
        return messageService.save(message);
    }

    /** 更新消息 — 需要已认证 */
    @PutMapping("/{id}")
    public boolean update(@PathVariable Long id, @RequestBody SysMessage message) {
        message.setId(id);
        return messageService.updateById(message);
    }

    /** 删除消息 — 需要已认证 */
    @DeleteMapping("/{id}")
    public boolean delete(@PathVariable Long id) {
        return messageService.removeById(id);
    }
}
