package com.github.axinger.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * 资源服务器客户端 — OAuth2 客户端调用资源 API 的核心演示
 *
 * <p>本类演示了 OAuth2 客户端如何使用 Access Token 调用受保护的资源服务器 API。
 * 这是 OAuth2 授权码流程的最后一步：使用令牌访问资源。
 *
 * <h3>Token 获取与使用的完整链路</h3>
 * <pre>
 * ┌─────────────────────────────────────────────────────────────────────────┐
 * │                    Token 生命周期                                       │
 * │                                                                         │
 * │  授权码流程获取 Token                                                    │
 * │  ┌──────────────────────────────────────────────────────────┐           │
 * │  │ 1. 用户通过授权码流程登录                                          │  │
 * │  │ 2. Spring Security OAuth2 Client 自动用 code 换 token              │  │
 * │  │ 3. Token 存储到 OAuth2AuthorizedClientService（默认存 Session）    │  │
 * │  │ 4. 创建 OAuth2AuthenticationToken 放入 SecurityContext             │  │
 * │  └──────────────────────────────────────────────────────────┘           │
 * │                          │                                              │
 * │                          ▼                                              │
 * │  调用资源 API 时使用 Token                                               │
 * │  ┌──────────────────────────────────────────────────────────┐           │
 * │  │ 1. 从 SecurityContext 获取 OAuth2AuthenticationToken              │  │
 * │  │ 2. 通过 authorizedClientService.loadAuthorizedClient() 获取 Token │  │
 * │  │ 3. 将 Token 放入请求头: Authorization: Bearer {token}             │  │
 * │  │ 4. 发送 HTTP 请求到资源服务器                                      │  │
 * │  └──────────────────────────────────────────────────────────┘           │
 * └─────────────────────────────────────────────────────────────────────────┘
 * </pre>
 *
 * <h3>关键类说明</h3>
 * <ul>
 *   <li>{@link OAuth2AuthorizedClientService} — 存储和管理已授权的客户端及其 Token，
 *       默认实现 {@code InMemoryOAuth2AuthorizedClientService} 存内存，
 *       生产环境应使用 {@code JdbcOAuth2AuthorizedClientService} 支持集群</li>
 *   <li>{@link OAuth2AuthorizedClient} — 封装了客户端信息和 Token（Access + Refresh）</li>
 *   <li>{@link OAuth2AuthenticationToken} — OAuth2 登录成功后的认证令牌，
 *       包含 authorizedClientRegistrationId 用于查找对应的 OAuth2AuthorizedClient</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class ResourceServerClient {

    /**
     * OAuth2 授权客户端服务 — Token 存储的核心
     * <p>Spring Security 在授权码流程成功后，自动将 Token 存入此服务。
     * Key = (clientRegistrationId, principalName)，Value = OAuth2AuthorizedClient（含 Token）。
     */
    private final OAuth2AuthorizedClientService authorizedClientService;

    /**
     * HTTP 请求工具 — 用于调用资源服务器 API
     * <p>生产环境建议配置连接池、超时时间和错误处理。
     */
    private final RestTemplate restTemplate = new RestTemplate();

    /** 资源服务器基础地址，从配置文件读取 */
    @Value("${resource.server.base-url:http://localhost:9001}")
    private String resourceServerBaseUrl;

    /**
     * 获取当前已认证用户的 Access Token
     *
     * <p>从 Spring Security 的 SecurityContext 中获取 OAuth2AuthenticationToken，
     * 然后通过 authorizedClientService 查找对应的 OAuth2AuthorizedClient，最终提取 AccessToken。
     *
     * @return Access Token 字符串，未登录时返回 null
     */
    private String getAccessToken() {
        // 1. 从 SecurityContext 获取当前认证信息
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof OAuth2AuthenticationToken oauthToken) {
            // 2. 通过客户端注册ID和用户名加载已授权客户端（含 Token）
            OAuth2AuthorizedClient client = authorizedClientService.loadAuthorizedClient(
                    oauthToken.getAuthorizedClientRegistrationId(),  // 如 "messaging-client-oidc"
                    oauthToken.getName()                              // 用户名，如 "admin"
            );
            if (client != null) {
                // 3. 提取 Access Token 的原始字符串值
                OAuth2AccessToken accessToken = client.getAccessToken();
                return accessToken.getTokenValue();
            }
        }
        return null;
    }

    /**
     * 构建带 Bearer Token 认证的请求实体（无 Body，用于 GET/DELETE）
     * <p>设置请求头：{@code Authorization: Bearer {access_token}}
     */
    private HttpEntity<Void> createAuthEntity() {
        String token = getAccessToken();
        HttpHeaders headers = new HttpHeaders();
        // 自动添加 "Authorization: Bearer xxx" 头
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(headers);
    }

    /**
     * 构建带 Bearer Token 认证的请求实体（有 Body，用于 POST/PUT）
     * <p>设置请求头：{@code Authorization: Bearer {access_token}}，Body 为 JSON 序列化的对象。
     */
    private HttpEntity<Object> createAuthEntity(Object body) {
        String token = getAccessToken();
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(body, headers);
    }

    /**
     * 获取消息列表 — GET /api/messages
     * <p>需要 JWT 令牌中包含 {@code message.read} scope。
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getMessages() {
        HttpEntity<Void> entity = createAuthEntity();
        ResponseEntity<List> response = restTemplate.exchange(
                resourceServerBaseUrl + "/api/messages",
                HttpMethod.GET,
                entity,
                List.class
        );
        return (List<Map<String, Object>>) response.getBody();
    }

    /**
     * 创建消息 — POST /api/messages
     * <p>需要 JWT 令牌中包含 {@code message.write} scope。
     */
    public Boolean createMessage(Map<String, Object> message) {
        HttpEntity<Object> entity = createAuthEntity(message);
        ResponseEntity<Boolean> response = restTemplate.exchange(
                resourceServerBaseUrl + "/api/messages",
                HttpMethod.POST,
                entity,
                Boolean.class
        );
        return response.getBody();
    }

    /**
     * 获取当前用户信息 — GET /api/user/info
     * <p>从资源服务器获取 JWT 令牌对应用户的信息。
     * 需要 {@code profile} scope。
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getUserInfo() {
        HttpEntity<Void> entity = createAuthEntity();
        ResponseEntity<Map> response = restTemplate.exchange(
                resourceServerBaseUrl + "/api/user/info",
                HttpMethod.GET,
                entity,
                Map.class
        );
        return response.getBody();
    }
}
