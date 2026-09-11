# Mockito 常用注解与 API 速查清单

> 基于 JUnit 5 + Mockito 5，覆盖单元测试中最高频使用的注解、Mock 创建、行为定义、验证与高级技巧。

---

## 一、基础注解速查

### 1.1 @ExtendWith(MockitoExtension.class)

JUnit 5 扩展，用于桥接 Mockito 框架。必须放在测试类上，负责管理 `@Mock` / `@Spy` / `@Captor` 等注解的生命周期。

```java
@ExtendWith(MockitoExtension.class)
class UserServiceTest { ... }
```

> **提示**：Mockito 5+ 可省略此注解，直接使用 `@Mock` / `@InjectMocks`（自动注册）。但显式声明更清晰，推荐保留。

---

### 1.2 @Mock

创建一个模拟对象（Fake Object），所有方法默认返回 `null`（引用类型）或基础类型默认值（`0` / `false`）。

```java
@Mock
private UserRepository userRepository;

@Mock
private PaymentService paymentService;
```

> **注意**：`@Mock` 创建的对象**不在 Spring 容器中**，仅在当前测试类内有效。

---

### 1.3 @InjectMocks

自动实例化被测类（SUT），并尝试将同类的 `@Mock` / `@Spy` 对象注入进去。

注入优先级：**构造器注入 > Setter 注入 > 字段注入**

```java
@Mock
private UserRepository userRepository;

@Mock
private EmailService emailService;

@InjectMocks
private UserService userService;  // 自动将 userRepository 和 emailService 注入
```

---

### 1.4 @Spy

创建一个真实对象的"间谍"（部分 Mock），可以调用真实方法，也可以对特定方法打桩或验证。

```java
@Spy
private List<String> spyList = new ArrayList<>();

@Test
void spyExample() {
    spyList.add("A");           // 调用真实方法
    spyList.add("B");

    when(spyList.size()).thenReturn(999);  // 对特定方法打桩
    assertEquals(999, spyList.size());     // 返回打桩值
    verify(spyList).add("A");              // 验证交互
}
```

---

### 1.5 @Captor

创建 ArgumentCaptor，用于捕获传递给 Mock 方法的参数。

```java
@Captor
private ArgumentCaptor<User> userCaptor;

@Test
void captorExample() {
    userService.register(new User("张三"));

    verify(userRepository).save(userCaptor.capture());

    User captured = userCaptor.getValue();
    assertEquals("张三", captured.getName());
    assertEquals("zhangsan@example.com", captured.getEmail());
}
```

---

### 1.6 @MockBean（SpringBootTest 专用）

在 `@SpringBootTest` 中替换容器中的真实 Bean 为 Mock 对象。

```java
@SpringBootTest
class UserServiceIntegrationTest {

    @MockBean
    private UserRepository userRepository;  // 替换容器中的真实 Bean

    @Autowired
    private UserService userService;

    @Test
    void mockBeanExample() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(new User("张三")));

        User user = userService.getUserById(1L);
        assertEquals("张三", user.getName());
    }
}
```

> **区别**：`@Mock` 是纯 Mockito 的，不启动 Spring 容器；`@MockBean` 是 Spring 的，在容器中替换 Bean。

---

## 二、行为定义（When-Then 链）

### 2.1 基本打桩：thenReturn

```java
when(userRepository.findById(1L)).thenReturn(Optional.of(new User("张三")));
```

### 2.2 条件返回：thenAnswer

```java
when(userRepository.findById(anyLong())).thenAnswer(invocation -> {
    Long id = invocation.getArgument(0);
    return id == 1L ? Optional.of(new User("张三")) : Optional.empty();
});
```

### 2.3 抛出异常：thenThrow

```java
when(paymentService.pay(any())).thenThrow(new PaymentException("支付失败"));
```

### 2.4 链式返回：thenReturn 多个值

```java
when(userRepository.findById(anyLong())).thenReturn(Optional.empty(), Optional.of(new User("张三")));
// 第一次调用返回 empty，第二次调用返回 of("张三")
```

