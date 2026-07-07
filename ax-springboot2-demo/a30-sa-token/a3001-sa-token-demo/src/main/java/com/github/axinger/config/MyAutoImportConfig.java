package com.github.axinger.config;

import com.github.axinger.model.properties.AuthConfigProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(value = {
        AuthConfigProperties.class
})
public class MyAutoImportConfig {

}
