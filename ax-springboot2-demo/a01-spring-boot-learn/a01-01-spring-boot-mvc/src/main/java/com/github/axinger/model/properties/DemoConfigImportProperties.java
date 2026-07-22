package com.github.axinger.model.properties;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;

import java.util.List;

/**
 * spring.config.import 外部文件加载演示
 * 配置通过 spring.config.import 引入的独立 YAML 文件加载
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@ConfigurationProperties(prefix = "demo.config")
public class DemoConfigImportProperties {
    private String username;
    private String password;
    private List<String> tip;
//    private List<Dog> dog;

//    @Data
//    @AllArgsConstructor
//    @NoArgsConstructor
//    public static class Dog {
//        private String name = "dog";
//    }

    /**

     Spring Boot 运行时绑定属性只需要 setter，所以 all-switch、whitelist-switch、whitelist 都能正常注入。
     但 IDEA 的 YAML 提示依赖 spring-configuration-metadata.json，而 WhitelistItem 不是当前 @ConfigurationProperties 类的内部类，注解处理器默认不会递归展开它的字段，
     因此元数据里只有 duty.goal.pai.monthly-score-span-show 本身，没有 .all-switch 等子属性，IDEA 就标黄提示无法解析。
     */
    @NestedConfigurationProperty
    private List<DemoConfigDog> dog;


}