### 2.5 doThrow / doAnswer / doNothing（当方法为 void 或 final 时）

```java
// void 方法抛异常
doThrow(new RuntimeException("删除失败")).when(userRepository).deleteById(1L);

// void 方法无操作
doNothing().when(userRepository).deleteById(1L);

// 链式 void 方法
doThrow(new RuntimeException()).doNothing().when(userRepository).deleteById(1L);
// 第一次调用抛异常，第二次调用正常
```

---

## 三、验证（Verify）

### 3.1 基本验证：是否被调用

```java
verify(userRepository).findById(1L);              // 至少调用一次
verify(userRepository, times(1)).findById(1L);    // 恰好调用 1 次
verify(userRepository, never()).deleteById(1L);   // 从未被调用
verify(userRepository, atLeast(2)).save(any());   // 至少调用 2 次
verify(userRepository, atMost(3)).save(any());    // 最多调用 3 次
```

### 3.2 验证调用顺序（InOrder）

```java
InOrder inOrder = inOrder(userRepository, emailService);

userService.register(new User("张三"));

inOrder.verify(userRepository).save(any(User.class));
inOrder.verify(emailService).sendWelcomeEmail(anyString());
```

### 3.3 验证无多余交互

```java
verifyNoMoreInteractions(userRepository);  // 验证没有多余的调用
verifyZeroInteractions(userRepository);    // 验证从未被调用（同 never）
```

---

## 四、参数匹配器（Matchers）

### 4.1 常用匹配器

| 匹配器 | 说明 |
|--------|------|
| `any()` | 匹配任意类型（任意参数） |
| `anyString()` | 匹配任意 String |
| `anyLong()` | 匹配任意 Long |
| `anyInt()` | 匹配任意 Integer |
| `anyList()` | 匹配任意 List |
| `any(Map.class)` | 匹配指定类型的任意对象 |
| `eq(value)` | 精确匹配（用于混合匹配时） |
| `argThat(predicate)` | 自定义匹配逻辑 |
| `notNull()` | 匹配非 null |
| `isNull()` | 匹配 null |

### 4.2 使用示例

```java
// 基本匹配
when(userRepository.findByName(eq("张三"))).thenReturn(Collections.emptyList());

// 自定义匹配
when(userRepository.findByAge(argThat(age -> age > 18))).thenReturn(true);

// 多个参数混合
when(emailService.send(eq("admin@example.com"), anyString())).thenReturn(true);
```

> **注意**：`eq()` 只在混合使用精确值和匹配器时需要，纯 `any()` 不需要包 `eq()`。

---

## 五、高级技巧

### 5.1 部分 Mock（Spy + when）

```java
@Spy
private HttpClient httpClient = new HttpClient();

@Test
void spyPartialMock() {
    // 调用真实方法
    httpClient.get("http://api.example.com/health");

    // 对特定方法打桩
    when(httpClient.get("http://api.example.com/data")).thenThrow(new IOException());

    verify(httpClient).get("http://api.example.com/health");
}
```

### 5.2 重置 Mock（谨慎使用）

```java
@Mock
private UserRepository userRepository;

@Test
void resetExample() {
    when(userRepository.findById(1L)).thenReturn(Optional.of(new User("A")));
    verify(userRepository).findById(1L);

    reset(userRepository);  // 重置所有打桩和验证记录

    // 此时 findById 不再返回 "A"，且之前的验证记录被清除
}
```

> **警告**：`reset()` 应尽量避免使用，它通常意味着测试设计有问题。更好的做法是在每个 `@Test` 方法中重新定义行为。

### 5.3 捕获方法参数并断言

```java
@Captor
private ArgumentCaptor<Notification> captor;

@Test
void captureAndAssert() {
    userService.notifyAll("系统维护通知");

    verify(notificationService, atLeastOnce()).send(captor.capture());

    List<Notification> notifications = captor.getAllValues();
    assertEquals(2, notifications.size());
    assertThat(notifications).extracting(Notification::getTitle)
            .contains("系统维护通知");
}
```

### 5.4 链式调用 Mock

