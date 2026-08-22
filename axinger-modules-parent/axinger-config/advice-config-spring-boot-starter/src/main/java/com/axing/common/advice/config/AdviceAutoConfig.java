package com.axing.common.advice.config;

import com.axing.common.advice.bean.AdviceProperties;
import com.axing.common.advice.exception.GlobalException;
import com.axing.common.advice.response.GlobalResponse;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import javax.servlet.http.HttpServletRequest;

@AutoConfiguration
@EnableConfigurationProperties(AdviceProperties.class)
// @PropertySource(value = "classpath:axing.advice.dispose.properties", encoding = "UTF-8")
public class AdviceAutoConfig {

    @Bean
    public GlobalException globalException(AdviceProperties adviceProperties, HttpServletRequest request) {
        return new GlobalException(adviceProperties, request);
    }

    @Bean
    public GlobalResponse globalResponse(AdviceProperties adviceProperties) {
        return new GlobalResponse(adviceProperties);
    }

}
