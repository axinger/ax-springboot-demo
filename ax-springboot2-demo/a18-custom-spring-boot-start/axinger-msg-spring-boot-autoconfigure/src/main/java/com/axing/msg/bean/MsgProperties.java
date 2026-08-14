package com.axing.msg.bean;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "axinger.msg")
public class MsgProperties {

    /**
     * 是否启用 Msg 功能，默认 true
     * 使用者可通过 axinger.msg.enabled=false 关闭此功能
     */
    private boolean enabled = true;

    /**
     * 短信平台 API 地址
     */
    private String apiUrl = "https://sms.example.com/send";

    /**
     * 短信平台 AppKey
     */
    private String appKey = "default-app-key";

    /**
     * 短信签名
     */
    private String signName = "阿星演示";

}
