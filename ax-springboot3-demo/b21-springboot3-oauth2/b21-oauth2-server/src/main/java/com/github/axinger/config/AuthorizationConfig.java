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
 * <p>本类是整个 OAuth2 系统的核心，配置了授权服务器的三大核心能力：
 * <ol>
 *   <li><b>安全过滤器链</b> — 双 Chain 架构，分别处理 OAuth2 端点和普通请求</li>
 *   <li><b>JWT 令牌签发</b> — 使用 RSA 非对称加密签名，资源服务器通过 JWKS 公钥验证</li>
 *   <li><b>客户端注册</b> — 基于 JDBC 数据库存储，支持授权码/客户端凭证/设备码/刷新令牌模式</li>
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
 *              │ /oauth2/authorize│  │ 表单登录 + JWT 验证  │
 *              │ /oauth2/token   │  └──────────────────────┘
 *              │ /oauth2/jwks    │
 *              │ /userinfo       │
 *              └─────────────────┘
 * </pre>
 *
 * <h2>授权码模式（Authorization Code Grant）完整流程</h2>
 * <pre>
 * ┌──────────┐     ┌──────────┐     ┌──────────────┐     ┌──────────────┐
 * │  用户     │     │  Client  │     │  授权服务器     │     │  资源服务器    │
 * │ (浏览器)  │     │ (9002)   │     │  (9000)       │     │  (9001)       │
 * └────┬─────┘     └────┬─────┘     └──────┬───────┘     └──────┬───────┘
 *      │ 1.点击登录      │                 │                    │
 *      │───────────────>│                 │                    │
 *      │                │ 2.重定向到       │                    │
 *      │                │ /oauth2/authorize│                   │
 *      │                │────────────────>│                    │
 *      │ 3.显示登录页    │                 │                    │
 *      │<───────────────│                 │                    │
 *      │ 4.输入用户名密码 │                 │                    │
 *      │───────────────>│ 5.POST /login   │                    │
 *      │                │────────────────>│                    │
 *      │                │  6.登录成功      │                    │
 *      │                │  7.显示授权确认页 │                    │
 *      │                │<────────────────│                    │
 *      │ 8.勾选scope     │                 │                    │
 *      │  点击"同意授权"  │                 │                    │
 *      │───────────────>│ 9.POST /consent │                    │
 *      │                │────────────────>│                    │
 *      │                │ 10.重定向回client │                   │
 *      │                │  (带code)        │                   │
 *      │                │<────────────────│                    │
 *      │                │ 11.POST /token   │                   │
 *      │                │ (code换token)    │                   │
 *      │                │────────────────>│                    │
 *      │                │ 12.返回           │                   │
 *      │                │ Access Token     │                   │
 *      │                │<────────────────│                    │
 *      │                │ 13.GET /api/messages                  │
 *      │                │ Authorization: Bearer {token}        │
 *      │                │──────────────────────────────────────>
 *      │                │ 14.验证JWT签名    │                   │
 *      │                │ (使用JWKS公钥)    │                   │
 *      │                │ 15.返回消息列表    │                  │
 *      │                │<──────────────────────────────────────│
 *      │ 16.展示消息     │                 │                    │
 *      │<───────────────│                 │                    │
 * </pre>
 *
 * <h2>JWT 非对称加密原理</h2>
 * <pre>
 * 授权服务器(签发)                              资源服务器(验证)
 * ┌──────────────────┐                      ┌──────────────────┐
 * │   RSA 私钥        │                      │   RSA 公钥        │
 * │  (保密，仅存于此)   │ ──── JWKS端点 ────> │  (通过公钥验证签名) │
 * │                  │   /oauth2/jwks       │                  │
 * │  签名:            │                      │  验证:            │
 * │  Header.Payload  │                      │  Header.Payload  │
 * │  ──> 私钥签名     │                      │  ──> 公钥验签     │
 * │  ──> Signature   │                      │  ──> 一致则通过   │
 * └──────────────────┘                      └──────────────────┘
 * </pre>
 *
 * @author axinger
 * @see org.springframework.security.oauth2.server.authorization.config.annotation.web.configuration.OAuth2AuthorizationServerConfiguration
 */
