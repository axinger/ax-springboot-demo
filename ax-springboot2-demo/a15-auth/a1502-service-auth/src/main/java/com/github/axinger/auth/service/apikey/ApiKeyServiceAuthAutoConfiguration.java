package com.github.axinger.auth.service.apikey;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * API Key 服务间认证自动配置
 *
 * <p>通过配置 {@code service.auth.api-key.enabled=true} 启用。</p>
 */
@Configuration
@EnableConfigurationProperties(ApiKeyServiceAuthProperties.class)
@ConditionalOnProperty(prefix = "service.auth.api-key", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ApiKeyServiceAuthAutoConfiguration implements WebMvcConfigurer {

    private final ApiKeyServiceAuthProperties properties;

    public ApiKeyServiceAuthAutoConfiguration(ApiKeyServiceAuthProperties properties) {
        this.properties = properties;
    }

    @Bean
    public ApiKeyServiceAuthUtil apiKeyServiceAuthUtil() {
        return new ApiKeyServiceAuthUtil(properties);
    }

    @Bean
    public ApiKeyServiceInterceptor apiKeyServiceInterceptor(ApiKeyServiceAuthUtil authUtil) {
        return new ApiKeyServiceInterceptor(authUtil, properties);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(apiKeyServiceInterceptor(apiKeyServiceAuthUtil()))
                .addPathPatterns(properties.getPathPatterns().toArray(new String[0]))
                .excludePathPatterns(properties.getExcludePathPatterns().toArray(new String[0]));
    }
}
