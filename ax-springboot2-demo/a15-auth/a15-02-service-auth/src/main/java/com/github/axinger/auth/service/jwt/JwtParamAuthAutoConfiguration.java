package com.github.axinger.auth.service.jwt;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * JWT 参数签名认证自动配置
 *
 * <p>与 {@link JwtServiceAuthAutoConfiguration} 互斥，通过配置项区分：</p>
 * <ul>
 *   <li>{@code service.auth.jwt.mode = identity} → 只做身份认证（默认）</li>
 *   <li>{@code service.auth.jwt.mode = param} → 参数放入 JWT（防篡改）</li>
 * </ul>
 */
@Configuration
@EnableConfigurationProperties(JwtServiceAuthProperties.class)
@ConditionalOnProperty(prefix = "service.auth.jwt", name = "mode", havingValue = "param", matchIfMissing = false)
public class JwtParamAuthAutoConfiguration implements WebMvcConfigurer {

    private final JwtServiceAuthProperties properties;

    public JwtParamAuthAutoConfiguration(JwtServiceAuthProperties properties) {
        this.properties = properties;
    }

    @Bean
    public JwtParamAuthUtil jwtParamAuthUtil() {
        return new JwtParamAuthUtil(properties);
    }

    @Bean
    public JwtParamInterceptor jwtParamInterceptor(JwtParamAuthUtil jwtParamAuthUtil) {
        return new JwtParamInterceptor(jwtParamAuthUtil, properties);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtParamInterceptor(jwtParamAuthUtil()))
                .addPathPatterns(properties.getPathPatterns().toArray(new String[0]))
                .excludePathPatterns(properties.getExcludePathPatterns().toArray(new String[0]));
    }
}
