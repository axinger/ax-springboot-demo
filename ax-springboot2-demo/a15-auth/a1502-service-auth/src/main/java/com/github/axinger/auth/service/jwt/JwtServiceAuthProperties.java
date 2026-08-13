package com.github.axinger.auth.service.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT 服务间认证配置项
 *
 * <p>两个服务必须配置相同的 secret，且 issuer 需对应对方信任的签发者。</p>
 *
 * <pre>{@code
 * # application.yml
 * service:
 *   auth:
 *     jwt:
 *       secret: "your-256-bit-secret-your-256-bit-secret"  # 至少 32 字节
 *       issuer: "order-service"          # 本服务标识（签发者）
 *       audience: "user-service"         # 目标服务标识（接收方）
 *       expire-seconds: 300             # Token 有效期（秒）
 *       header-name: "X-Service-Token"  # 请求头名称
 *       enabled: true
 * }</pre>
 */
@ConfigurationProperties(prefix = "service.auth.jwt")
public class JwtServiceAuthProperties {

    /** 是否启用 JWT 服务间认证 */
    private boolean enabled = true;

    /** 认证模式：identity=只认证身份（参数在 Body/Query 中传递）；param=参数放入 JWT Payload（防篡改） */
    private String mode = "identity";

    /** 共享密钥（HS256），两服务必须一致 */
    private String secret = "default-service-auth-secret-key-must-be-changed";

    /** 签发者标识（本服务名称） */
    private String issuer;

    /** 接收方标识（目标服务名称） */
    private String audience;

    /** Token 有效期（秒），默认 5 分钟 */
    private long expireSeconds = 300;

    /** 请求头名称 */
    private String headerName = "X-Service-Token";

    /** 需要认证的路径模式 */
    private java.util.List<String> pathPatterns = java.util.Collections.singletonList("/api/internal/**");

    /** 排除认证的路径模式 */
    private java.util.List<String> excludePathPatterns = java.util.Collections.emptyList();

    // ---- getter / setter ----

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public String getAudience() {
        return audience;
    }

    public void setAudience(String audience) {
        this.audience = audience;
    }

    public long getExpireSeconds() {
        return expireSeconds;
    }

    public void setExpireSeconds(long expireSeconds) {
        this.expireSeconds = expireSeconds;
    }

    public String getHeaderName() {
        return headerName;
    }

    public void setHeaderName(String headerName) {
        this.headerName = headerName;
    }

    public java.util.List<String> getPathPatterns() {
        return pathPatterns;
    }

    public void setPathPatterns(java.util.List<String> pathPatterns) {
        this.pathPatterns = pathPatterns;
    }

    public java.util.List<String> getExcludePathPatterns() {
        return excludePathPatterns;
    }

    public void setExcludePathPatterns(java.util.List<String> excludePathPatterns) {
        this.excludePathPatterns = excludePathPatterns;
    }
}
