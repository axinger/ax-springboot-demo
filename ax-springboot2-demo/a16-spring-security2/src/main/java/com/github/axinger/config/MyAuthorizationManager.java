package com.github.axinger.config;

import com.github.axinger.service.PermissionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;
import org.springframework.util.ObjectUtils;

import java.util.Collection;
import java.util.function.Supplier;

@Slf4j
@Component
public class MyAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {

    @Autowired
    private PermissionService permissionService;

    @Override
    public AuthorizationDecision check(Supplier<Authentication> supplier, RequestAuthorizationContext object) {
        // 获取访问url
        String requestURI = object.getRequest().getRequestURI();
        String method = object.getRequest().getMethod();

        Authentication auth = supplier.get();
        Object username = auth.getPrincipal();
        if (username instanceof UserDetails userDetails) {
            log.debug("当前用户：{} 访问：{}", userDetails.getUsername(), requestURI);
        }

        String requiredPermission = permissionService.getRequiredPermission(requestURI, method);

        // 获取当前用户权限
        Collection<? extends GrantedAuthority> authorities = auth.getAuthorities();

        // 判断是否拥有权限
        for (GrantedAuthority r : authorities) {
            if (ObjectUtils.nullSafeEquals(r.getAuthority(), requiredPermission)) {
                return new AuthorizationDecision(true); // 返回有权限
            }
        }

        return new AuthorizationDecision(false); //返回没有权限
    }
}
