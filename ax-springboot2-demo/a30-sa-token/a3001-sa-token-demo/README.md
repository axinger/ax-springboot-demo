# a3001-sa-token-demo

基于 **Sa-Token** 的 Spring Boot 2 认证授权示例，演示路由拦截器登录校验 + 注解式权限/角色鉴权的完整方案。

## 一、技术栈

| 组件 | 说明 |
|---|---|
| Spring Boot 2.7.x | 基础框架 |
| Sa-Token | 轻量级权限认证框架（`sa-token-spring-boot-starter`） |
| Sa-Token JWT | `StpLogicJwtForSimple` — 无状态 Token |
| Redis (Lettuce) | Token 持久化存储 |
| Hutool | 工具类（Lambda 字段名提取） |

## 二、认证鉴权架构

系统采用 **两层鉴权** 机制：

```
请求
  │
  ▼
┌─────────────────────────────────┐
│  ① 路由拦截器 (MyWebMvcConfigurer) │
│   - match-path-list:  需要鉴权的路径  │
│   - not-match-path-list: 登录白名单   │
│   - ignore-path-list:  完全忽略的路径  │
│   → StpUtil.checkLogin()        │
└─────────────────────────────────┘
  │ 通过登录校验
  ▼
┌─────────────────────────────────┐
│  ② 注解鉴权 (Controller 方法)      │
│   - @SaCheckRole("admin")       │
│   - @SaCheckPermission("xx")    │
│   - @SaCheckPermission(mode=OR) │
│   → StpInterfaceImpl 加载权限数据  │
└─────────────────────────────────┘
  │ 通过权限/角色校验
  ▼
  执行业务逻辑
```

### 关键类说明

| 类 | 作用 |
|---|---|
| `MySaTokenConfig` | 注册 `StpLogicJwtForSimple`，启用 JWT 无状态 Token |
| `MyWebMvcConfigurer` | 注册 Sa-Token 路由拦截器，按 `match-path-list` / `not-match-path-list` 执行登录校验，按 `ignore-path-list` 排除拦截 |
| `StpInterfaceImpl` | 自定义权限加载接口，根据 `loginId` 返回该账号的权限码集合和角色标识集合（**权限/角色数据的实际来源**） |
| `AuthConfigProperties` | 绑定 `auth-config.*` 配置（用户列表、接口权限声明、路径规则） |
| `UserInfoServiceImpl` | 从配置的 `user-list` 中校验用户名密码，供登录接口使用 |

## 三、application.yml 配置说明

### 3.1 Sa-Token 核心配置

```yaml
sa-token:
  token-name: Authorization    # Token 名称（请求头/参数/cookie 名）
  timeout: 600                 # Token 有效期 600 秒
  active-timeout: -1           # 永不冻结
  is-concurrent: false         # 同一账号不并发登录（新登录挤掉旧登录）
  is-share: false              # 每次登录新建 Token
  jwt-secret-key: Abcd#1234    # JWT 签名密钥
```

### 3.2 鉴权路径配置

```yaml
auth-config:
  ignore-path-list:            # 完全跳过拦截器（Swagger、静态资源等）
    - /swagger-ui.html
    - /swagger-resources/**
    - /v3/**
    - /doc.html
    - error
    - favicon.ico
    ...

  match-path-list:             # 需要鉴权的路径
    - /**

  not-match-path-list:         # 登录白名单（match 中但免登录）
    - /auth/login
```

### 3.3 接口权限清单 (api-path-list)

声明每个接口所需的权限码和角色码，与 Controller 上的 `@SaCheckPermission` / `@SaCheckRole` 注解对应。