@Configuration
@EnableWebSecurity
public class AuthorizationConfig {

    /**
     * 自定义授权确认页面地址
     * <p>当客户端配置了 {@code requireAuthorizationConsent=true} 时，
     * 用户完成登录后会重定向到此页面，展示请求的 scope 列表供用户确认。
     */
    private static final String CUSTOM_CONSENT_PAGE_URI = "/consent";

    /**
     * 授权码模式允许的回调地址列表
     * <p>OAuth 2.1 要求精确匹配回调地址，不能使用通配符，且屏蔽了 localhost，
     * 因此本机测试需使用 127.0.0.1。支持客户端(9002)、allinone(9003)以及百度演示回调。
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
     *
     * <p>匹配路径：{@code /oauth2/*}（授权端点、令牌端点、JWKS端点、验证端点等）
     * 和 OIDC 相关端点（{@code /userinfo}、{@code /connect/register}）。
     *
     * <p>职责：
     * <ul>
     *   <li>处理客户端的授权请求（{@code /oauth2/authorize}）</li>
     *   <li>处理令牌颁发请求（{@code /oauth2/token}）</li>
     *   <li>暴露 JWKS 公钥端点（{@code /oauth2/jwks}）</li>
     *   <li>提供 OIDC 用户信息端点（{@code /userinfo}）</li>
     * </ul>
     */
    @Bean
    @Order(1)
    public SecurityFilterChain authorizationServerSecurityFilterChain(HttpSecurity http) throws Exception {
        // 应用 Spring Authorization Server 默认安全配置（注册所有 OAuth2 端点）
        OAuth2AuthorizationServerConfiguration.applyDefaultSecurity(http);
        http.getConfigurer(OAuth2AuthorizationServerConfigurer.class)
                // 开启 OpenID Connect 1.0 协议相关端点（/userinfo, /logout 等）
                .oidc(Customizer.withDefaults());
                // 注意：不设置自定义 consentPage，使用 Spring AS 默认的授权确认页面
                // 自定义 consent 页面需要完整传递所有原始授权参数（response_type, redirect_uri, nonce等）
                // 实现复杂，这里使用默认页面确保流程正确
        http
                // 当未认证用户访问 OAuth2 端点时，重定向到 /login 登录页
                .exceptionHandling((exceptions) -> exceptions
                        .defaultAuthenticationEntryPointFor(
                                new LoginUrlAuthenticationEntryPoint("/login"),
                                new MediaTypeRequestMatcher(MediaType.TEXT_HTML)
                        )
                )
                // 将授权服务器自身也作为资源服务器：解析请求中的 Bearer Token
                // （用于 /userinfo 端点验证用户令牌）
                .oauth2ResourceServer((resourceServer) -> resourceServer
                        .jwt(Customizer.withDefaults()));

        return http.build();
    }

