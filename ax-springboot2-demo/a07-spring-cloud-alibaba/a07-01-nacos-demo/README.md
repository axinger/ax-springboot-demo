# Nacos 配置中心 Demo — 知识点总结

## 一、Nacos 配置加载方式

### 1. 多配置文件加载（旧版写法，已废弃）

```yaml
# shared-configs：共享配置，所有应用都能加载
shared-configs:
  - data-id: mysql-dev.yaml
    group: PEARL_GROUP
    refresh: true   # 是否动态刷新，默认为false

# extension-configs：扩展配置，当前应用的额外配置
extension-configs:
  - data-id: mysql-dev.yaml
    group: PEARL_GROUP
    refresh: true
```

**优先级**：`extension-configs > shared-configs`，同类型内 `[0] < [1]`

### 2. 新版写法（推荐，Spring Cloud 2020.0.x+）

```yaml
spring:
  config:
    import:
      - optional:nacos:axinger-doc.yml
      - optional:nacos:axinger-filter.yml
```

- `optional:` 表示文件不存在时不报错
- 替代了 `shared-configs` 和 `extension-configs`

---

## 二、配置动态刷新的两种注解

### 1. `@Value` — 注入单个配置项

```java
@Value("${axinger.doc.title:#{null}}")
private String title;
```

- 支持默认值：`${key:defaultValue}` 或 `#{null}`
- 支持 SpEL 表达式

### 2. `@ConfigurationProperties` — 批量绑定前缀

```java
@Component
@ConfigurationProperties(prefix = "axinger.user")
public class SysUser {
    private String name;
    private Integer age;
}
```

- 将 `axinger.user.name`、`axinger.user.age` 自动绑定到字段
- 支持复杂类型：List、Map、嵌套对象

---

## 三、动态刷新机制对比

### `@RefreshScope` 方式（销毁重建）

```java
@Component
@RefreshScope
@ConfigurationProperties(prefix = "axinger.user1")
public class SysUser { ... }
```

**原理**：
1. Spring 生成 CGLIB/JDK 代理对象
2. 配置变更时，从缓存移除 Bean（销毁）
3. 下次访问代理时，触发重新创建 Bean

**代价**：
- 拿到的是代理对象，不是目标实例
- `@PostConstruct` 执行时机后移（懒加载）
- 序列化、AOP、单元测试有坑

### Nacos 官方链路（`@ConfigurationProperties` 无需 `@RefreshScope`）

```
Nacos 推送 → NacosContextRefresher → ContextRefresher.refresh()
  → 发布 EnvironmentChangeEvent
    → Spring Cloud 自动重绑 @ConfigurationProperties ✅
```

**结论**：`@ConfigurationProperties` 不加 `@RefreshScope` 也能自动刷新（Spring Cloud 原生能力）。

---

## 四、配置类注册方式对比（核心踩坑总结）

### 方式一：`@Component` + `@ConfigurationProperties` ✅

```java
@Component
@ConfigurationProperties(prefix = "axinger.user3")
public class SysUser3 { ... }
```

- 能注入 ✅
- 能 JSON 序列化返回前端 ✅
- 能动态刷新 ✅

### 方式二：`@Configuration` + `@ConfigurationProperties` ❌

```java
@Configuration        // 不要这样用！
@ConfigurationProperties(prefix = "axinger.user")
public class SysUser { ... }
```

- 能注入 ✅
- **JSON 序列化失败** ❌（`@Configuration` 被 CGLIB 增强，Jackson 无法序列化代理对象）
- 单独取属性可以：`sysUser.getName()` ✅

### 方式三：`@EnableConfigurationProperties` 注册 ✅（推荐）

```java
@Configuration
@EnableConfigurationProperties({SysUser3.class, SysUser5.class})
public class MyAutoConfig { }
```

```java
@ConfigurationProperties(prefix = "axinger.user5")
public class SysUser5 { ... }   // 不需要 @Component
```

- 集中管理，最推荐
- 不涉及 `@Configuration` 代理问题
- 能 JSON 序列化 ✅

### 方式四：`@Bean` + `@ConfigurationProperties`（工厂方法）✅

```java
@Configuration
public class MyAutoConfig {
    @Bean
    @ConfigurationProperties(prefix = "axinger.user4")
    public SysUser4 sysUser4() {
        return new SysUser4();
    }
}
```

- 能注入 ✅
- 能 JSON 序列化 ✅
- 适合第三方类或需要自定义构造逻辑

### 方式五：`@Component` + `@Value` ✅

