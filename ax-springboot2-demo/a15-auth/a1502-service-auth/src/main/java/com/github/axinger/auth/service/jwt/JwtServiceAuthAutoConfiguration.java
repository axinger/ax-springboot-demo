package com.github.axinger.auth.service.jwt;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * JWT 服务间认证自动配置
 *
 * <p>通过配置 {@code service.auth.jwt.enabled=true} 启用。</p>
 *
 * <p>自动注册：</p>
 * <ul>
 *   <li>{@link JwtServiceAuthUtil} — 工具类 Bean</li>
 *   <li>{@link JwtServiceInterceptor} — 服务端拦截器（B 服务自动鉴权）</li>
 * </ul>
 *
 * <p>客户端使用需手动创建 {@link JwtServiceClientInterceptor} 并加入 RestTemplate。</p>
 */
@Configuration
@EnableConfigurationProperties(JwtServiceAuthProperties.class)
@ConditionalOnProperty(prefix = "service.auth.jwt", name = "enabled", havingValue = "true", matchIfMissing = true)
public class JwtServiceAuthAutoConfiguration implements WebMvcConfigurer {

    private final JwtServiceAuthProperties properties;

    public JwtServiceAuthAutoConfiguration(JwtServiceAuthProperties properties) {
        this.properties = properties;
    }

    @Bean
    public JwtServiceAuthUtil jwtServiceAuthUtil() {
        return new JwtServiceAuthUtil(properties);
    }

    @Bean
    public JwtServiceInterceptor jwtServiceInterceptor(JwtServiceAuthUtil jwtServiceAuthUtil) {
        return new JwtServiceInterceptor(jwtServiceAuthUtil, properties);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 注册服务端拦截器，拦截内部服务接口（默认 /api/internal/** 或全部）
        registry.addInterceptor(jwtServiceInterceptor(jwtServiceAuthUtil()))
                .addPathPatterns(properties.getPathPatterns().toArray(new String[0]))
                .excludePathPatterns(properties.getExcludePathPatterns().toArray(new String[0]));
    }
}
