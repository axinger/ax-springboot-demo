package com.github.axinger.auth.service.apikey;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Collections;
import java.util.List;

/**
 * API Key 服务间认证配置项
 *
 * <p>每个调用方服务分配一对 apiKey + apiSecret，服务端存储并校验。</p>
 *
 * <pre>{@code
 * # application.yml（B 服务端配置）
 * service:
 *   auth:
 *     api-key:
 *       enabled: true
 *       header-api-key: "X-Api-Key"
 *       header-timestamp: "X-Timestamp"
 *       header-signature: "X-Signature"
 *       timestamp-tolerance: 300    # 时间戳容差（秒），防重放
 *       # 信任的调用方列表（生产环境应存 DB/Vault）
 *       trusted-services:
 *         - key: "order-service-key-001"
 *           secret: "order-service-secret-001"
 *           name: "订单服务"
 *         - key: "inventory-service-key-001"
 *           secret: "inventory-service-secret-001"
 *           name: "库存服务"
 * }</pre>
 */
@ConfigurationProperties(prefix = "service.auth.api-key")
public class ApiKeyServiceAuthProperties {

    /** 是否启用 API Key 服务间认证 */
    private boolean enabled = true;

    /** API Key 请求头 */
    private String headerApiKey = "X-Api-Key";

    /** 时间戳请求头 */
    private String headerTimestamp = "X-Timestamp";

    /** 签名请求头 */
    private String headerSignature = "X-Signature";

    /** 时间戳容差（秒），默认 5 分钟 */
    private long timestampTolerance = 300;

    /** 信任的调用方列表 */
    private List<TrustedService> trustedServices = Collections.emptyList();

    /** 需要认证的路径模式 */
    private List<String> pathPatterns = Collections.singletonList("/api/internal/**");

    /** 排除认证的路径模式 */
    private List<String> excludePathPatterns = Collections.emptyList();

    // ---- 内部类：信任的服务 ----

    public static class TrustedService {
        /** API Key（公开标识） */
        private String key;
        /** API Secret（私密密钥，仅双方知晓） */
        private String secret;
        /** 服务名称 */
        private String name;

        public String getKey() { return key; }
        public void setKey(String key) { this.key = key; }
        public String getSecret() { return secret; }
        public void setSecret(String secret) { this.secret = secret; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }

    // ---- getter / setter ----

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public String getHeaderApiKey() { return headerApiKey; }
    public void setHeaderApiKey(String headerApiKey) { this.headerApiKey = headerApiKey; }

    public String getHeaderTimestamp() { return headerTimestamp; }
    public void setHeaderTimestamp(String headerTimestamp) { this.headerTimestamp = headerTimestamp; }

    public String getHeaderSignature() { return headerSignature; }
    public void setHeaderSignature(String headerSignature) { this.headerSignature = headerSignature; }

    public long getTimestampTolerance() { return timestampTolerance; }
    public void setTimestampTolerance(long timestampTolerance) { this.timestampTolerance = timestampTolerance; }

    public List<TrustedService> getTrustedServices() { return trustedServices; }
    public void setTrustedServices(List<TrustedService> trustedServices) { this.trustedServices = trustedServices; }

    public List<String> getPathPatterns() { return pathPatterns; }
    public void setPathPatterns(List<String> pathPatterns) { this.pathPatterns = pathPatterns; }

    public List<String> getExcludePathPatterns() { return excludePathPatterns; }
    public void setExcludePathPatterns(List<String> excludePathPatterns) { this.excludePathPatterns = excludePathPatterns; }
}
