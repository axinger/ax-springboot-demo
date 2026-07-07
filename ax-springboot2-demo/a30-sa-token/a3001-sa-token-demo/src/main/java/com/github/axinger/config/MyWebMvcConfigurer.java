package com.github.axinger.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import com.github.axinger.model.entity.PathEntity;
import com.github.axinger.model.entity.PermissionOrRoleEntity;
import com.github.axinger.model.properties.AuthConfigProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.PathMatcher;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.util.UrlPathHelper;

@RequiredArgsConstructor
@Configuration
public class MyWebMvcConfigurer implements WebMvcConfigurer {


    private final AuthConfigProperties authConfigProperties;


    private final PathMatcher pathMatcher = new AntPathMatcher();
    private final UrlPathHelper urlPathHelper = new UrlPathHelper();

    /// 拦截url
    private String[] getMatch() {

        return new String[]{
                "/test/**",
                "/orders/**",
        };
    }

    /// 不拦截url
    private String[] getNotMatch() {
        return new String[]{
                "/auth/**",
                "/test/test2",
        };
    }

    // 注册 Sa-Token 的拦截器
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 注册路由拦截器，自定义认证规则
        registry.addInterceptor(new SaInterceptor(auth -> {


                    /// 登录校验 -- 拦截所有路由，并排除 notMatch 用于开放登录
                    SaRouter.match(authConfigProperties.getMatchPathList())
                            .notMatch(authConfigProperties.getNotMatchPathList())
                            .check(r -> {
                                StpUtil.checkLogin();
                            });

                    // 连缀写法
                    // SaRouter.match("/**").check(r -> System.out.println("开始拦截 = "+r.isHit));


//                    // 登录校验 -- 拦截所有路由，并排除/user/doLogin 用于开放登录
//                    SaRouter.match("/**", "/user/doLogin", r -> StpUtil.checkLogin());
//
//                    // 角色校验 -- 拦截以 admin 开头的路由，必须具备 admin 角色或者 super-admin 角色才可以通过认证
//                    SaRouter.match("/admin/**", r -> StpUtil.checkRoleOr("admin", "super-admin"));
//
//                    // 权限校验 -- 不同模块校验不同权限
//                    // SaRouter.match("/user/**", r -> StpUtil.checkPermission("user"));
//                    SaRouter.match("/user/**", r -> StpUtil.checkPermission("user.add"))
//                            .check(r -> System.out.println("user是否命中 = " + r.isHit));
//                    SaRouter.match("/admin/**", r -> StpUtil.checkPermission("admin"));
//                    SaRouter.match("/goods/**", r -> StpUtil.checkPermission("goods"));
//                    SaRouter.match("/orders/**", r -> StpUtil.checkPermission("orders"));
//                    SaRouter.match("/notice/**", r -> StpUtil.checkPermission("notice"));
//                    SaRouter.match("/comment/**", r -> StpUtil.checkPermission("comment"));


                    // 接口权限/角色校验（由配置的 api-path-list 驱动，替代 Controller 上的注解）
                    // 规则：admin 角色为超级管理员，直接放行所有接口；其余用户按权限+角色校验
                    for (PathEntity pathEntity : authConfigProperties.getApiPathList()) {

                        SaRouter.match(pathEntity.getPath(), r -> {
                            // admin 超级管理员直接放行
                            if (StpUtil.hasRole("admin")) {
                                return;
                            }
                            // 非 admin：校验权限（OR 模式）
                            String[] permissions = pathEntity.getPermission().stream()
                                    .map(PermissionOrRoleEntity::getCode).toArray(String[]::new);
                            if (permissions.length > 0) {
                                StpUtil.checkPermissionOr(permissions);
                            }
                            // 非 admin：校验角色（OR 模式）
                            String[] roles = pathEntity.getRole().stream()
                                    .map(PermissionOrRoleEntity::getCode).toArray(String[]::new);
                            if (roles.length > 0) {
                                StpUtil.checkRoleOr(roles);
                            }
                        });
                    }

                }))
                .addPathPatterns("/**")
                .excludePathPatterns(authConfigProperties.getIgnorePathList());
    }

}
