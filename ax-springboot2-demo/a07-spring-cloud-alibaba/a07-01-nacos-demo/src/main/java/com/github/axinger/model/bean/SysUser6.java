package com.github.axinger.model.bean;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Slf4j
@Data
// @RefreshScope// 去除 RefreshScope, ConfigurationProperties可以实时刷新
@NoArgsConstructor
@AllArgsConstructor
@ConfigurationProperties(prefix = "axinger.user6")
public class SysUser6 {
    private String name;
    private Integer age;
}