```java
@Component
public class SysUser2 {
    @Value("${axinger.user2.name}")
    private String name;
    @Value("${axinger.user2.age}")
    private Integer age;
}
```

- 能注入 ✅
- 能 JSON 序列化 ✅
- 注意：不要同时加 `@Configuration`

---

## 五、`@Configuration` vs `@Component` 关键区别

| 特性 | `@Component` | `@Configuration` |
|---|---|---|
| 注册为 Bean | ✅ | ✅（本质是 `@Component` 派生） |
| 支持 `@Value` 注入 | ✅ | ✅ |
| 支持 `@ConfigurationProperties` | ✅ | ✅ |
| CGLIB 代理增强 | ❌ | ✅（生成子类代理） |
| Jackson JSON 序列化 | ✅ 正常 | ❌ 失败或返回空 |
| 用途 | 普通 Bean、配置绑定类 | 定义 `@Bean` 工厂方法的配置类 |

**结论**：配置属性绑定类**永远不要用 `@Configuration`**，用 `@Component` 或 `@EnableConfigurationProperties`。

---

## 六、`@PostConstruct` 与动态刷新的关系

```java
@Component
@RefreshScope
@ConfigurationProperties(prefix = "axinger.user1")
public class SysUser1 {
    private String fullName;

    @PostConstruct
    public void init() {
        this.fullName = name + " " + age;  // 只在初始化时执行一次
    }
}
```

**问题**：`@RefreshScope` 是懒加载的，`@PostConstruct` 在**首次访问**时才执行，不是启动时。

**注意**：即使配置刷新了，`@PostConstruct` 也不会重新执行（除非 Bean 被销毁重建）。`fullName` 不会随 `name`/`age` 自动更新。

**解决方案**：
- 去掉 `@PostConstruct`，将 `fullName` 改为实时计算的方法
- 或者在每次使用时重新计算

---

## 七、`Environment` 直接读取（永远实时）

```java
@Autowired
private Environment environment;

public void test() {
    String username = environment.getProperty("axinger.user.name", String.class);
}
```

- 直接从 Spring `Environment` 读取，**永远是最新的值**
- 不受 `@RefreshScope` 影响
- 适合需要实时获取最新配置的场景

---

## 八、Nacos 配置中心完整链路

```
Nacos 控制台修改配置并发布
  ↓
Nacos 客户端收到推送
  ↓
NacosContextRefresher 触发 RefreshEvent
  ↓
ContextRefresher.refresh()
  ↓
发布 EnvironmentChangeEvent
  ↓
Spring Cloud 内置机制：
  - 自动重绑 @ConfigurationProperties ✅
  - 更新 Environment 中的值 ✅
  - @Value 字段不会自动更新（需要 @RefreshScope 或自定义方案）
```

---

## 九、Demo 中的 SysUser 系列对比

| 类 | 注册方式 | 注入方式 | JSON 序列化 | 说明 |
|---|---|---|---|---|
| SysUser1 | `@Component` + `@Configuration` + `@RefreshScope` | `@ConfigurationProperties` | ❌ | `@Configuration` 导致序列化失败 |
| SysUser2 | `@Component` + `@Configuration` + `@RefreshScope` | `@Value` | ❌ | 同上，`@Configuration` 多余且有害 |
| SysUser3 | `@Component` + `@RefreshScope` | `@ConfigurationProperties` | ✅ | 正确写法 |
| SysUser4 | `@Bean` + `@ConfigurationProperties` | 工厂方法 | ✅ | 正确写法 |
| SysUser5 | `@EnableConfigurationProperties` 注册 | `@ConfigurationProperties` | ✅ | 最推荐 |
| SysUser6 | `@ConfigurationProperties` | 配置绑定 | ✅ | 通过 `@EnableConfigurationProperties` 注册 |

---

## 十、最佳实践总结

1. **配置绑定类用 `@ConfigurationProperties`，注册用 `@EnableConfigurationProperties`**
2. **永远不要在配置类上加 `@Configuration`**，会导致 JSON 序列化失败
3. **`@ConfigurationProperties` 不需要 `@RefreshScope`**，Spring Cloud 原生支持动态刷新
4. **`@Value` 需要 `@RefreshScope` 才能刷新**（或使用自定义的 `SpringValueAutoRefreshProcessor`）
5. **`@Value` 一定要写默认值**：`${key:defaultValue}`，避免配置删除时抛异常
6. **需要实时读取用 `Environment.getProperty()`**，永远返回最新值
7. **`@PostConstruct` 在 `@RefreshScope` 下是懒加载的**，注意执行时机
