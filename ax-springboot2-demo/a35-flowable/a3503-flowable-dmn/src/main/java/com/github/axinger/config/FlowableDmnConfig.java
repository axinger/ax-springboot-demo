package com.github.axinger.config;

import org.flowable.dmn.spring.SpringDmnEngineConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;

/**
 * Flowable DMN 决策引擎配置
 *
 * 作用:
 * 1. 配置 DMN 引擎的部署资源目录
 * 2. 启用 DMN 引擎的自动部署
 */
@Configuration
public class FlowableDmnConfig {

    @Autowired
    private SpringDmnEngineConfiguration springDmnEngineConfiguration;

    // Flowable 6.8.0 通过 application.yml 中的 flowable.dmn.deployment-resources 配置自动部署
    // 这里可以添加额外的自定义配置
}
