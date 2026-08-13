package com.github.axinger.api.payment.config;

import cn.dev33.satoken.sign.SaSignManager;
import cn.dev33.satoken.sign.config.SaSignConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.LinkedHashMap;
import java.util.Map;


@Slf4j
@Component
public class SaTokenConfig {

    /**
     * 【Spring Boot 2.x 手动注入 sign-many 配置】
     * sa-token-spring-boot-starter (boot2版) 不包含 SaSignBeanInject 自动配置，
     * 需要手动将 sign-many 配置注入到 SaSignManager。
     */
    @Value("${sa-token.sign-many.xm-shop.secret-key:}")
    private String xmShopSecretKey;

    @Value("${sa-token.sign-many.xm-shop.digest-algo:md5}")
    private String xmShopDigestAlgo;

    @PostConstruct
    public void initSaSignMany() {
        if (xmShopSecretKey != null && !xmShopSecretKey.isEmpty()) {
            Map<String, SaSignConfig> signMany = new LinkedHashMap<>();
            SaSignConfig xmShopConfig = new SaSignConfig();
            xmShopConfig.setSecretKey(xmShopSecretKey);
            xmShopConfig.setDigestAlgo(xmShopDigestAlgo);
            signMany.put("xm-shop", xmShopConfig);
            SaSignManager.setSignMany(signMany);
            log.info("Sa-Token sign-many 已手动注入: xm-shop, algo={}", xmShopDigestAlgo);
        }
    }
}