    /**
     * 过滤器链2（@Order(2)）：默认安全配置（处理普通请求）
     *
     * <p>匹配所有未被 Chain1 拦截的请求。职责：
     * <ul>
     *   <li>提供表单登录（{@code /login}）用于用户认证</li>
     *   <li>内部管理接口（{@code /server/**}）需要认证后才能访问</li>
     *   <li>同样启用 JWT 资源服务器模式，支持 Token 方式认证</li>
     * </ul>
     */
    @Bean
    @Order(2)
    public SecurityFilterChain defaultSecurityFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests((authorize) -> authorize
                        // 放行静态资源、登录页、错误页、自定义授权确认页（无需认证）
                        .requestMatchers("/assets/**", "/webjars/**", "/login", "/error", "/consent").permitAll()
                        // 服务器端内部管理接口需要认证
                        .requestMatchers("/server/**").authenticated()
                        // 其他所有请求需要认证
                        .anyRequest().authenticated()
                )
                // 指定自定义登录页面（替代 Spring Security 默认登录页）
                .formLogin(formLogin ->
                        formLogin.loginPage("/login")
                );
        // 添加 BearerTokenAuthenticationFilter：将授权服务器同时作为资源服务器
        // 支持通过 Authorization: Bearer {token} 请求头进行认证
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
     *
     * <p>使用 {@link JdbcRegisteredClientRepository} 将客户端信息持久化到数据库表 {@code oauth2_registered_client}，
     * 相比内存存储（InMemoryRegisteredClientRepository），数据库存储支持集群部署和动态管理客户端。
     *
     * <h3>注册两个客户端</h3>
     * <table border="1">
     *   <tr><th>客户端ID</th><th>类型</th><th>认证方式</th><th>授权模式</th><th>用户确认</th></tr>
     *   <tr><td>messaging-client</td><td>机密客户端</td><td>CLIENT_SECRET_BASIC</td><td>授权码/刷新/客户端凭证</td><td>需要</td></tr>
     *   <tr><td>device-message-client</td><td>公共客户端</td><td>NONE (无密钥)</td><td>设备码/刷新</td><td>不需要</td></tr>
     * </table>
     *
     * <h3>机密客户端 vs 公共客户端</h3>
     * <ul>
     *   <li><b>机密客户端（Confidential）</b>：运行在服务端，能安全保管 client_secret，如本项目的 messaging-client</li>
     *   <li><b>公共客户端（Public）</b>：运行在用户设备上（手机App/SPA），无法保管密钥，如 device-message-client</li>
     * </ul>
     */
    @Bean
    public RegisteredClientRepository registeredClientRepository(JdbcTemplate jdbcTemplate, PasswordEncoder passwordEncoder) {
        JdbcRegisteredClientRepository registeredClientRepository = new JdbcRegisteredClientRepository(jdbcTemplate);

        // ===== 客户端1: messaging-client（机密客户端，支持授权码模式） =====
        RegisteredClient messagingClient = RegisteredClient.withId(UUID.randomUUID().toString())
                .clientId("messaging-client")
                // 客户端密钥，使用 BCrypt 加密存储（机密客户端必须）
                .clientSecret(passwordEncoder.encode("123456"))
                // 客户端认证方式：client_secret_basic 表示通过 HTTP Basic Auth 传递 client_id:client_secret
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                // 支持的授权模式：
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)  // 授权码模式（最安全，最常用）
                .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)       // 刷新令牌（用于续期 AccessToken）
                .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)   // 客户端凭证（服务间调用，无用户参与）
                // 回调地址列表（OAuth 2.1 要求精确匹配）
                .redirectUris(uris -> uris.addAll(REDIRECT_URIS))
                // 授权范围（Scope）：
                .scope(OidcScopes.OPENID)    // OIDC 必须，签发 ID Token
                .scope(OidcScopes.PROFILE)   // OIDC 标准 scope，获取用户基本资料
                .scope("message.read")       // 自定义 scope：读取消息
                .scope("message.write")      // 自定义 scope：写入消息
                // 客户端设置：要求用户授权确认（触发 consent 页面）
                .clientSettings(ClientSettings.builder().requireAuthorizationConsent(true).build())
                .build();

        // 初始化或更新客户端（避免重启时重复插入）
        saveOrUpdateClient(registeredClientRepository, messagingClient);

        // ===== 客户端2: device-message-client（公共客户端，支持设备码模式） =====
        RegisteredClient deviceClient = RegisteredClient.withId(UUID.randomUUID().toString())
                .clientId("device-message-client")
                // 公共客户端无密钥（NONE），因为设备端无法安全存储密钥
                .clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
                // 设备码模式：适用于输入受限的设备（电视、打印机等）
                .authorizationGrantType(AuthorizationGrantType.DEVICE_CODE)
                .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                .scope("message.read")
                .scope("message.write")
                .build();

        // 设备客户端仅在首次启动时插入，不更新（公共客户端无需维护回调地址）
        RegisteredClient existingDeviceClient = registeredClientRepository.findByClientId(deviceClient.getClientId());
        if (existingDeviceClient == null) {
            registeredClientRepository.save(deviceClient);
        }

        return registeredClientRepository;
    }

    /**
     * 保存或更新已注册客户端
     * <p>首次启动时直接保存；后续启动时更新回调地址以支持新增端口。
     * 使用 {@link RegisteredClient#from(Object)} 复制已有客户端并覆盖指定字段。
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
     * 配置 OAuth2 授权服务（OAuth2AuthorizationService）
     *
     * <p>负责存储和管理 OAuth2 授权信息（表 {@code oauth2_authorization}），包括：
     * <ul>
     *   <li>授权码（Authorization Code）— 一次性，短期有效</li>
     *   <li>访问令牌（Access Token）— 用于访问资源</li>
     *   <li>刷新令牌（Refresh Token）— 用于续期 Access Token</li>
     *   <li>ID Token — OIDC 身份令牌</li>
     *   <li>授权状态 — 记录授权流程的当前状态</li>
     * </ul>
     */
    @Bean
    public OAuth2AuthorizationService authorizationService(JdbcTemplate jdbcTemplate, RegisteredClientRepository registeredClientRepository) {
        return new JdbcOAuth2AuthorizationService(jdbcTemplate, registeredClientRepository);
    }

    /**
     * 配置 OAuth2 授权确认服务（OAuth2AuthorizationConsentService）
     *
     * <p>存储用户的授权确认记录（表 {@code oauth2_authorization_consent}），
     * 记录哪个用户对哪个客户端授权了哪些 scope。
     * 当用户已授权过的 scope 再次请求时，可跳过 consent 页面自动授权。
     */
    @Bean
    public OAuth2AuthorizationConsentService authorizationConsentService(JdbcTemplate jdbcTemplate, RegisteredClientRepository registeredClientRepository) {
        return new JdbcOAuth2AuthorizationConsentService(jdbcTemplate, registeredClientRepository);
    }

    /**
     * 配置 JWK（JSON Web Key）源 — 用于 JWT 签名和验证
     *
     * <p>JWK 源提供 RSA 密钥对：
     * <ul>
     *   <li><b>私钥</b>：仅保存在授权服务器，用于对 JWT 进行数字签名</li>
     *   <li><b>公钥</b>：通过 {@code /oauth2/jwks} 端点公开，资源服务器获取后验证 JWT 签名</li>
     * </ul>
     *
     * <p><b>注意</b>：当前每次启动重新生成密钥对，生产环境应使用固定密钥（从文件或 Keystore 加载），
     * 否则重启后旧 JWT 全部失效。
     */
    @Bean
    public JWKSource<SecurityContext> jwkSource() {
        KeyPair keyPair = generateRsaKey();
        RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();
        RSAPrivateKey privateKey = (RSAPrivateKey) keyPair.getPrivate();
        RSAKey rsaKey = new RSAKey.Builder(publicKey)
                .privateKey(privateKey)
                // keyID 用于在 JWKS 集合中标识此密钥（支持密钥轮换）
                .keyID(UUID.randomUUID().toString())
                .build();
        JWKSet jwkSet = new JWKSet(rsaKey);
        return new ImmutableJWKSet<>(jwkSet);
    }

    /**
     * 配置 JWT 解码器（JwtDecoder）
     *
     * <p>使用 JWK 源中的公钥验证 JWT 签名。授权服务器自身也需要解码 JWT，
     * 例如在 {@code /userinfo} 端点解析请求头中的 Bearer Token。
     */
    @Bean
    public JwtDecoder jwtDecoder(JWKSource<SecurityContext> jwkSource) {
        return OAuth2AuthorizationServerConfiguration.jwtDecoder(jwkSource);
    }

    /**
     * 配置授权服务器元数据设置
     *
     * <p>设置 JWT 签发者（issuer）和默认端点地址。
     * 使用 {@code builder().build()} 默认从请求中推断 issuer。
     * 生产环境建议显式设置：{@code .issuer("https://auth.example.com")}，
     * 资源服务器会验证 JWT 中的 iss 声明是否匹配。
     */
    @Bean
    public AuthorizationServerSettings authorizationServerSettings() {
        return AuthorizationServerSettings.builder().build();
    }
}
