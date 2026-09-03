package com.github.axinger;

import cn.dev33.satoken.quick.SaQuickManager;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Sa-Token-Quick-Login 快速登录认证示例
 *
 * <p>Sa-Token-Quick-Login 可以为一个系统快速的、零代码注入一个登录页面。
 * 只需要引入一个依赖便可为系统注入登录功能，快速、简单、零代码！</p>
 *
 * <p>默认账号：sa / 123456</p>
 *
 * <p>测试访问：http://localhost:8081</p>
 */
@SpringBootApplication
public class A3003SaTokenLoginApplication {

    public static void main(String[] args) {
        SpringApplication.run(A3003SaTokenLoginApplication.class, args);

        System.out.println("\n------ Sa-Token-Quick-Login 启动成功 ------");
        System.out.println("登录账号: " + SaQuickManager.getConfig().getName());
        System.out.println("登录密码: " + SaQuickManager.getConfig().getPwd());
        System.out.println("访问地址: http://localhost:8081");
        System.out.println("-------------------------------------------");
    }
}
