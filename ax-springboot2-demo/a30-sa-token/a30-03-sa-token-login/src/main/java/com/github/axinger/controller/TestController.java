package com.github.axinger.controller;

import cn.dev33.satoken.stp.StpUtil;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 测试专用 Controller
 *
 * <p>使用 @Controller 而非 @RestController，
 * 这样返回 "redirect:/xxx" 才能被 Spring MVC 识别为重定向指令。</p>
 *
 * <p>浏览器访问测试：http://localhost:13003</p>
 * <p>首次访问时，由于处于未登录状态，会被强制进入登录页面</p>
 */
@Controller
public class TestController {

    /**
     * 首页 - 重定向到仪表盘工作区域
     *
     * <p>未登录用户访问首页时，会先被拦截到登录页，
     * 登录成功后自动跳转到仪表盘页面。</p>
     */
    @RequestMapping({"/", "/index"})
    public String index() {
        return "redirect:/dashboard";
    }

    /**
     * 另一个需要登录才能访问的页面（返回纯文本，需加 @ResponseBody）
     */
    @RequestMapping("/info")
    @ResponseBody
    public String info() {
        return "这是系统信息页面，当前登录账号：" + StpUtil.getLoginId();
    }
}