```java
@Mock
private EntityManager entityManager;

@Test
void chainCallMock() {
    when(entityManager.createQuery(anyString())).thenReturn(mock(Query.class));
    when(entityManager.getCriteriaBuilder()).thenReturn(mock(CriteriaBuilder.class));

    // 需要为链式调用的每一步都打桩
}
```

### 5.5 静态方法 Mock（Mockito 3.4+）

```java
try (MockedStatic<TimeUtils> mocked = mockStatic(TimeUtils.class)) {
    mocked.when(TimeUtils::now).thenReturn(ZonedDateTime.now());

    assertEquals(ZonedDateTime.now(), TimeUtils.now());

    mocked.verify(TimeUtils::now);
}
```

### 5.6 构造器 Mock（Mockito 3.4+）

```java
try (MockedConstruction<HttpClient> mocked = mockConstruction(HttpClient.class)) {
    new ApiService().connect();

    verify(mocked.constructed().get(0)).connect();
}
```

---

## 六、常用注解与 API 速查表

| 注解 / API | 用途 | 使用场景 |
|-----------|------|---------|
| `@Mock` | 创建 Mock 对象 | 替换依赖，纯单元测试 |
| `@Spy` | 创建间谍对象 | 部分 Mock，保留部分真实行为 |
| `@InjectMocks` | 注入 Mock 到被测类 | 自动注入依赖 |
| `@Captor` | 创建 ArgumentCaptor | 捕获方法参数 |
| `@MockBean` | Spring 容器 Mock Bean | 集成测试中替换 Bean |
| `when().thenReturn()` | 定义返回值 | 基本打桩 |
| `when().thenThrow()` | 定义抛异常 | 异常路径测试 |
| `when().thenAnswer()` | 动态返回值 | 复杂逻辑返回 |
| `doThrow().when()` | void 方法抛异常 | void 方法打桩 |
| `doNothing().when()` | void 方法无操作 | void 方法打桩 |
| `verify()` | 验证方法调用 | 确认交互发生 |
| `inOrder()` | 验证调用顺序 | 有序交互验证 |
| `any()` / `eq()` | 参数匹配器 | 灵活匹配参数 |
| `ArgumentCaptor` | 捕获参数值 | 断言传入的参数 |
| `reset()` | 重置 Mock | 不推荐，谨慎使用 |
| `mockStatic()` | Mock 静态方法 | 测试静态工具类 |
| `mockConstruction()` | Mock 构造器 | 测试 new 调用 |

---

## 七、常见陷阱与最佳实践

### 7.1 常见陷阱

| 陷阱 | 说明 | 解决方案 |
|------|------|---------|
| `NullPointerException` | `@Mock` 对象忘记打桩就调用 | 对每个 Mock 方法都定义行为 |
| `UnnecessaryStubbingException` | 打了桩但从未调用 | 使用 `@MockitoSettings(strictness = Strictness.WARN)` 或清理无用桩 |
| `MissingMethodInvocationException` | `when()` 外调用 Mock 方法 | 确保 `when()` 和 `thenReturn()` 在同一行 |
| `NotAMockException` | 在非测试环境使用 `@Mock` | 确保通过 `@ExtendWith` 或 `MockitoAnnotations.openMocks()` 初始化 |
| `lenient()` 警告 | 非严格模式下未调用的桩 | 使用 `lenient().when(...).thenReturn(...)` 消除警告 |

### 7.2 最佳实践

1. **优先使用 `@ExtendWith(MockitoExtension.class)` + `@Mock` + `@InjectMocks`** 进行单元测试，避免不必要的 Spring 容器启动。
2. **每个测试方法独立定义行为**，避免依赖 `reset()` 或跨方法共享状态。
3. **只 Mock 你需要的依赖**，不要 Mock 整个对象图。
4. **使用 `lenient()` 处理可选的桩**：`lenient().when(mock.someMethod()).thenReturn(value);`
5. **结合 `assertj` 使用**，断言更优雅：`assertThat(user.getName()).isEqualTo("张三");`
6. **测试金字塔原则**：大量单元测试（Mockito） + 少量集成测试（`@SpringBootTest`）。
