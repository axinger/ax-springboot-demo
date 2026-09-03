package com.github.axinger.controller;

import cn.dev33.satoken.stp.StpUtil;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 页面控制器 - 返回 Thymeleaf 模板页面
 *
 * <p>拦截原理：Sa-Token-Quick-Login 插件会自动注册一个全局 Filter 拦截器，
 * 当 sa.auth=true 时，所有请求都会被拦截。
 * 未登录用户会被强制重定向到登录页，登录成功后自动跳转回原页面。
 *
 * <p>无需编写任何自定义拦截代码，零代码注入登录功能！
 */
@Controller
public class PageController {

    /**
     * 仪表盘页面 - 登录后才能访问
     * 访问地址: http://localhost:13003/dashboard
     */
    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        // 获取当前登录账号 ID，传递给模板
        model.addAttribute("loginId", StpUtil.getLoginId());
        return "dashboard";
    }

    /**
     * 个人中心页面 - 登录后才能访问
     * 访问地址: http://localhost:13003/profile
     */
    @GetMapping("/profile")
    public String profile(Model model) {
        // 获取当前登录账号 ID，传递给模板
        model.addAttribute("loginId", StpUtil.getLoginId());
        return "profile";
    }

    /**
     * 退出登录
     *
     * <p>Sa-Token-Quick-Login 插件只提供登录页(/sso/login)，不提供退出接口，
     * 需要自行调用 StpUtil.logout() 清理登录状态，然后重定向到登录页。
     *
     * <p>访问地址: http://localhost:13003/logout
     */
    @RequestMapping("/logout")
    public String logout() {
        StpUtil.logout();
        return "redirect:/sso/login";
    }
}
