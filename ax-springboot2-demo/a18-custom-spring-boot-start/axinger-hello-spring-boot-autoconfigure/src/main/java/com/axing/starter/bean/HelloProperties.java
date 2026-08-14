package com.axing.starter.bean;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "axinger.hello")
public class HelloProperties {

    /**
     * 是否启用 Hello 功能，默认 true
     * 使用者可通过 axinger.hello.enabled=false 关闭此功能
     */
    private boolean enabled = true;

    /**
     * 自定义前缀
     */
    private String prefix = "前缀";

    /**
     * 自定义后缀
     */
    private String suffix = "后缀";

    private String name = "axing";

    private Integer age = 12;

}
