# custom-spring-boot-start-demo

演示模块，展示如何使用自定义 Starter，以及如何按需加载功能。

## 1. 引入依赖

只需引入一个 starter：

```xml
<dependency>
    <groupId>com.github.axinger</groupId>
    <artifactId>axinger-spring-boot-starter</artifactId>
</dependency>
```

## 2. 按需加载 —— 通过配置开关

在 `application.yml` 中控制启用/关闭：

```yaml
axinger:
  hello:
    enabled: true          # 启用 Hello 功能
  msg:
    enabled: false         # 关闭 Msg 功能，自动配置类不加载
```

**原理**：每个功能的自动配置类上使用 `@ConditionalOnProperty`，
当 `enabled=false` 时整个配置类跳过，Bean 不会注册到容器。

## 3. 覆盖默认实现

如果需要自定义实现，定义同类型 Bean 即可：

```java
@Configuration
public class HelloService2AutoConfiguration {
    @Bean
    public HelloService helloService() {
        return new HelloService2();  // 自定义实现
    }
}
```

由于 Starter 使用 `@ConditionalOnMissingBean`，自定义 Bean 自动替换默认实现。

## 4. 接口测试

| 接口 | 说明 |
|------|------|
| GET /status | 查看各功能加载状态 |
| GET /hello?name=jim | 调用 Hello 功能 |
| GET /msg&phone=138&content=测试 | 调用 Msg 功能（未启用时返回错误） |
