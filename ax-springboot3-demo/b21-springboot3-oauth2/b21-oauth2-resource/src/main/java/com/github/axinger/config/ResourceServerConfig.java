package com.github.axinger.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * 资源服务器（Resource Server）安全配置
 *
 * <p>资源服务器负责托管受保护的 REST API，验证客户端请求中的 JWT Access Token，
 * 并根据令牌中的 scope/roles 决定是否允许访问。
 *
 * <h3>资源服务器在 OAuth2 架构中的位置</h3>
 * <pre>
 * ┌──────────┐         ┌──────────────┐         ┌──────────────────┐
 * │  Client  │ ──①──>  │  授权服务器    │  <─②──  │   资源服务器       │
 * │ (客户端)  │  JWT    │  (9000)       │  JWKS   │   (9001)          │
 * │          │  Token  │               │  公钥    │                  │
 * │          │         │  签发 JWT      │         │  验证 JWT 签名    │
 * │          │         │  暴露公钥      │         │  检查 scope 权限  │
 * └──────────┘         └──────────────┘         └──────────────────┘
 *
 * ① Client 使用 Access Token 调用资源服务器的 API
 * ② 资源服务器通过 JWKS 端点获取授权服务器的公钥，验证 JWT 签名
 * </pre>
 *
 * <h3>JWT 验证流程</h3>
 * <pre>
 * 请求: GET /api/messages
 *        Authorization: Bearer eyJhbGciOiJSUzI1NiJ9...
 *                     │
 *                     ▼
 * ┌─────────────────────────────────┐
 * │  BearerTokenAuthenticationFilter │
 * │  提取 Authorization 头的 Token   │
 * └──────────────┬──────────────────┘
 *                │
 *                ▼
 * ┌─────────────────────────────────┐
 * │  JwtAuthenticationProvider       │
 * │  1. 从 JWKS 端点获取 RSA 公钥    │
 * │  2. 验证 JWT 签名                │
 * │  3. 检查 exp（过期时间）          │
 * │  4. 检查 iss（签发者）            │
 * │  5. 提取 scope → GrantedAuthority│
 * │     如 SCOPE_message.read        │
 * └──────────────┬──────────────────┘
 *                │
 *                ▼
 * ┌─────────────────────────────────┐
 * │  @PreAuthorize 方法级权限控制    │
 * │  hasAuthority('SCOPE_message.read')│
 * │  匹配则放行，否则 403 Forbidden  │
 * └─────────────────────────────────┘
 * </pre>
 *
 * <h3>微服务 vs 单体模式</h3>
 * <ul>
 *   <li><b>微服务模式</b>：resource 独立部署（9001），通过 {@code @Profile("!allinone")} 激活本配置，
 *       使用远程 JWKS 端点验证 JWT</li>
 *   <li><b>单体模式（allinone）</b>：server + resource 合并部署（9003），
 *       授权服务器的 {@code defaultSecurityFilterChain} 已包含 JWT 验证，本配置不加载</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
// 启用方法级安全注解：@PreAuthorize, @PostAuthorize, @PreFilter, @PostFilter
@EnableMethodSecurity(prePostEnabled = true)
// 排除单体模式：allinone profile 激活时不加载此配置
@Profile("!allinone")
public class ResourceServerConfig {

    /**
     * 配置资源服务器的安全过滤器链
     *
     * <p>核心配置：
     * <ul>
     *   <li><b>无状态（Stateless）</b>：不创建 HttpSession，每个请求独立验证 Token</li>
     *   <li><b>禁用 CSRF</b>：REST API 无状态，不需要跨站请求伪造防护</li>
     *   <li><b>JWT 验证</b>：通过 JWKS 端点自动获取公钥验证 JWT 签名</li>
     * </ul>
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // 无状态会话：REST API 不使用 Session，每次请求都需携带 Token
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 禁用 CSRF：无状态 API 不需要 CSRF 防护（浏览器 Cookie 不会被自动携带）
                .csrf(csrf -> csrf.disable())
                // 配置请求授权规则
                .authorizeHttpRequests(authz -> authz
                        // 监控端点放行（Spring Boot Actuator）
                        .requestMatchers("/actuator/**").permitAll()
                        // 其他所有请求需要已认证（携带有效 JWT）
                        .anyRequest().authenticated()
                )
                // 配置 OAuth2 资源服务器，使用 JWT 令牌验证
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                // JWKS (JSON Web Key Set) 端点地址
                                // 资源服务器定期从此端点获取授权服务器的 RSA 公钥
                                // 用于验证 JWT 的签名是否由授权服务器的私钥签发
                                .jwkSetUri("http://localhost:9000/oauth2/jwks")
                        )
                );

        return http.build();
    }
}
