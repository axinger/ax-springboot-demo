# axinger-msg

Msg（消息发送）功能自动配置模块，演示按功能拆分的 autoconfigure 子模块。

## 模块说明

| 组件 | 类 | 说明 |
|------|------|------|
| 配置属性类 | `MsgProperties` | 绑定 `axinger.msg` 前缀的配置 |
| 业务接口 | `MsgService` | 定义消息发送功能，保持纯净 |
| 默认实现 | `MsgServiceImpl` | 业务接口的默认实现 |
| 自动配置类 | `MsgAutoConfiguration` | 核心枢纽，将业务类注册到 Spring 容器 |

## 使用方式

```yaml
axinger:
  msg:
    enabled: true                  # 开关
    apiUrl: https://sms.example.com/send
    appKey: your-app-key
    signName: 阿星演示
```

注入使用：

```java
@Autowired
private MsgService msgService;
```

## 关键设计

- **@ConditionalOnProperty**：通过 `axinger.msg.enabled` 控制是否加载
- **@ConditionalOnMissingBean**：允许使用者自定义 Bean 覆盖默认实现
