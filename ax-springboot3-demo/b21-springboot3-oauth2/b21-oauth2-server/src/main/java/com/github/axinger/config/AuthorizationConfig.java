package com.github.axinger.config;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.oidc.OidcScopes;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationConsentService;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationConsentService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.client.JdbcRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.config.annotation.web.configuration.OAuth2AuthorizationServerConfiguration;
import org.springframework.security.oauth2.server.authorization.config.annotation.web.configurers.OAuth2AuthorizationServerConfigurer;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.List;
import java.util.UUID;

/**
 * OAuth2 授权服务器核心配置
 *
 * <p>本类是整个 OAuth2 系统的核心，配置了：
 * <ol>
 *   <li><b>安全过滤器链</b> — 双 Chain 架构，分别处理 OAuth2 端点和普通请求</li>
 *   <li><b>JWT 令牌签发</b> — 使用 RSA 非对称加密签名</li>
 *   <li><b>客户端注册</b> — 基于 JDBC 数据库存储</li>
 *   <li><b>RBAC 端点安全</b> — 业务接口使用 @PreAuthorize 进行权限控制</li>
 * </ol>
 *
 * <h2>双 SecurityFilterChain 架构</h2>
 * <pre>
 * ┌─────────────────────────────────────────────────────────────────────────┐
 * │                         请求进入                                        │
 * └──────────────────────────────┬──────────────────────────────────────────┘
 *                                │
 *                   ┌────────────▼────────────┐
 *                   │ 路径匹配：/oauth2/** 或   │
 *                   │ OIDC 相关端点？           │
 *                   └─────┬──────────────┬─────┘
 *                      Yes│              │No
 *              ┌──────────▼──────┐  ┌────▼────────────────┐
 *              │ @Order(1)       │  │ @Order(2)            │
 *              │ authorization   │  │ defaultSecurity      │
 *              │ ServerSecurity  │  │ FilterChain          │
 *              │ FilterChain     │  │                      │
 *              │                 │  │ 放行: /login, /error │
 *              │ 处理:           │  │ 认证: 其他所有请求    │
 *              │ /oauth2/authorize│  │ 权限: @PreAuthorize  │
 *              │ /oauth2/token   │  └──────────────────────┘
 *              │ /oauth2/jwks    │
 *              │ /userinfo       │
 *              └─────────────────┘
 * </pre>
 *
 * <h2>RBAC 权限控制</h2>
 * <p>业务接口使用 {@code @PreAuthorize("hasAuthority('xxx')")} 注解进行细粒度权限控制。
 * 权限码（perms）和角色编码（role_key）均作为 GrantedAuthority 加载到用户身份中。
 *
 * <p>统一权限模型（与 a3001-sa-token-demo 一致）：
 * <pre>
 *   用户 → 角色 → 菜单(权限码)
 *   示例：jim → SUPER_ADMIN → 全部权限码
 *        lucy → GOODS_ADMIN → goods:get, goods:add, goods:del, goods:update, goods:report, orders:report(跨模块)
 * </pre>
 *
 * @author axinger
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)  // 启用 @PreAuthorize 注解
public class AuthorizationConfig {

    /**
     * 自定义授权确认页面地址
     */
    private static final String CUSTOM_CONSENT_PAGE_URI = "/consent";

    /**
     * 授权码模式允许的回调地址列表
     */
    private static final List<String> REDIRECT_URIS = List.of(
            "http://127.0.0.1:9002/login/oauth2/code/messaging-client-oidc",
            "http://127.0.0.1:9002/authorized",
            "http://127.0.0.1:9003/login/oauth2/code/messaging-client-oidc",
            "http://127.0.0.1:9003/authorized",
            "https://www.baidu.com"
    );

    /**
     * 生成rsa密钥对，提供给jwk
     */
    private static KeyPair generateRsaKey() {
        KeyPair keyPair;
        try {
            KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
            keyPairGenerator.initialize(2048);
            keyPair = keyPairGenerator.generateKeyPair();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
        return keyPair;
    }

    /**
     * 过滤器链1（优先级最高 @Order(1)）：OAuth2 授权服务器端点
     */
    @Bean
    @Order(1)
    public SecurityFilterChain authorizationServerSecurityFilterChain(HttpSecurity http) throws Exception {
        OAuth2AuthorizationServerConfiguration.applyDefaultSecurity(http);
        http.getConfigurer(OAuth2AuthorizationServerConfigurer.class)
                .oidc(Customizer.withDefaults());
        http
                .exceptionHandling((exceptions) -> exceptions
                        .defaultAuthenticationEntryPointFor(
                                new LoginUrlAuthenticationEntryPoint("/login"),
                                new MediaTypeRequestMatcher(MediaType.TEXT_HTML)
                        )
                )
                .oauth2ResourceServer((resourceServer) -> resourceServer
                        .jwt(Customizer.withDefaults()));

        return http.build();
    }

    /**
     * 过滤器链2（@Order(2)）：默认安全配置（处理普通请求）
     *
     * <p>RBAC 端点安全策略：
     * <ul>
     *   <li>放行：/login, /error, /consent, /auth/login（无需认证）</li>
     *   <li>需登录 + @PreAuthorize：/goods/*, /orders/*, /admin/*, /test/*, /auth/*（业务接口）</li>
     *   <li>需认证：/server/*（内部管理接口）</li>
     * </ul>
     *
     * <p>权限校验通过 {@code @EnableMethodSecurity} + {@code @PreAuthorize} 实现，
     * 比 URL pattern 更灵活，支持基于权限码的细粒度控制。
     */
    @Bean
    @Order(2)
    public SecurityFilterChain defaultSecurityFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests((authorize) -> authorize
                        // 放行静态资源、登录页、错误页（无需认证）
                        .requestMatchers("/assets/**", "/webjars/**", "/login", "/error", "/consent").permitAll()
                        // 内部管理接口需要认证
                        .requestMatchers("/server/**").authenticated()
                        // 其他所有请求（业务接口）需要认证 — 具体权限由 @PreAuthorize 控制
                        .anyRequest().authenticated()
                )
                // 指定自定义登录页面
                .formLogin(formLogin ->
                        formLogin.loginPage("/login")
                );
        // 添加 BearerTokenAuthenticationFilter：支持通过 Authorization: Bearer {token} 认证
        http.oauth2ResourceServer((resourceServer) -> resourceServer
                .jwt(Customizer.withDefaults()));

        return http.build();
    }

    /**
     * 配置密码解析器，使用BCrypt的方式对密码进行加密和验证
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 配置客户端注册仓库（RegisteredClientRepository）
     */
    @Bean
    public RegisteredClientRepository registeredClientRepository(JdbcTemplate jdbcTemplate, PasswordEncoder passwordEncoder) {
        JdbcRegisteredClientRepository registeredClientRepository = new JdbcRegisteredClientRepository(jdbcTemplate);

        // ===== 客户端1: messaging-client（机密客户端，支持授权码模式） =====
        RegisteredClient messagingClient = RegisteredClient.withId(UUID.randomUUID().toString())
                .clientId("messaging-client")
                .clientSecret(passwordEncoder.encode("123456"))
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                .redirectUris(uris -> uris.addAll(REDIRECT_URIS))
                .scope(OidcScopes.OPENID)
                .scope(OidcScopes.PROFILE)
                .scope("message.read")
                .scope("message.write")
                .clientSettings(ClientSettings.builder().requireAuthorizationConsent(true).build())
                .build();

        saveOrUpdateClient(registeredClientRepository, messagingClient);

        // ===== 客户端2: device-message-client（公共客户端，支持设备码模式） =====
        RegisteredClient deviceClient = RegisteredClient.withId(UUID.randomUUID().toString())
                .clientId("device-message-client")
                .clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
                .authorizationGrantType(AuthorizationGrantType.DEVICE_CODE)
                .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                .scope("message.read")
                .scope("message.write")
                .build();

        RegisteredClient existingDeviceClient = registeredClientRepository.findByClientId(deviceClient.getClientId());
        if (existingDeviceClient == null) {
            registeredClientRepository.save(deviceClient);
        }

        return registeredClientRepository;
    }

    /**
     * 保存或更新已注册客户端
     */
    private void saveOrUpdateClient(JdbcRegisteredClientRepository repository, RegisteredClient client) {
        RegisteredClient existing = repository.findByClientId(client.getClientId());
        if (existing == null) {
            repository.save(client);
        } else {
            RegisteredClient updated = RegisteredClient.from(existing)
                    .redirectUris(uris -> uris.addAll(REDIRECT_URIS))
                    .build();
            repository.save(updated);
        }
    }

    /**
     * 配置 OAuth2 授权服务
     */
    @Bean
    public OAuth2AuthorizationService authorizationService(JdbcTemplate jdbcTemplate, RegisteredClientRepository registeredClientRepository) {
        return new JdbcOAuth2AuthorizationService(jdbcTemplate, registeredClientRepository);
    }

    /**
     * 配置 OAuth2 授权确认服务
     */
    @Bean
    public OAuth2AuthorizationConsentService authorizationConsentService(JdbcTemplate jdbcTemplate, RegisteredClientRepository registeredClientRepository) {
        return new JdbcOAuth2AuthorizationConsentService(jdbcTemplate, registeredClientRepository);
    }

    /**
     * 配置 JWK（JSON Web Key）源 — 用于 JWT 签名和验证
     */
    @Bean
    public JWKSource<SecurityContext> jwkSource() {
        KeyPair keyPair = generateRsaKey();
        RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();
        RSAPrivateKey privateKey = (RSAPrivateKey) keyPair.getPrivate();
        RSAKey rsaKey = new RSAKey.Builder(publicKey)
                .privateKey(privateKey)
                .keyID(UUID.randomUUID().toString())
                .build();
        JWKSet jwkSet = new JWKSet(rsaKey);
        return new ImmutableJWKSet<>(jwkSet);
    }

    /**
     * 配置 JWT 解码器
     */
    @Bean
    public JwtDecoder jwtDecoder(JWKSource<SecurityContext> jwkSource) {
        return OAuth2AuthorizationServerConfiguration.jwtDecoder(jwkSource);
    }

    /**
     * 配置授权服务器元数据设置
     */
    @Bean
    public AuthorizationServerSettings authorizationServerSettings() {
        return AuthorizationServerSettings.builder().build();
    }
}
