package com.github.axinger.config;

import com.github.axinger.filter.KeycloakRedirectUriFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 注册 KeycloakRedirectUriFilter，并确保它在 Keycloak 认证链之前执行，
 * 这样可以在 adapter 处理回调前移除 iss 参数。
 */
@Configuration
public class FilterConfig {

    @Bean
    public FilterRegistrationBean<KeycloakRedirectUriFilter> keycloakRedirectUriFilter() {
        FilterRegistrationBean<KeycloakRedirectUriFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new KeycloakRedirectUriFilter());
        registration.addUrlPatterns("/*");
        // 优先级最高，在 Keycloak 过滤器之前执行
        registration.setOrder(Integer.MIN_VALUE);
        registration.setName("keycloakRedirectUriFilter");
        return registration;
    }
}
