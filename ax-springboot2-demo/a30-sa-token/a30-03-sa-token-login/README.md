# Sa-Token-Quick-Login 快速登录认证

Sa-Token-Quick-Login 可以为一个系统快速的、零代码注入一个登录页面。

## 解决什么问题

Sa-Token-Quick-Login 旨在用最小的成本为项目增加一个登录认证功能：

- **简单**：只需要引入一个依赖便可为系统注入登录功能，快速、简单、零代码！
- **适用场景**：你的项目需要一个登录认证功能，这个认证页面可以不华丽、可以烂，但是一定要有，同时你又不想花费太多的时间浪费在登录页面上。

## 技术栈

| 技术 | 版本 | 说明 |
|------|------|------|
| Spring Boot | 2.7.x | Web 框架 |
| Sa-Token | 1.46.0 | 权限认证框架 |
| Sa-Token-Quick-Login | 1.46.0 | 快速登录插件 |
| Thymeleaf | 随 Spring Boot | 模板引擎 |
| Java | 21 | JDK |

## 项目结构

```
a30-03-sa-token-login/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/github/axinger/
    │   ├── A3003SaTokenLoginApplication.java    # 启动类
    │   └── controller/
    │       ├── TestController.java               # 测试接口（返回 HTML 字符串）
    │       └── PageController.java               # 页面控制器（返回 Thymeleaf 模板）
    └── resources/
        ├── application.yml                       # 配置文件
        └── templates/
            ├── dashboard.html                    # 仪表盘页面（需登录）
            └── profile.html                      # 个人中心页面（需登录）
```

## 拦截原理

Sa-Token-Quick-Login 的拦截是 **自动的、全局的、零代码** 的：

```
用户请求 /dashboard
       │
       ▼
┌─────────────────────────────┐
│  Sa-Token 全局 Filter 拦截器  │  ← 插件自动注册
│  (sa.auth=true 时生效)       │
└─────────────────────────────┘
       │
       ▼
   是否已登录？
       │
   ┌───┴───┐
   │       │
  是      否
   │       │
   ▼       ▼
 正常访问  强制重定向到登录页
          /sso/login
              │
              ▼
         输入账号密码
         (sa / 123456)
              │
              ▼
         登录成功 → 自动跳回原页面
```

**关键点：**

1. 插件通过 `sa-token-quick-login` 依赖自动注册全局 Filter
2. `sa.auth=true` 开启拦截（默认开启）
3. **无需编写任何自定义拦截器、过滤器、配置类**
4. 可通过 `include` / `exclude` 配置拦截白名单/黑名单

## 访问地址

| 页面 | 地址 | 说明 |
|------|------|------|
| 首页 | `http://localhost:13003/` | 登录后可访问 |
| 仪表盘 | `http://localhost:13003/dashboard` | 登录后可访问，Thymeleaf 模板 |
| 个人中心 | `http://localhost:13003/profile` | 登录后可访问，Thymeleaf 模板 |
| 登录页 | `http://localhost:13003/sso/login` | 插件自动提供 |
| 退出登录 | `http://localhost:13003/logout` | 自定义端点 |

## 默认账号

- **账号**：`sa`
- **密码**：`123456`

## 配置说明

```yaml
server:
  port: 13003

# Sa-Token-Quick-Login 配置
sa:
  name: sa              # 登录账号
  pwd: 123456           # 登录密码
  auto: false           # 是否自动随机生成账号密码（为 true 时 name/pwd 失效）
  auth: true            # 是否开启全局认证（关闭后将不再强行拦截）
  title: Sa-Token 登录   # 登录页标题
  copr: true            # 是否显示底部版权信息
  # include: /**        # 指定拦截路径（默认拦截所有）
  # exclude: /1.jpg     # 指定排除路径（不需要登录就能访问）
```

## 注意事项

1. **退出登录**：Sa-Token-Quick-Login 插件只提供登录页 `/sso/login`，不提供退出接口 `/sso/logout`，需要自行调用 `StpUtil.logout()` 清理登录状态。

2. **Thymeleaf 依赖**：如果要使用模板引擎返回页面，需要额外添加 `spring-boot-starter-thymeleaf` 依赖。

3. **开发环境**：Thymeleaf 缓存已关闭（`cache: false`），修改模板后刷新页面即可生效。

## 启动测试

1. 启动应用：运行 `A3003SaTokenLoginApplication`
2. 浏览器访问：`http://localhost:13003/dashboard`
3. 自动跳转到登录页，输入 `sa` / `123456`
4. 登录成功后自动跳回仪表盘页面
