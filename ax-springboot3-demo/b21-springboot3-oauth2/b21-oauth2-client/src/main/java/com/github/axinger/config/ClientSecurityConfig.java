package com.github.axinger.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * OAuth2 客户端（Client）安全配置
 *
 * <p>客户端是代表用户与资源服务器交互的 Web 应用。它自身不存储用户密码，
 * 而是通过 OAuth2 授权码流程让用户到授权服务器登录，然后获取 Access Token 来访问资源。
 *
 * <h3>客户端在 OAuth2 架构中的位置</h3>
 * <pre>
 * ┌──────────────────────────────────────────────────────────────────┐
 * │                         OAuth2 架构                              │
 * │                                                                  │
 * │  用户 ──> Client(9002) ──> 授权服务器(9000)  ──颁发Token          │
 * │            │                              ↑                      │
 * │            │      重定向到授权服务器登录     │                      │
 * │            │  <──────────────────────────── │                      │
 * │            │                                                      │
 * │            └──Token──> 资源服务器(9001) ──返回受保护资源            │
 * └──────────────────────────────────────────────────────────────────┘
 * </pre>
 *
 * <h3>oauth2Login 自动完成的流程</h3>
 * <pre>
 * 1. 用户点击"登录" → 重定向到 /oauth2/authorization/messaging-client-oidc
 *    → Spring Security 自动构造授权码请求，重定向到授权服务器
 *
 * 2. 用户在授权服务器登录并同意授权 → 重定向回客户端 redirect_uri
 *    → /login/oauth2/code/messaging-client-oidc?code=xxx&state=xxx
 *
 * 3. Spring Security 自动用 code 到授权服务器的 /oauth2/token 换取 Access Token
 *    → 将 Token 存储到 OAuth2AuthorizedClientService（默认存 Session）
 *    → 创建 OAuth2AuthenticationToken 放入 SecurityContext
 *
 * 4. 用户已认证，可访问受保护页面（/messages, /user）
 *    → 调用资源 API 时，ResourceServerClient 从 SecurityContext 获取 Token
 * </pre>
 *
 * <h3>关键配置说明</h3>
 * <ul>
 *   <li><b>loginPage</b>：指定 OAuth2 登录入口，点击后触发授权码流程</li>
 *   <li><b>defaultSuccessUrl</b>：登录成功后重定向到首页</li>
 *   <li><b>logout</b>：销毁 Session 和 Cookie，注意：不会通知授权服务器登出（非单点登出）</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
public class ClientSecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(authz -> authz
                        // 放行首页、静态资源、错误页（无需登录即可访问）
                        .requestMatchers("/", "/index", "/assets/**", "/webjars/**", "/error").permitAll()
                        // 用户相关页面需要已认证（通过 OAuth2 登录）
                        .requestMatchers("/user/**", "/messages/**").authenticated()
                        .anyRequest().authenticated()
                )
                // 配置 OAuth2 登录（自动完成授权码流程）
                .oauth2Login(oauth2 -> oauth2
                        // 登录入口：点击后重定向到授权服务器的 /oauth2/authorize
                        .loginPage("/oauth2/authorization/messaging-client-oidc")
                        // 登录成功后默认跳转到首页
                        .defaultSuccessUrl("/", true)
                )
                // 配置登出
                .logout(logout -> logout
                        // 登出后重定向到首页
                        .logoutSuccessUrl("/")
                        // 销毁服务端 Session
                        .invalidateHttpSession(true)
                        // 删除客户端 Cookie
                        .deleteCookies("JSESSIONID")
                );

        return http.build();
    }
}
