package com.axing.common.util.jwt;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;

/**
 * 初始化 JwtHelper 中的静态配置项，使签名密钥和过期时间可从配置文件读取。
 */
@Component
public class JwtConfig {

    @Value("${axing.jwt.sign-key:abc123}")
    private String signKey;

    @Value("${axing.jwt.token-expires:86400}")
    private long tokenExpires;

    @PostConstruct
    public void init() {
        JwtHelper.signKey = this.signKey;
        JwtHelper.tokenExpires = this.tokenExpires;
    }
}
