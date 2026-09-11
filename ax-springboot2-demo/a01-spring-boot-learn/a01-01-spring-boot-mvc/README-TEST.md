在 Spring Boot 项目的测试中，@SpringBootTest 与 @ExtendWith(MockitoExtension.class) 配合 @Mock 和 @InjectMocks 是两种截然不同的测试策略。它们的核心区别在于是否启动 Spring 容器，这直接决定了测试的执行速度、隔离程度以及适用场景。
以下是详细的对比与解析：
1. 核心区别对比

   | 维度 | `@SpringBootTest` | `@ExtendWith(MockitoExtension.class)` + `@Mock` + `@InjectMocks` |
   | :--- | :--- | :--- |
   | 测试类型 | 集成测试 / 端到端测试 | 纯单元测试 |
   | Spring 容器 | 启动完整的 Spring `ApplicationContext` | 不启动 Spring 容器，纯 Java 环境 |
   | 依赖注入 | 使用 `@Autowired` 注入真实的 Spring Bean | 使用 `@InjectMocks` 将 `@Mock` 对象注入到被测类中 |
   | 对象替换 | 使用 `@MockBean` 替换容器中的真实 Bean | 使用 `@Mock` 创建独立的模拟对象（不在容器中） |
   | 执行速度 | 慢（需初始化容器、连接池等，可能耗时数秒） | 极快（毫秒级，无需任何框架初始化） |
   | 测试目标 | 验证组件间的交互、Spring 特性（如事务、AOP） | 验证单个类内部的纯粹业务逻辑 |

在 Spring Boot 项目的测试中，@SpringBootTest 与 @ExtendWith(MockitoExtension.class) 配合 @Mock 和 @InjectMocks 是两种截然不同的测试策略。它们的核心区别在于是否启动 Spring 容器，这直接决定了测试的执行速度、隔离程度以及适用场景。
以下是详细的对比与解析：
1. 核心区别对比
   表格
   维度	@SpringBootTest	@ExtendWith(MockitoExtension.class)+@Mock+@InjectMocks
   测试类型	集成测试 / 端到端测试	纯单元测试
   Spring 容器	启动完整的 Spring ApplicationContext	不启动 Spring 容器，纯 Java 环境
   依赖注入	使用 @Autowired 注入真实的 Spring Bean	使用 @InjectMocks 将 @Mock 对象注入到被测类中
   对象替换	使用 @MockBean 替换容器中的真实 Bean	使用 @Mock 创建独立的模拟对象（不在容器中）
   执行速度	慢（需初始化容器、连接池等，可能耗时数秒）	极快（毫秒级，无需任何框架初始化）
   测试目标	验证组件间的交互、Spring 特性（如事务、AOP）	验证单个类内部的纯粹业务逻辑
2. 深度解析
   🚀 @SpringBootTest（重型武器）
   工作机制：它会从主配置类开始，自动扫描并加载整个应用程序的上下文（包括所有的 Bean、配置文件、数据库连接等）。
   依赖注入：在测试类中使用 @Autowired 获取真实的 Bean。如果需要模拟某个依赖，必须使用 @MockBean，它会在 Spring 容器中生成一个 Mock 对象来替换原有的真实 Bean。
   适用场景：
   验证多个模块或组件之间的交互和集成后的行为。
   测试 Spring 框架特有的功能，如事务传播机制、AOP 切面、安全配置等。
   端到端（E2E）测试，例如发送真实的 HTTP 请求并验证完整的请求-响应周期。
   ⚡ @ExtendWith(MockitoExtension.class)（轻量级利器）
   工作机制：这是 JUnit 5 的扩展，专门用于桥接 Mockito 框架。它完全不启动 Spring 容器，只负责在纯 Java 环境下管理 Mock 对象的生命周期。
   依赖注入：
   @Mock：创建一个模拟对象（Dummy instance），其所有方法默认返回 null 或基础类型的默认值，直到你通过 when(...).thenReturn(...) 为其定义行为。
   @InjectMocks：实例化你的被测类（SUT），并自动将测试类中声明的 @Mock 对象注入进去（优先尝试构造器注入，其次是 Setter 注入，最后是字段注入）。
   适用场景：
   纯粹的单元测试，专注于验证 Service 层、工具类或算法的单一业务逻辑。
   需要隔离外部依赖（如数据库、第三方 API、网络请求），避免这些不稳定因素导致测试失败。