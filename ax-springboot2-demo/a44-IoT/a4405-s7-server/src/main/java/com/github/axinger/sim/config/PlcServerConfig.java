package com.github.axinger.sim.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * S7 服务端配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "plc-server")
public class PlcServerConfig {

    /** S7 协议端口（标准 S7 端口 102） */
    private int s7Port = 102;

    /** 机架号 */
    private int rack = 0;

    /** 槽号 */
    private int slot = 1;
}
