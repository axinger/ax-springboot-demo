package com.github.axinger.config;

import com.github.axinger.config.satoken.MySaInterceptor;
import com.github.axinger.mapper.SysMenuMapper;
import com.github.axinger.model.properties.AuthConfigProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Sa-Token 路由拦截器 — RBAC 鉴权（每次实时查 MySQL，无缓存，demo 用）
 *
 * <p>拦截所有请求，分两步校验：
 * <ol>
 *   <li><b>登录校验</b>：match-path-list 的范围，排除白名单/ignored → 需要登录</li>
 *   <li><b>RBAC 鉴权</b>：根据当前请求路径查 sys_menu 表，校验 perms</li>
 * </ol>
 */
@Slf4j
@RequiredArgsConstructor
@Configuration
public class MyWebMvcConfigurer implements WebMvcConfigurer {

    private final AuthConfigProperties authConfigProperties;
    private final SysMenuMapper sysMenuMapper;
    private final MySaInterceptor mySaInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
//        registry.addInterceptor(new SaInterceptor(auth -> {
//
//                    // ── 第 1 步：登录校验 ──
//                    SaRouter.match(authConfigProperties.getMatchPathList())
//                            .notMatch(authConfigProperties.getNotMatchPathList())
//                            .check(r -> StpUtil.checkLogin());
//
//                    // ── 第 2 步：RBAC 权限校验（每次实时查 DB，无缓存）──
//                    SaRouter.match("/**", r -> {
//                        // 当前请求 URI
//                        String uri = SaHolder.getRequest().getRequestPath();
//
//                        // 查 DB：当前路径对应的受控菜单
//                        SysMenu menu = sysMenuMapper.selectOne(
//                                new LambdaQueryWrapper<SysMenu>()
//                                        .eq(SysMenu::getStatus, "0")
//                                        .ne(SysMenu::getMenuType, "M")
//                                        .eq(SysMenu::getPath, uri)
//                        );
//
//                        // 路径未在 sys_menu 注册 → 不受控 → 放行
//                        if (menu == null) return;
//
//                        // 超管（role_key 在 superAdminRoles 中）→ 直接放行
//                        for (String superRole : authConfigProperties.getSuperAdminRoles()) {
//                            if (StpUtil.hasRole(superRole)) return;
//                        }
//
//                        // perms 为空 = 仅需登录
//                        if (menu.getPerms() == null || menu.getPerms().isEmpty()) return;
//
//                        // 校验是否拥有该权限码
//                        StpUtil.checkPermission(menu.getPerms());
//                    });
//
//                }))
//                .addPathPatterns("/**")
//                .excludePathPatterns(authConfigProperties.getIgnorePathList());
        registry.addInterceptor(mySaInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(authConfigProperties.getIgnorePathList());
    }
}