| 路径 | 所需权限 / 角色 | 说明 |
|---|---|---|
| `POST /auth/login` | — | 开放接口，无需登录 |
| `GET  /auth/logout` | — | 仅需登录 |
| `GET  /auth/isLogin` | — | 仅需登录 |
| `GET  /auth/tokenInfo` | — | 仅需登录 |
| `GET  /goods/get` | — | 仅需登录 |
| `POST /goods/add` | — | 仅需登录 |
| `POST /goods/del` | — | 仅需登录 |
| `POST /goods/update` | — | 仅需登录 |
| `GET  /orders/get` | `orders:get` | 查看订单权限 |
| `POST /orders/add` | `orders:add` | 添加订单权限 |
| `POST /orders/del` | — | 仅需登录 |
| `POST /orders/update` | 角色 `LEADER` | 领导角色 |
| `GET  /admin/get` | 角色 `admin` | 管理员角色 |
| `POST /admin/add` | `admin:add` | 管理员添加权限 |
| `POST /admin/del` | `user-add` / `user-all` / `user-delete` (OR) | 满足其一即可 |
| `POST /admin/update` | — | 仅需登录 |
| `GET  /test/test1~test4` | — | 仅需登录 |

> **注意**：注解鉴权依赖 `StpInterfaceImpl` 返回的权限/角色集合进行校验。`api-path-list` 仅作声明式配置（可被前端或权限管理系统消费），运行时实际鉴权数据来自 `StpInterfaceImpl`。

### 3.4 用户配置 (user-list)

```yaml
auth-config:
  user-list:
    - userId: "1"
      username: "jim"       # 管理员，拥有 admin 角色 + 全部权限
      password: "123456"
      permission: [admin:add, user-add, user-all, user-delete, orders:get, orders:add]
      role: [admin, LEADER]
      org: { id: "1", name: "行政部", region: "1楼" }

    - userId: "2"
      username: "tom"       # 普通员工，仅订单权限 + LEADER 角色
      password: "123456"
      permission: [orders:get, orders:add]
      role: [LEADER]
      org: { id: "2", name: "销售部", region: "2楼" }
```

## 四、测试指南

启动应用后，默认端口 `13001`。

### 4.1 登录获取 Token

```bash
curl -X POST http://localhost:13001/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"jim","password":"123456"}'
```

响应示例：
```json
{
  "code": 200,
  "data": {
    "tokenName": "Authorization",
    "tokenValue": "eyJ...",
    "isLogin": true,
    "loginId": "1",
    "tokenTimeout": 600
  }
}
```

### 4.2 访问受保护接口

将登录返回的 `tokenValue` 放入请求头 `Authorization`：

```bash
# jim 访问管理员接口（有 admin 角色 → 通过）
curl http://localhost:13001/admin/get \
  -H "Authorization: eyJ..."

# tom 访问管理员接口（无 admin 角色 → 403 拒绝）
curl http://localhost:13001/admin/get \
  -H "Authorization: <tom的token>"

# tom 访问订单接口（有 orders:get 权限 → 通过）
curl http://localhost:13001/orders/get \
  -H "Authorization: <tom的token>"
```

### 4.3 预期结果对照

| 用户 | 接口 | 预期 |
|---|---|---|
| jim | `/admin/get` | ✅ 200（有 admin 角色） |
| jim | `/admin/add` | ✅ 200（有 admin:add 权限） |
| jim | `/orders/update` | ✅ 200（有 LEADER 角色） |
| jim | `/goods/get` | ✅ 200（已登录） |
| tom | `/admin/get` | ❌ 403（无 admin 角色） |
| tom | `/orders/get` | ✅ 200（有 orders:get 权限） |
| tom | `/orders/update` | ✅ 200（有 LEADER 角色） |
| tom | `/admin/del` | ❌ 403（无 user-add/all/delete 权限） |
| 未登录 | `/auth/login` | ✅ 200（白名单） |
| 未登录 | `/goods/get` | ❌ 重定向/401（需登录） |

## 五、扩展建议

- **持久化用户数据**：当前用户硬编码在 `application.yml`，生产环境建议替换为数据库 + `UserInfoServiceImpl` 查库登录。
- **动态权限加载**：`StpInterfaceImpl` 当前为硬编码示例，实际项目应查数据库/Redis 获取权限和角色集合。
- **Token 续期**：可配置 `active-timeout` 结合 Sa-Token 的前端活跃检测实现滑动过期。
- **多租户**：`org` 字段已预留组织信息，可在 `StpInterfaceImpl` 中结合租户上下文鉴权。
