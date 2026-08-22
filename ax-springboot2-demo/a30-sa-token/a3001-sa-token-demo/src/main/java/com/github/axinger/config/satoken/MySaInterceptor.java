package com.github.axinger.config.satoken;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.axinger.mapper.SysMenuMapper;
import com.github.axinger.model.entity.SysMenu;
import com.github.axinger.model.properties.AuthConfigProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UrlPathHelper;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Slf4j
@Component
@RequiredArgsConstructor
public class MySaInterceptor extends SaInterceptor {

    private final AuthConfigProperties authConfigProperties;

    private final SysMenuMapper sysMenuMapper;
    private final UrlPathHelper urlPathHelper = new UrlPathHelper();
//    public MySaInterceptor() {
//        super(null);  // 不在构造器中定义鉴权逻辑
//    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

//        SaManager.getConfig().setTokenName("A:B:C");
        // ── 第 1 步：登录校验 ──
        SaRouter.match(authConfigProperties.getMatchPathList())
                .notMatch(authConfigProperties.getNotMatchPathList())
                .check(r -> {

                    String requestURI = urlPathHelper.getPathWithinApplication(request);
                    String method = request.getMethod();

                    log.info("开始请求,requestURI: {}, method: {}", requestURI, method);

                    StpUtil.checkLogin();

                });

//        // 登录校验通过后，设置 loginId 到 ThreadLocal
//        Object loginId = StpUtil.getLoginIdDefaultNull();
//        if (loginId != null) {
//            LoginIdHolder.set(loginId.toString());
//        }

        // ── 第 2 步：RBAC 权限校验 ──
        String uri = SaHolder.getRequest().getRequestPath();

        SysMenu menu = sysMenuMapper.selectOne(
                new LambdaQueryWrapper<SysMenu>()
                        .eq(SysMenu::getStatus, "0")
                        .ne(SysMenu::getMenuType, "M")
                        .eq(SysMenu::getPath, uri)
        );

        if (menu == null) return true;

        for (String superRole : authConfigProperties.getSuperAdminRoles()) {
            if (StpUtil.hasRole(superRole)) return true;
        }

        if (menu.getPerms() == null || menu.getPerms().isEmpty()) return true;

        StpUtil.checkPermission(menu.getPerms());

        return true;
    }
}