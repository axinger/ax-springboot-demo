# Spring Boot 官方 Starter 完整清单（当前有效）

> 所有官方 Starter 的 groupId 均为 `org.springframework.boot`，命名均为 `spring-boot-starter-*`。
> 本清单基于 Spring Boot 3.x 官方文档整理，已剔除所有已过时或不再维护的组件。

---

## 一、核心

| Artifact ID | 作用 | 补充说明 |
|-------------|------|----------|
| `spring-boot-starter` | 核心启动器，包含自动配置、YAML解析、日志（Logback） | **所有Spring Boot应用的基础**。引入自动配置核心、日志门面（SLF4J）与实现（Logback）及YAML解析支持。**不包含**任何Web组件。 |
| `spring-boot-starter-json` | 提供对JSON读写（Jackson）的支持 | 通常由 `spring-boot-starter-web` 等模块传递依赖，但也可独立引入以使用Jackson的编解码能力。 |

---

## 二、Web 开发

| Artifact ID | 作用 | 补充说明 |
|-------------|------|----------|
| `spring-boot-starter-web` | Spring MVC + Tomcat + Jackson + Validation，构建 Web / RESTful 应用 | **标准同步阻塞模型**。内置Tomcat，集成Spring MVC、Jackson和Bean Validation，适用于绝大多数传统Web应用和RESTful API。 |
| `spring-boot-starter-webflux` | 响应式 Web 框架（Netty / Reactor），支持非阻塞异步处理 | **响应式非阻塞模型**。默认使用Netty服务器，基于Reactor核心，适合高并发、流式数据处理或对资源效率要求极高的场景。 |
| `spring-boot-starter-websocket` | WebSocket 全双工通信 | 提供WebSocket支持，适合聊天、实时推送、游戏等需要持久化全双工连接的场景。 |
| `spring-boot-starter-web-services` | 基于 SOAP 的 Web Services | 专注于构建基于SOAP协议的传统Web服务，常用于与遗留企业系统集成。 |
| `spring-boot-starter-rsocket` | 支持构建基于RSocket协议的响应式客户端与服务器 | RSocket是一种二进制、高性能的响应式网络协议，适用于微服务间通信。 |
| `spring-boot-starter-graphql` | 用于构建 GraphQL 应用程序 | 集成Spring GraphQL，提供对GraphQL查询语言的支持，是RESTful API的替代方案之一。 |
| `spring-boot-starter-reactor-netty` | 在响应式应用中，使用 Reactor Netty 作为内嵌的 HTTP 服务器 | 通常由 `spring-boot-starter-webflux` 传递依赖，用于提供非阻塞的HTTP服务器能力。 |

---

## 三、数据访问 — 关系型

| Artifact ID | 作用 | 补充说明 |
|-------------|------|----------|
| `spring-boot-starter-jdbc` | JDBC 支持，内置 HikariCP 连接池 | **最底层支持**。提供HikariCP连接池和`JdbcTemplate`，适合需要精细控制原生SQL的场景。 |
| `spring-boot-starter-data-jpa` | Spring Data JPA（Hibernate 实现） | **全功能ORM方案**。基于Hibernate，提供完整的对象关系映射、延迟加载、缓存等高级特性，适合复杂的业务领域模型。 |
| `spring-boot-starter-data-jdbc` | Spring Data JDBC，轻量级 ORM | **轻量级ORM**。直接映射SQL结果到对象，更简单透明，适合简单CRUD操作或对性能要求较高的场景。 |
| `spring-boot-starter-data-r2dbc` | 响应式关系型数据库访问（R2DBC） | 提供响应式关系型数据库访问能力，适用于WebFlux等技术栈下的非阻塞数据库操作。 |
| `spring-boot-starter-jooq` | 集成 jOOQ，用于类型安全的 SQL 构建 | 作为JPA或JDBC的替代方案，提供编译时类型检查的SQL查询构造器，适合对SQL有精细控制需求的场景。 |

---

## 四、数据访问 — NoSQL

