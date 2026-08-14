package com.axing.msg.auto;


import com.axing.msg.bean.MsgProperties;
import com.axing.msg.service.MsgService;
import com.axing.msg.service.impl.MsgServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@EnableConfigurationProperties(MsgProperties.class)
// 通过配置 axinger.msg.enabled=false 可关闭整个 Msg 功能
@ConditionalOnProperty(prefix = "axinger.msg", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MsgAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(MsgService.class)
    public MsgService msgService(MsgProperties msgProperties) {
        MsgService msgService = new MsgServiceImpl(msgProperties);
        log.info("加载自定义 MsgService={}", msgService);
        return msgService;
    }

}
