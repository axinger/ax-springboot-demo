package com.github.axinger.config;

import com.github.axinger.model.bean.SysUser3;
import com.github.axinger.model.bean.SysUser4;
import com.github.axinger.model.bean.SysUser5;
import com.github.axinger.model.bean.SysUser6;
import com.github.axinger.model.properties.DocInfoProperties;
import com.github.axinger.model.properties.FilterProperties;
import org.springframework.boot.autoconfigure.mail.MailProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
//@RefreshScope // 支持nacos的动态刷新功能
@EnableConfigurationProperties({
        SysUser3.class,
        SysUser5.class,
        SysUser6.class,
        MailProperties.class,
        DocInfoProperties.class,
        FilterProperties.class,
})
public class MyAutoConfig {


    @Bean
//    @RefreshScope 必须在bean中定义
    @ConfigurationProperties(prefix = "axinger.user4")
    public SysUser4 sysUser4() {
        return new SysUser4();
    }


//    @Bean
//    public JavaMailSender javaMailSender() {
//        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
//        return mailSender;
//    }
}