| Artifact ID | 作用 | 补充说明 |
|-------------|------|----------|
| `spring-boot-starter-data-redis` | Redis（Lettuce 客户端） | 默认使用高性能的**Lettuce**客户端，提供同步、异步和反应式编程模型支持。 |
| `spring-boot-starter-data-redis-reactive` | 响应式 Redis | 提供完全响应式的Redis访问，适用于WebFlux等响应式技术栈。 |
| `spring-boot-starter-data-mongodb` | MongoDB | 提供与MongoDB文档数据库的集成。 |
| `spring-boot-starter-data-mongodb-reactive` | 响应式 MongoDB | 提供响应式的MongoDB访问支持。 |
| `spring-boot-starter-data-elasticsearch` | Elasticsearch | 提供与Elasticsearch搜索和分析引擎的集成。 |
| `spring-boot-starter-data-couchbase` | Couchbase 文档数据库 | 提供与Couchbase数据库的集成。 |
| `spring-boot-starter-data-couchbase-reactive` | 响应式 Couchbase | 提供响应式的Couchbase访问支持。 |
| `spring-boot-starter-data-neo4j` | Neo4j 图数据库 | 提供与Neo4j图数据库的集成。 |
| `spring-boot-starter-data-cassandra` | Apache Cassandra | 提供与Cassandra分布式NoSQL数据库的集成。 |
| `spring-boot-starter-data-cassandra-reactive` | 响应式 Cassandra | 提供响应式的Cassandra访问支持。 |
| `spring-boot-starter-data-ldap` | 集成 LDAP（轻量级目录访问协议） | 用于与LDAP服务器进行交互，常用于统一身份认证和用户信息存储。 |

---

## 五、缓存

| Artifact ID | 作用 | 补充说明 |
|-------------|------|----------|
| `spring-boot-starter-cache` | 缓存抽象层（支持 JCache、Caffeine、Redis 等实现） | **声明式缓存支持**。引入Spring缓存抽象，需要配合具体的缓存实现（如Caffeine、Redis）使用。 |

---

## 六、消息队列

| Artifact ID | 作用 | 补充说明 |
|-------------|------|----------|
| `spring-boot-starter-amqp` | RabbitMQ（AMQP 协议） | 提供与RabbitMQ消息代理的集成，支持高级消息队列协议（AMQP）。 |
| `spring-boot-starter-activemq` | Apache ActiveMQ 5 | 提供与ActiveMQ经典版本（JMS实现）的集成。 |
| `spring-boot-starter-artemis` | Apache Artemis（ActiveMQ 下一代） | 提供与Artemis（下一代ActiveMQ，支持多协议）的集成。 |

---

## 七、安全

| Artifact ID | 作用 | 补充说明 |
|-------------|------|----------|
| `spring-boot-starter-security` | Spring Security 认证与授权 | **安全基础**。为应用提供身份认证和授权能力，会自动保护所有端点，并提供多种用户存储机制。 |
| `spring-boot-starter-oauth2-client` | OAuth2 / OIDC 客户端 | **OAuth2客户端**。可轻松集成第三方登录（如"使用GitHub登录"）。 |
| `spring-boot-starter-oauth2-resource-server` | OAuth2 资源服务器 | **资源服务器**。使应用能够通过JWT等方式验证访问令牌，保护自身资源。 |

---

## 八、模板引擎

| Artifact ID | 作用 | 补充说明 |
|-------------|------|----------|
| `spring-boot-starter-thymeleaf` | Thymeleaf 模板引擎 | 功能强大的Java模板引擎，Spring Boot官方推荐，适合构建服务端渲染的Web应用。 |
| `spring-boot-starter-freemarker` | FreeMarker 模板引擎 | 基于模板的生成引擎，灵活性强。 |
| `spring-boot-starter-mustache` | Mustache 模板引擎 | 无逻辑的模板引擎，语法简单，适合多语言环境。 |
| `spring-boot-starter-groovy-templates` | Groovy Templates 模板引擎 | 基于Groovy语言的模板引擎，支持嵌入Groovy代码。 |

---

## 九、邮件

| Artifact ID | 作用 | 补充说明 |
|-------------|------|----------|
| `spring-boot-starter-mail` | JavaMail 邮件发送（SMTP） | 提供对JavaMail的支持，用于发送邮件，需配置SMTP服务器信息。 |

---

## 十、任务调度与批处理

