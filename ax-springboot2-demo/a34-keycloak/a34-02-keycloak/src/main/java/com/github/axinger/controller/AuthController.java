package com.github.axinger.controller;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.KeycloakPrincipal;
import org.keycloak.representations.AccessToken;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.security.Principal;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 认证接口：提供登录、登出、Token 信息查询
 */
@RestController
@RequestMapping("/auth")
@Slf4j
public class AuthController {

    @Value("${keycloak.auth-server-url}")
    private String authServerUrl;

    @Value("${keycloak.realm}")
    private String realm;

    @Value("${keycloak.resource}")
    private String clientId;

    private final RestTemplate restTemplate = new RestTemplate();

    /**
     * 程序化登录（Password Grant）
     */
    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody LoginRequest request) {
        Map<String, Object> result = new HashMap<>();
        try {
            String tokenUrl = String.format("%s/realms/%s/protocol/openid-connect/token",
                    authServerUrl, realm);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
            formData.add("grant_type", "password");
            formData.add("client_id", clientId);
            formData.add("username", request.getUsername());
            formData.add("password", request.getPassword());

            HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(formData, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(tokenUrl, entity, Map.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                result.put("code", 200);
                result.put("msg", "登录成功");
                result.put("data", response.getBody());
                log.info("用户 {} 通过 Password Grant 登录成功", request.getUsername());
            } else {
                result.put("code", 500);
                result.put("msg", "登录失败");
            }
        } catch (Exception e) {
            result.put("code", 401);
            result.put("msg", "用户名或密码错误");
            log.warn("登录失败: {} - {}", request.getUsername(), e.getMessage());
        }
        return result;
    }

    /**
     * 查询登录状态
     */
    @GetMapping("/isLogin")
    public Map<String, Object> isLogin(Principal principal) {
        Map<String, Object> result = new HashMap<>();
        if (principal instanceof KeycloakPrincipal) {
            AccessToken accessToken = ((KeycloakPrincipal<?>) principal).getKeycloakSecurityContext().getToken();
            result.put("code", 200);
            result.put("msg", "已登录");
            result.put("data", Map.of(
                    "username", accessToken.getPreferredUsername(),
                    "roles", accessToken.getRealmAccess().getRoles()
            ));
        } else {
            result.put("code", 401);
            result.put("msg", "未登录");
        }
        return result;
    }

    /**
     * 查询 Token 信息
     */
    @GetMapping("/tokenInfo")
    public Map<String, Object> tokenInfo(Principal principal) {
        Map<String, Object> result = new HashMap<>();
        if (principal instanceof KeycloakPrincipal) {
            AccessToken accessToken = ((KeycloakPrincipal<?>) principal).getKeycloakSecurityContext().getToken();
            Set<String> roles = accessToken.getRealmAccess().getRoles();

            result.put("code", 200);
            result.put("data", Map.of(
                    "username", accessToken.getPreferredUsername(),
                    "email", accessToken.getEmail(),
                    "name", accessToken.getName(),
                    "roles", roles,
                    "expiresAt", accessToken.getExp(),
                    "issuedAt", accessToken.getIssuedAt()
            ));
        } else {
            result.put("code", 401);
            result.put("msg", "未登录");
        }
        return result;
    }

    /**
     * 登出
     */
    @PostMapping("/logout")
    public Map<String, Object> logout(Principal principal) {
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("msg", "登出成功");
        return result;
    }

    /**
     * Keycloak 完整登出 URL（单点登出 SLO）
     */
    @GetMapping("/logoutUrl")
    public Map<String, Object> logoutUrl() {
        String logoutUrl = String.format(
                "%s/realms/%s/protocol/openid-connect/logout?post_logout_redirect_uri=http://localhost:13402/",
                authServerUrl, realm);
        return Map.of("code", 200, "data", Map.of("logoutUrl", logoutUrl));
    }

    @Data
    public static class LoginRequest {
        private String username;
        private String password;
    }
}
