# axinger-hello

Hello 功能自动配置模块，演示按功能拆分的 autoconfigure 子模块。

## 模块说明

| 组件 | 类 | 说明 |
|------|------|------|
| 配置属性类 | `HelloProperties` | 绑定 `axinger.hello` 前缀的配置，提供默认值 |
| 业务接口 | `HelloService` | 定义核心功能，保持纯净无 Spring 依赖 |
| 默认实现 | `HelloServiceImpl` | 业务接口的默认实现 |
| 自动配置类 | `HelloServiceAutoConfiguration` | 核心枢纽，将业务类注册到 Spring 容器 |

## 使用方式

使用者通过 starter 引入，在 application.yml 中配置：

```yaml
axinger:
  hello:
    enabled: true       # 开关，默认 true
    prefix: 前缀
    suffix: 后缀
    name: axing
    age: 12
```

注入使用：

```java
@Autowired
private HelloService helloService;
```

## 关键设计

- **@ConditionalOnProperty**：通过 `axinger.hello.enabled` 控制是否加载
- **@ConditionalOnMissingBean**：允许使用者自定义 Bean 覆盖默认实现
- 保持 `HelloServiceImpl` 纯净，不依赖 Spring 注解