| Artifact ID | 作用 | 补充说明 |
|-------------|------|----------|
| `spring-boot-starter-quartz` | Quartz 任务调度 | **强大任务调度**。集成Quartz Scheduler，支持复杂的时间表和任务管理。 |
| `spring-boot-starter-batch` | Spring Batch 批处理 | **批量数据处理**。提供批量处理大量数据的能力，支持事务、跳过、重试等特性。 |

---

## 十一、AOP 与集成

| Artifact ID | 作用 | 补充说明 |
|-------------|------|----------|
| `spring-boot-starter-aop` | Spring AOP + AspectJ 面向切面编程 | 引入AOP支持，可用于实现日志记录、性能监控、声明式事务等横切关注点。 |
| `spring-boot-starter-integration` | Spring Integration 企业集成模式 | 提供企业集成模式（EIP）支持，用于构建消息驱动的、可扩展的系统。 |

---

## 十二、监控与测试

| Artifact ID | 作用 | 补充说明 |
|-------------|------|----------|
| `spring-boot-starter-actuator` | 生产级监控端点（健康检查、指标、环境信息等） | **让应用可观测**。提供了一系列生产级端点（如`/health`、`/info`、`/metrics`）用于监控和管理。 |
| `spring-boot-starter-test` | 测试支持（JUnit 5、Mockito、Spring Test、AssertJ、Hamcrest、JSONassert、JsonPath） | **一站式测试**。引入了主流测试库，为单元测试、集成测试、端到端测试提供全面支持。 |

---

## 十三、校验

| Artifact ID | 作用 | 补充说明 |
|-------------|------|----------|
| `spring-boot-starter-validation` | Bean Validation（JSR-380 / Hibernate Validator） | **声明式校验**。通过`@NotNull`、`@Size`、`@Valid`等注解，在控制器或服务层自动校验请求参数和对象。 |

---

## 十四、开发工具与生产辅助

| Artifact ID | 作用 | 补充说明 |
|-------------|------|----------|
| `spring-boot-devtools` | 开发期热部署、自动重启、LiveReload | **仅开发时使用**。监控classpath变化并自动重启应用，配合LiveReload可极大提升开发效率。 |
| `spring-boot-configuration-processor` | 自定义配置元数据，IDE 自动补全 `@ConfigurationProperties` | 为自定义配置属性生成元数据，让IDE在编辑`application.yml`时提供智能提示（需编译）。 |
| `spring-boot-properties-migrator` | 升级时自动迁移旧版配置属性 | 在版本升级时，帮助分析和迁移旧的配置属性到新版本。 |
| `spring-boot-starter-logging` | 默认日志实现（Logback + SLF4J），被其他 starter 传递引入 | **默认日志门面**。通常被其他Starter传递依赖，无需显式引入。 |
| `spring-boot-starter-log4j2` | Log4j2 日志实现（替换默认 Logback） | 如需使用Log4j2作为日志实现，需显式引入此Starter并排除默认的Logback。 |
| `spring-boot-autoconfigure` | Spring Boot 自动配置核心引擎 | **自动配置核心**。包含所有自动配置类，通常由其他Starter传递依赖，很少需要直接引用。 |
| `spring-boot-loader` | 可执行 JAR / WAR 的加载器 | 用于支持`java -jar`方式启动可执行JAR包的核心类加载器。 |
| `spring-boot-buildpack-platform` | Cloud Native Buildpacks 支持 | 用于构建OCI（容器）镜像，支持Cloud Native Buildpacks规范。 |

---

## 汇总统计

| 分类 | 数量 |
|------|------|
| 核心 | 2 |
| Web 开发 | 7 |
| 关系型数据 | 5 |
| NoSQL | 11 |
| 缓存 | 1 |
| 消息队列 | 3 |
| 安全 | 3 |
| 模板引擎 | 4 |
| 邮件 | 1 |
| 调度与批处理 | 2 |
| AOP 与集成 | 2 |
| 监控与测试 | 2 |
| 校验 | 1 |
| 开发工具与辅助 | 8 |
| **总计** | **52** |

> 📚 **官方参考文档**：[Spring Boot Reference — Starters](https://docs.spring.io/spring-boot/docs/current/reference/htmlsingle/#using.build-systems.starters)