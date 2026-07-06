package com.github.axinger.s7.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(PlcProperties.class)
public class PlcConfig {
}
