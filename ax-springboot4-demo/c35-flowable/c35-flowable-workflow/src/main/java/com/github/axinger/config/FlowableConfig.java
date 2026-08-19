package com.github.axinger.config;

import com.github.axinger.identity.CompanyUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.common.engine.api.delegate.event.FlowableEngineEventType;
import org.flowable.common.engine.api.delegate.event.FlowableEventDispatcher;
import org.flowable.engine.RuntimeService;
import org.flowable.spring.SpringProcessEngineConfiguration;
import org.flowable.spring.boot.EngineConfigurationConfigurer;
import org.flowable.spring.boot.ProcessEngineServicesAutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Flowable 8.0 配置类
 * 配置自定义用户身份管理集成
 *
 * @author xing
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
@AutoConfigureBefore(ProcessEngineServicesAutoConfiguration.class)
public class FlowableConfig {

    private final CompanyUserService companyUserService;

    /**
     * 配置自定义用户身份管理
     * 将公司用户系统集成到 Flowable 中
     */
    @Bean
    public EngineConfigurationConfigurer<SpringProcessEngineConfiguration> customIdentityConfigurer() {
        return engineConfiguration -> {
            log.info("配置 Flowable 自定义用户身份管理");

            // 设置自定义用户ID模式
            engineConfiguration.setUserIdGenerator(() -> {
                // 这里可以从安全上下文获取当前用户ID
                String currentUserId = com.github.axinger.util.SecurityUtils.getCurrentUserId();
                return currentUserId != null ? currentUserId : "admin";
            });
        };
    }
}
