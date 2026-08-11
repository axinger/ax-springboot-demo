# Spring Boot 3 OAuth2 企业级演示项目

基于 Spring Boot 3 和 Spring Authorization Server 的 OAuth2 企业级演示项目，涵盖授权服务器、资源服务器、OAuth2 客户端的完整交互流程。支持微服务架构和单体应用两种部署模式。

> 参考文档：https://blog.csdn.net/weixin_43356507/article/details/131006763

---

## 目录

- [1. 项目概述](#1-项目概述)
- [2. 架构设计](#2-架构设计)
- [3. 模块说明](#3-模块说明)
- [4. Client 角色详解](#4-client-角色详解)
- [5. OAuth2 授权码流程详解](#5-oauth2-授权码流程详解)
- [6. 快速开始](#6-快速开始)
- [7. 操作手册（端到端验证）](#7-操作手册端到端验证)
- [8. 数据库设计](#8-数据库设计)
- [9. API 接口](#9-api-接口)
- [10. 核心设计说明](#10-核心设计说明)
- [11. 名词解释](#11-名词解释)
- [12. 常见问题](#12-常见问题)
- [13. 参考文档](#13-参考文档)

---

## 1. 项目概述

本项目目的是演示学习 `spring-boot-starter-oauth2-authorization-server` 在企业场景中的使用，涵盖授权服务器、资源服务器、OAuth2 客户端的完整交互流程。

### 1.1 核心能力

- **授权服务器**：用户认证、OAuth2 授权、JWT 签发（RSA 非对称加密）
- **资源服务器**：受保护的 REST API、JWT 验证、方法级权限控制
- **OAuth2 客户端**：登录集成、Token 管理、调用资源 API
- **单体合并版**：server + resource 合并运行

### 1.2 技术栈

| 技术 | 版本 | 说明 |
|------|------|------|
| Spring Boot | 3.5.8 | 核心框架 |
| Java | 21 | 开发语言 |
| MySQL | 8.0+ | 关系型数据库 |
| MyBatis-Plus | 3.5.15 | ORM 框架 |
| Spring Authorization Server | 最新 | OAuth2 授权服务器 |
| Spring Security OAuth2 Resource Server | 最新 | 资源服务器 |
| Spring Security OAuth2 Client | 最新 | OAuth2 客户端 |
| Thymeleaf | 最新 | 模板引擎 |

---

## 2. 架构设计

本项目支持微服务架构和单体应用两种部署模式。

### 2.1 架构模式对比

```
微服务模式                          单体模式
------------                    ------------
server:9000  (授权服务器)         allinone:9003
  |                                 |
  |--- OAuth2 授权流程              |--- 授权服务器
  |                                |--- 资源服务器
resource:9001 (资源服务器)          |--- Web UI
  |
  |--- JWT 保护 API
  |
client:9002  (OAuth2 客户端)
  |
  |--- Web UI + 调用资源 API
```

### 2.2 微服务模式（3 个独立服务）

```
┌─────────────────────────────────────────────────────────────────────────┐
│                         微服务架构（完整 OAuth2 流程）                     │
│                                                                         │
│   ┌──────────┐         ┌──────────────────┐         ┌──────────────┐   │
│   │  用户     │         │  授权服务器        │         │  资源服务器    │   │
│   │ (浏览器)  │         │  (server:9000)   │         │(resource:9001)│  │
│   └────┬─────┘         └────────┬─────────┘         └──────┬───────┘   │
│        │                        │                          │           │
│        │     ┌──────────┐       │                          │           │
│        │     │  Client  │       │                          │           │
│        │     │ (9002)   │       │                          │           │
│        │     └────┬─────┘       │                          │           │
│        │          │             │                          │           │
│        │          │ 1.点击登录    │                          │           │
│        │          │ 2.重定向到    │                          │           │
│        │          │ /oauth2/authorize                      │           │
│        │          │────────────>│                          │           │
│        │          │             │                          │           │
│        │ 3.显示登录页            │                          │           │
│        │<───────────────────────│                          │           │
│        │          │             │                          │           │
│        │ 4.输入 admin/123456    │                          │           │
│        │───────────────────────>│                          │           │
│        │          │ 5.登录成功    │                          │           │
│        │          │ 6.显示授权确认 │                          │           │
│        │<───────────────────────│                          │           │
│        │          │             │                          │           │
│        │ 7.勾选 scope           │                          │           │
│        │  点击"同意授权"         │                          │           │
│        │───────────────────────>│                          │           │
│        │          │             │                          │           │
│        │          │ 8.重定向回    │                          │           │
│        │          │ (带 code)    │                          │           │
│        │          │<────────────│                          │           │
│        │          │             │                          │           │
│        │          │ 9.POST /token│                         │           │
│        │          │ (code换token)│                         │           │
│        │          │────────────>│                          │           │
│        │          │             │                          │           │
│        │          │ 10.返回      │                          │           │
│        │          │ Access Token │                         │           │
│        │          │<────────────│                          │           │
│        │          │             │                          │           │
│        │          │ 11.GET /api/messages                  │           │
│        │          │ Bearer {token}                        │           │
│        │          │──────────────────────────────────────>│           │
│        │          │             │                          │           │
│        │          │             │  ←──── 12.JWKS 公钥 ────│           │
│        │          │             │                          │           │
│        │          │ 13.返回消息列表                        │           │
│        │          │<──────────────────────────────────────│           │
│        │          │             │                          │           │
│        │ 14.展示消息             │                          │           │
│        │<─────────│             │                          │           │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### 2.3 单体模式（1 个合并服务）

```
┌─────────────────────────────────────────────────────────────────────────┐
│                         单体架构（快速体验）                              │
│                                                                         │
│   ┌──────────┐         ┌──────────────────────────────────────────┐    │
│   │  用户     │         │  All-in-One (allinone:9003)               │    │
│   │ (浏览器)  │         │                                          │    │
│   └────┬─────┘         │  ┌────────────────┐  ┌────────────────┐  │    │
│        │                │  │  授权服务器      │  │  资源服务器      │  │    │
│        │ 1.访问首页      │  │  (同进程)       │  │  (同进程)       │  │    │
│        │───────────────>│  │                │  │                │  │    │
│        │                │  │  表单登录       │  │  直接调用       │  │    │
│        │ 2.点击登录      │  │  签发 JWT       │  │  Service       │  │    │
│        │───────────────>│  │  (无需跨服务)   │  │  (无需 HTTP)   │  │    │
│        │                │  └────────────────┘  └────────────────┘  │    │
│        │ 3.展示消息      │                                          │    │
│        │<───────────────│                                          │    │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## 3. 模块说明

```
b21-springboot3-oauth2/
├── b21-oauth2-server         # 授权服务器 (端口 9000)
│   ├── 用户管理（数据库 RBAC）
│   ├── OAuth2 授权（授权码/客户端凭证/设备码/刷新令牌）
│   ├── JWT 签发（RSA 非对称加密）
│   ├── 自定义登录页 / 授权确认页
│   └── JDBC 存储客户端/授权/授权确认
│
├── b21-oauth2-resource       # 资源服务器 (端口 9001)
│   ├── 消息管理 REST API
│   ├── JWT 令牌验证（通过 JWKS 公钥）
│   └── 方法级权限控制 @PreAuthorize
│
├── b21-oauth2-client         # OAuth2 客户端 (端口 9002)
│   ├── OAuth2 登录集成（自动完成授权码流程）
│   ├── Web UI（首页/用户信息/消息管理）
│   └── 调用资源服务器 API（使用 Access Token）
│
└── b21-oauth2-all-in-one     # 单体合并 (端口 9003)
    ├── 引入 server + resource
    ├── 单进程运行
    └── 表单登录（无需跨服务 OAuth2 流程）
```

### 3.1 端口与职责

| 模块 | 端口 | 角色 | 核心职责 |
|------|------|------|----------|
| server | 9000 | 授权服务器 | 用户认证、OAuth2 授权、JWT 签发 |
| resource | 9001 | 资源服务器 | 受保护 REST API、JWT 验证 |
| client | 9002 | OAuth2 客户端 | 登录集成、Web UI、调用 API |
| allinone | 9003 | 三合一单体 | server + resource 合并运行 |

---

## 4. Client 角色详解

### 4.1 本项目的 client 是什么？

`b21-oauth2-client`（端口 9002）是一个 **OAuth2 客户端 Web 应用**。它不是普通的前端页面，而是一个完整的后端服务，职责是：

1. **代表用户向授权服务器申请 Access Token** — 通过 OAuth2 授权码流程登录
2. **存储和管理用户的访问令牌** — 由 Spring Security OAuth2 Client 自动维护
3. **调用资源服务器的 API** — 使用获取到的 Access Token 访问受保护资源
4. **将资源数据渲染成页面展示给用户** — 使用 Thymeleaf 模板引擎

简单说：client 是**用户与资源之间的桥梁**。用户通过 client 的页面操作，client 背后用 OAuth2 令牌去调用资源服务器。

### 4.2 为什么需要一个独立的 client 服务？

在微服务架构中，各服务职责分离：

| 服务 | 知道用户的密码吗？ | 能访问受保护资源吗？ | 职责 |
|------|------------------|-------------------|------|
| 授权服务器 | 是（验证密码） | 否 | 只负责发令牌 |
| 资源服务器 | 否 | 是（验证令牌） | 只负责提供 API |
| client | 否（只转发） | 是（持有令牌） | 负责交互和展示 |

client 服务自己**不知道用户密码**，也不直接存储业务数据。它的作用是：
- 将用户引导到授权服务器登录
- 拿到令牌后代表用户去调用资源服务器
- 把资源服务器返回的 JSON 数据渲染成 HTML 页面

### 4.3 如果增加一个 App（移动端），和 Java client 有什么区别？

App（iOS/Android）和 Java client 都是 **OAuth2 客户端**，但形态完全不同：

| 对比维度 | Java Client（本项目） | App（移动端） |
|---------|---------------------|-------------|
| **应用类型** | 服务端 Web 应用 | 原生/混合移动应用 |
| **运行位置** | 部署在服务器（9002端口） | 安装在用户手机 |
| **OAuth2 授权模式** | 标准授权码模式 | PKCE 扩展的授权码模式 |
| **密钥安全** | 密钥存储在服务端，安全 | 无密钥（公共客户端），靠 PKCE 防攻击 |
| **会话管理** | 服务端 Session + Cookie | 手机本地 Token 存储（Keychain/Keystore） |
| **用户界面** | 浏览器渲染 Thymeleaf 页面 | App 原生 UI（SwiftUI / Jetpack Compose） |
| **回调地址** | `http://127.0.0.1:9002/...` | `com.example.app://oauth2/callback` |

**核心区别：Java client 是"服务端代理"模式，App 是"直连"模式。**

- Java client 的 OAuth2 流程发生在**服务端** — 用户的浏览器与 client 服务端交互，client 服务端再去和授权服务器交互
- App 的 OAuth2 流程发生在**用户设备上** — App 直接打开浏览器/系统授权页，获取令牌后存在手机里

### 4.4 App 调谁的接口？

**App 直接调用资源服务器的 API，不经过 Java Client。**

```
┌─────────────────────────────────────────────────────────────────────┐
│                         完整调用链路                                 │
├─────────────────────────────────────────────────────────────────────┤
│                                                                     │
│   ┌──────────┐         ┌──────────────┐         ┌──────────────┐   │
│   │   App    │         │  授权服务器   │         │  资源服务器   │   │
│   │ (手机)   │         │ (server:9000)│         │(resource:9001)│  │
│   └────┬─────┘         └──────┬───────┘         └──────┬───────┘   │
│        │                      │                        │           │
│        │  1. 请求授权          │                        │           │
│        │ ───────────────────> │                        │           │
│        │                      │                        │           │
│        │  2. 返回 Access Token│                        │           │
│        │ <─────────────────── │                        │           │
│        │                      │                        │           │
│        │  3. GET /api/messages│                        │           │
│        │    Bearer {token}    │                        │           │
│        │ ────────────────────────────────────────────> │           │
│        │                      │                        │           │
│        │  4. 返回消息列表      │                        │           │
│        │ <──────────────────────────────────────────── │           │
│        │                      │                        │           │
│   └────┴──────────────────────┴────────────────────────┴───────┘   │
│                                                                     │
│   注意：App 和 Java Client 是平行关系，没有调用关系                  │
│                                                                     │
└─────────────────────────────────────────────────────────────────────┘
```

**关键点：**

1. **App 和 Java Client 是平级关系** — 它们都是授权服务器注册的客户端，各自独立获取令牌
2. **App 不调用 Java Client 的接口** — Java Client 没有对外暴露任何给 App 用的 API
3. **App 和 Java Client 调用同一个资源服务器** — 都是 `resource:9001` 的 `/api/messages`、`/api/user/info` 等接口
4. **令牌格式相同** — 不管是 Java Client 还是 App，拿到的 JWT Access Token 格式一样，资源服务器统一验证

### 4.5 企业场景中的多客户端架构

在实际企业中，一个授权服务器通常服务多个客户端：

```
                          ┌─────────────────┐
                          │   授权服务器     │
                          │  (server:9000)  │
                          │                 │
                          │ 注册客户端:      │
                          │ • messaging-client      (Java Web)
                          │ • mobile-app            (iOS/Android)
                          │ • mini-program          (微信小程序)
                          │ • third-party-partner   (第三方合作)
                          └────────┬────────┘
                                   │
              ┌────────────────────┼────────────────────┐
              │                    │                    │
              ▼                    ▼                    ▼
     ┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐
     │  Java Web Client │  │   App (手机)    │  │   小程序        │
     │  (本项目的client) │  │                 │  │                 │
     └────────┬────────┘  └────────┬────────┘  └────────┬────────┘
              │                    │                    │
              └────────────────────┼────────────────────┘
                                   ▼
                          ┌─────────────────┐
                          │   资源服务器     │
                          │ (resource:9001) │
                          │                 │
                          │ /api/messages   │
                          │ /api/user/info  │
                          └─────────────────┘
```

所有客户端的地位平等，都从授权服务器获取令牌，都直接调用资源服务器。资源服务器只认**有效的 JWT 令牌**，不关心令牌是谁发来的（Java Client 还是 App）。

---

## 5. OAuth2 授权码流程详解

授权码模式（Authorization Code Grant）是 OAuth2 最安全、最常用的授权方式。以下是本项目的完整流程：

### 5.1 客户端调用资源服务器流程（总览）

```
用户访问 client:9002/
    |
    v
点击"OAuth2 登录"
    |
    v
重定向到 server:9000/oauth2/authorize
    |
    v
显示登录页 (/login) -> 输入 admin/123456
    |
    v
登录成功 -> 显示授权确认页 (/oauth2/consent)
    |
    v
用户同意授权 -> 重定向回 client:9002
    |
    v
client 用授权码换取 Access Token
    |
    v
用户访问消息页 (/messages)
    |
    v
client 用 Access Token 调用 resource:9001/api/messages
    |
    v
resource 验证 JWT -> 返回消息列表
    |
    v
client 页面展示消息
```

### 5.2 阶段一：发起授权请求

```
用户访问 http://127.0.0.1:9002/ → 点击"OAuth2 登录"
    ↓
客户端重定向到授权服务器：
GET /oauth2/authorize?response_type=code&client_id=messaging-client
    &scope=openid profile message.read message.write
    &state=xxx
    &redirect_uri=http://127.0.0.1:9002/login/oauth2/code/messaging-client-oidc
```

### 5.3 阶段二：用户认证（Authentication）

```
授权服务器检测用户未登录 → 重定向到 /login
    ↓
用户输入 admin / 123456 → POST /login
    ↓
Spring Security 认证流程：
1. CustomUserDetailsService.loadUserByUsername("admin") 从数据库加载用户
2. BCryptPasswordEncoder 比对密码
3. 认证成功 → 创建 Session → 重定向回 /oauth2/authorize
```

### 5.4 阶段三：用户授权（Authorization）

```
授权服务器检测用户已登录 → 检查是否需要用户确认（requireAuthorizationConsent=true）
    ↓
重定向到 /oauth2/consent（授权确认页）
    ↓
展示客户端请求的 scope 列表：
  ☑ openid  - 获取您的 OpenID 标识
  ☑ profile - 获取您的基本资料
  ☑ message.read - 读取您的消息
  ☑ message.write - 创建和修改您的消息
    ↓
用户点击"同意授权" → POST /oauth2/consent（携带勾选的 scope）
    ↓
授权服务器：
1. 生成授权码（Authorization Code）存入 oauth2_authorization 表
2. 存储授权确认记录到 oauth2_authorization_consent 表
3. 重定向回客户端：http://127.0.0.1:9002/login/oauth2/code/messaging-client-oidc?code=xxx&state=xxx
```

### 5.5 阶段四：令牌交换（Token Exchange）

```
客户端收到 code → Spring Security OAuth2 Client 自动发送：
POST /oauth2/token
  grant_type=authorization_code
  code=xxx
  redirect_uri=http://127.0.0.1:9002/login/oauth2/code/messaging-client-oidc
  Authorization: Basic bWVzc2FnaW5nLWNsaWVudDoxMjM0NTY=  (client_id:client_secret 的 Base64)
    ↓
授权服务器：
1. 验证 client_id + client_secret
2. 验证 code 有效性（一次性、未过期、匹配 redirect_uri）
3. 使用 RSA 私钥签发 JWT Access Token
4. 签发 Refresh Token
5. 返回：
{
  "access_token": "eyJhbGciOiJSUzI1NiJ9...",
  "refresh_token": "...",
  "token_type": "Bearer",
  "expires_in": 3600,
  "scope": "message.read message.write openid profile"
}
```

### 5.6 阶段五：访问资源（Access Resource）

```
用户访问 /messages → MessageController → ResourceServerClient
    ↓
ResourceServerClient 从 SecurityContext 获取 Access Token
    ↓
发送请求到资源服务器：
GET /api/messages
Authorization: Bearer eyJhbGciOiJSUzI1NiJ9...
    ↓
资源服务器：
1. 从 JWKS 端点获取授权服务器的 RSA 公钥
2. 验证 JWT 签名
3. 检查 exp（是否过期）
4. 提取 scope → 转换为 SCOPE_message.read 权限
5. @PreAuthorize("hasAuthority('SCOPE_message.read')") 检查通过
6. 返回消息列表 JSON
    ↓
客户端渲染为 HTML 页面展示给用户
```

---

## 6. 快速开始

### 6.1 环境要求

- JDK 21+
- MySQL 8.0+
- Maven 3.9+

### 6.2 数据库准备

```bash
# 创建数据库（只需执行一次）
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS ax_oauth2 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
```

启动 `server` 或 `allinone` 时，会自动执行 `schema.sql` 和 `data.sql` 初始化表结构和数据。

### 6.3 运行方式

#### 方式一：微服务模式（完整体验 OAuth2 流程）

```bash
# 终端1：启动授权服务器
cd b21-oauth2-server
mvn spring-boot:run

# 终端2：启动资源服务器
cd b21-oauth2-resource
mvn spring-boot:run

# 终端3：启动客户端
cd b21-oauth2-client
mvn spring-boot:run
```

访问客户端首页：`http://127.0.0.1:9002/`

操作流程：点击"OAuth2 登录" → 跳转授权服务器登录页 → 输入 admin/123456 → 授权确认 → 返回客户端

#### 方式二：单体模式（快速体验）

```bash
cd b21-oauth2-all-in-one
mvn spring-boot:run
```

访问：`http://127.0.0.1:9003/`

直接通过表单登录，无需跨服务 OAuth2 流程。

### 6.4 默认账号

> **统一 RBAC 模型**：与 `a3001-sa-token-demo` 共享相同的用户、角色、权限码体系，方便对比不同架构（Sa-Token vs Spring Security OAuth2）的 RBAC 实现。

所有用户密码均为 `123456`（BCrypt 加密存储）。

| 用户名 | 昵称 | 角色 | 权限说明 |
|--------|------|------|----------|
| jim | 吉姆 | SUPER_ADMIN | 超管，全部权限 |
| lucy | 露西 | GOODS_ADMIN | 商品增删改查 + 订单报表（跨模块） |
| tom | 汤姆 | ORDER_ADMIN | 订单增删改查 + 商品报表（跨模块） |
| jack | 杰克 | GOODS_VIEWER | 商品只读 |
| alice | 爱丽丝 | ORDER_VIEWER | 订单只读 |
| bob | 鲍勃 | GOODS_VIEWER + ORDER_VIEWER | 双模块只读 |
| charlie | 查理 | GOODS_VIEWER + ORDER_ADMIN | 商品只读 + 订单全操作 |
| dave | 戴夫 | ACCOUNT_ADMIN | 管理模块（账号管理） |
| eric | 埃里克 | ACCOUNT | 仅登录，无模块权限 |
| admin | 系统管理员 | ROOT | 二级超管，全部权限 |

### 6.5 RBAC 权限模型

本项目采用 **三级 RBAC 模型**（与 RuoYi-Vue-Plus / a3001-sa-token-demo 一致）：

```
用户(User) → 角色(Role) → 菜单/权限码(Menu/Permission)
```

**表结构：**
- `sys_user` — 用户表
- `sys_role` — 角色表（role_key 如 SUPER_ADMIN, GOODS_ADMIN）
- `sys_menu` — 菜单权限表（perms 字段存储权限码如 goods:get, orders:report）
- `sys_user_role` — 用户-角色关联
- `sys_role_menu` — 角色-菜单关联

**权限加载链路：**
```
用户登录 → 加载用户 → 加载角色列表 → 加载每个角色的菜单
→ 角色编码 + 权限码 统一作为 GrantedAuthority
→ @PreAuthorize("hasAuthority('goods:get')") 细粒度控制
```

**超管角色**（SUPER_ADMIN、ROOT）拥有全部权限，自动放行。

### 6.6 已注册 OAuth2 客户端

| 客户端ID | 密钥 | 授权模式 | Scope |
|----------|------|----------|-------|
| messaging-client | 123456 | 授权码、刷新令牌、客户端凭证 | openid, profile, message.read, message.write |
| device-message-client | 无 | 设备码、刷新令牌 | message.read, message.write |

---

## 7. 操作手册（端到端验证）

本章记录完整的 OAuth2 端到端流程验证，所有数据均来自实际运行结果。

### 7.1 验证环境

| 组件 | 地址 | 状态 |
|------|------|------|
| 授权服务器 (Server) | http://localhost:9000 | ✅ 运行中 |
| 资源服务器 (Resource) | http://localhost:9001 | ✅ 运行中 |
| OAuth2 客户端 (Client) | http://127.0.0.1:9002 | ✅ 运行中 |
| MySQL (Docker) | localhost:3306/ax_oauth2 | ✅ 运行中 |

### 截图索引

所有截图保存在 `img/` 目录下：

| 文件 | 说明 |
|------|------|
| `img/01_client_home.png` | 客户端首页（未登录） |
| `img/02_login_page.png` | 授权服务器登录页 |
| `img/03_login_filled.png` | 填写登录表单 |
| `img/04_consent_page.png` | 授权确认页面 |
| `img/05_client_logged_in.png` | 客户端首页（已登录） |
| `img/06_user_page.png` | 用户信息页 |
| `img/07_messages_page.png` | 消息列表页（受保护资源） |
| `img/08_resource_401.png` | 资源服务器 401 验证 |

---

### 7.2 步骤一：访问客户端首页

![客户端首页](img/01_client_home.png)

```
┌────────────────────────────────────────────────────────────────────┐
│  HTTP/1.1 200 OK                                                  │
│  URL: http://127.0.0.1:9002/                                      │
├────────────────────────────────────────────────────────────────────┤
│                                                                    │
│   ┌──────────────────────────────────────────────────────────┐    │
│   │  OAuth2 客户端演示                                        │    │
│   │  首页 | 消息管理 | 用户信息 | 登录                         │    │
│   └──────────────────────────────────────────────────────────┘    │
│                                                                    │
│         Spring Boot 3 OAuth2 演示系统                              │
│                                                                    │
│    这是一个基于 Spring Authorization Server 的 OAuth2            │
│    企业级演示项目。包含授权服务器、资源服务器和客户端三个模块。     │
│                                                                    │
│           ┌─────────────────────────┐                             │
│           │    OAuth2 登录          │  ← 点击触发授权码流程        │
│           └─────────────────────────┘                             │
│                                                                    │
│   ┌─────────────┐  ┌─────────────┐  ┌─────────────┐              │
│   │ 授权服务器   │  │ 资源服务器   │  │ 客户端应用   │              │
│   │ 4种授权模式  │  │ JWT验证     │  │ Token管理   │              │
│   └─────────────┘  └─────────────┘  └─────────────┘              │
│                                                                    │
└────────────────────────────────────────────────────────────────────┘
```

**请求：** `GET http://127.0.0.1:9002/`
**响应：** `HTTP 200`
**说明：** 未登录状态，显示"OAuth2 登录"按钮。

![登录页](img/02_login_page.png)

### 7.3 步骤二：点击登录，触发授权码流程

```
┌────────────────────────────────────────────────────────────────────┐
│  HTTP/1.1 302 Found                                                │
│  Location: http://localhost:9000/oauth2/authorize                  │
│    ?response_type=code                                             │
│    &client_id=messaging-client                                     │
│    &scope=openid%20profile%20message.read%20message.write          │
│    &state=tDyxBWfyb4tTGM5SwULMNQIfHFIutIIqTJTi_gQuPh4%3D         │
│    &redirect_uri=http://127.0.0.1:9002/login/oauth2/code/          │
│      messaging-client-oidc                                         │
│    &nonce=uQ4wL-uqfDKYUHBQCGEsQP_1iJvwPbWxrNMh7-mLqn8            │
└────────────────────────────────────────────────────────────────────┘
```

**请求：** `GET http://127.0.0.1:9002/oauth2/authorization/messaging-client-oidc`
**响应：** `HTTP 302` → 重定向到授权服务器
**说明：** Spring Security OAuth2 Client 自动构造授权请求，包含 `response_type=code`、`client_id`、`scope`、`state`（防CSRF）、`redirect_uri`、`nonce`（OIDC 防重放）。

![填写登录表单](img/03_login_filled.png)

### 7.4 步骤三：到达登录页面

浏览器跟随重定向链：`302 → GET /oauth2/authorize → 302 → GET /login`

```
┌────────────────────────────────────────────────────────────────────┐
│  HTTP/1.1 200 OK                                                   │
│  URL: http://localhost:9000/login                                  │
├────────────────────────────────────────────────────────────────────┤
│                                                                    │
│         ┌──────────────────────────────────────────────┐          │
│         │                                              │          │
│         │           OAuth2 授权服务器                    │          │
│         │        请输入您的账号密码进行登录               │          │
│         │                                              │          │
│         │   ┌────────────────────────────────────┐     │          │
│         │   │ 用户名: [ admin                 ]   │     │          │
│         │   └────────────────────────────────────┘     │          │
│         │   ┌────────────────────────────────────┐     │          │
│         │   │ 密码:   [ ******                 ]   │     │          │
│         │   └────────────────────────────────────┘     │          │
│         │                                              │          │
│         │        ┌──────────────────┐                  │          │
│         │        │     登 录         │                  │          │
│         │        └──────────────────┘                  │          │
│         │                                              │          │
│         │   演示账号: admin / 123456                    │          │
│         │   普通账号: user / 123456                     │          │
│         │                                              │          │
│         └──────────────────────────────────────────────┘          │
│                                                                    │
└────────────────────────────────────────────────────────────────────┘
```

**请求：** `GET http://localhost:9000/login`
**响应：** `HTTP 200`
**说明：** 表单包含隐藏的 `_csrf` token（Spring Security 防跨站请求伪造）。

### 7.5 步骤四：提交登录（用户认证）

```
┌────────────────────────────────────────────────────────────────────┐
│  HTTP/1.1 302 Found                                                │
│  Location: http://localhost:9000/oauth2/authorize                  │
│    ?response_type=code&client_id=messaging-client                  │
│    &scope=openid%20profile%20message.read%20message.write          │
└────────────────────────────────────────────────────────────────────┘
```

**请求：** `POST http://localhost:9000/login`
```
_csrf=Ev_WwWBffHwJTEPIsxWvnUOWVauEaL7k19OPIKmZksD...
username=admin
password=123456
```
**响应：** `HTTP 302` → 重定向回 `/oauth2/authorize`
**后端流程：**
1. `CustomUserDetailsService.loadUserByUsername("admin")` 从数据库加载用户
2. `BCryptPasswordEncoder` 比对密码（`123456` 匹配成功）
3. Spring Security 创建认证令牌，存入 SecurityContext
4. 重定向回原授权请求

![授权确认页面](img/04_consent_page.png)

### 7.6 步骤五：授权确认（Consent）

浏览器再次访问 `/oauth2/authorize`，此时用户已登录，Spring AS 展示 consent 页面：

```
┌────────────────────────────────────────────────────────────────────┐
│  HTTP/1.1 200 OK                                                   │
│  URL: http://localhost:9000/oauth2/authorize                       │
├────────────────────────────────────────────────────────────────────┤
│                                                                    │
│                    Consent required                                │
│                                                                    │
│       messaging-client wants to access your account admin          │
│                                                                    │
│   The following permissions are requested by the above app.        │
│   Please review these and consent if you approve.                  │
│                                                                    │
│     ☑ profile           - 获取您的基本资料                         │
│     ☑ message.read      - 读取您的消息                            │
│     ☑ message.write     - 创建和修改您的消息                       │
│                                                                    │
│        ┌──────────────────────────┐                               │
│        │    Submit Consent        │  ← 同意授权                   │
│        └──────────────────────────┘                               │
│        ┌──────────────────────────┐                               │
│        │       Cancel             │  ← 拒绝授权                   │
│        └──────────────────────────┘                               │
│                                                                    │
└────────────────────────────────────────────────────────────────────┘
```

**请求：** `GET http://localhost:9000/oauth2/authorize?response_type=code&...`
**响应：** `HTTP 200`（直接渲染 consent 页面）
**请求：** `POST http://localhost:9000/oauth2/authorize`
```
client_id=messaging-client
state=K4gDWIRiwe0FyHQZ2A_t8XVvVCe_ryAtnXy1b4GeqXM=
scope=profile
scope=message.read
scope=message.write
consent=true
```
**响应：** `HTTP 302` → 重定向回客户端，携带授权码
```
Location: http://127.0.0.1:9002/login/oauth2/code/messaging-client-oidc?code=695xhnwm7txTuXjcxoBmUDB5jjk0WH9htG0vTt9SNda3mMEeRV76L...
```

### 7.7 步骤六：客户端用 code 换取 Access Token

```
┌────────────────────────────────────────────────────────────────────┐
│  客户端内部自动处理（Spring Security OAuth2 Client）                 │
├────────────────────────────────────────────────────────────────────┤
│                                                                    │
│  1. GET /login/oauth2/code/messaging-client-oidc?code=695x...      │
│     ↓                                                              │
│  2. OAuth2AuthorizationCodeAuthenticationFilter 拦截请求           │
│     ↓                                                              │
│  3. 自动 POST 到授权服务器 /oauth2/token：                         │
│     grant_type=authorization_code                                  │
│     code=695xhnwm7txTuXjcxoBmUDB5jjk0WH9htG0vTt9SNda3...          │
│     redirect_uri=http://127.0.0.1:9002/login/oauth2/code/...       │
│     Authorization: Basic bWVzc2FnaW5nLWNsaWVudDoxMjM0NTY=           │
│     ↓                                                              │
│  4. 授权服务器返回：                                                │
│     {                                                              │
│       "access_token": "eyJhbGciOiJSUzI1NiJ9...",                   │
│       "token_type": "Bearer",                                      │
│       "expires_in": 300,                                           │
│       "scope": "profile message.read message.write"                │
│     }                                                              │
│     ↓                                                              │
│  5. 创建 OAuth2AuthenticationToken，存入 SecurityContext            │
│     ↓                                                              │
│  6. 重定向到首页 /                                                 │
│                                                                    │
└────────────────────────────────────────────────────────────────────┘
```

**请求：** `GET http://127.0.0.1:9002/login/oauth2/code/messaging-client-oidc?code=695x...`
**最终 URL：** `http://127.0.0.1:9002/`（首页，已登录）

![客户端首页已登录](img/05_client_logged_in.png)

### 7.8 步骤七：访问用户信息页（已认证）

```
┌────────────────────────────────────────────────────────────────────┐
│  HTTP/1.1 200 OK                                                   │
│  URL: http://127.0.0.1:9002/user                                  │
├────────────────────────────────────────────────────────────────────┤
│                                                                    │
│   ┌──────────────────────────────────────────────────────────┐    │
│   │  OAuth2 客户端演示                                        │    │
│   │  首页 | 消息管理 | 用户信息 | admin | 退出登录             │    │
│   └──────────────────────────────────────────────────────────┘    │
│                                                                    │
│   ┌─────────────────────────────────────────────────────────┐     │
│   │  OAuth2 用户属性                                         │     │
│   │  ─────────────────────────────────────────────────────  │     │
│   │  sub              admin                                 │     │
│   │  aud              [messaging-client]                    │     │
│   │  azp              messaging-client                      │     │
│   │  auth_time        2026-07-25T04:52:29Z                  │     │
│   │  iss              http://localhost:9000                 │     │
│   │  nonce            xxxxx                                 │     │
│   │  acr              0                                     │     │
│   │  sid              xxxxx                                 │     │
│   │  email            admin@example.com                     │     │
│   │  email_verified   false                                 │     │
│   │  name             admin                                 │     │
│   │  preferred_username admin                               │     │
│   │  given_name       admin                                 │     │
│   │  locale           en                                    │     │
│   └─────────────────────────────────────────────────────────┘     │
│                                                                    │
│   ┌─────────────────────────────────────────────────────────┐     │
│   │  资源服务器用户信息                                       │     │
│   │  ─────────────────────────────────────────────────────  │     │
│   │  sub              admin                                 │     │
│   │  username         admin                                 │     │
│   │  issuer           http://localhost:9000                 │     │
│   │  expiresAt        2026-07-25T05:52:29Z                  │     │
│   │  scopes           [profile, message.read, message.write] │     │
│   └─────────────────────────────────────────────────────────┘     │
│                                                                    │
└────────────────────────────────────────────────────────────────────┘
```

**请求：** `GET http://127.0.0.1:9002/user`
**响应：** `HTTP 200`
**说明：** 页面展示两部分信息：
- **OAuth2 用户属性**：来自 ID Token 的 claims（sub, aud, iss, email 等）
- **资源服务器用户信息**：通过 Access Token 调用 `/api/user/info` 获取（sub, scopes, expiresAt）

![用户信息页](img/06_user_page.png)

### 7.9 步骤八：访问受保护的消息 API

```
┌────────────────────────────────────────────────────────────────────┐
│  HTTP/1.1 200 OK                                                   │
│  URL: http://127.0.0.1:9002/messages                               │
├────────────────────────────────────────────────────────────────────┤
│                                                                    │
│   ┌──────────────────────────────────────────────────────────┐    │
│   │  创建新消息                                               │    │
│   │  标题: [________________]                                 │    │
│   │  内容: [________________]                                 │    │
│   │  类型: [普通 ▼]                                           │    │
│   │       [创建消息]                                          │    │
│   └──────────────────────────────────────────────────────────┘    │
│                                                                    │
│   ┌──────────────────────────────────────────────────────────┐    │
│   │  消息列表                                                 │    │
│   │  ┌────┬──────────┬────────┬────────────┬──────┬────────┐ │    │
│   │  │ ID │ 标题     │ 类型   │ 状态       │ 作者 │ 时间   │ │    │
│   │  ├────┼──────────┼────────┼────────────┼──────┼────────┤ │    │
│   │  │  1 │ 系统公告  │ NORMAL │ PUBLISHED  │  1   │ ...    │ │    │
│   │  │  2 │ 重要通知  │ URGENT │ PUBLISHED  │  1   │ ...    │ │    │
│   │  │  3 │ 测试消息  │ NORMAL │ DRAFT      │  2   │ ...    │ │    │
│   │  └────┴──────────┴────────┴────────────┴──────┴────────┘ │    │
│   └──────────────────────────────────────────────────────────┘    │
│                                                                    │
└────────────────────────────────────────────────────────────────────┘
```

**请求：** `GET http://127.0.0.1:9002/messages`
**响应：** `HTTP 200`
**内部调用链：**
```
/messages → MessageController → ResourceServerClient.getMessages()
  → 从 SecurityContext 获取 Access Token
  → GET http://localhost:9001/api/messages
    Authorization: Bearer eyJhbGciOiJSUzI1NiJ9...
  → 资源服务器验证 JWT 签名 + scope 权限
  → 返回消息列表 JSON
  → 客户端渲染为 HTML 表格
```

![消息列表页](img/07_messages_page.png)

### 7.10 步骤九：直接验证 JWT（无 Token 应返回 401）

```bash
$ curl -i http://localhost:9001/api/messages

HTTP/1.1 401 Unauthorized
WWW-Authenticate: Bearer error="invalid_token", error_description="An error occurred while attempting to decode the Jwt"
```

**说明：** 资源服务器正确拒绝无 Token 请求，JWT 验证过滤器生效。

![资源服务器401](img/08_resource_401.png)

### 7.11 步骤十：验证 JWKS 公钥端点

```bash
$ curl -s http://localhost:9000/oauth2/jwks | python -m json.tool

{
    "keys": [
        {
            "kty": "RSA",
            "e": "AQAB",
            "kid": "8b9eab17-398a-4fd6-b1c7-0056394ec964",
            "n": "zxRN6e0KIa7wwUmVuxBfYjhALVijvD5MBEa1q_bCcsYUzZKumF..."
        }
    ]
}
```

**说明：** JWKS 端点暴露 RSA 公钥，资源服务器定期从此端点获取公钥验证 JWT 签名。

### 7.12 完整验证结果汇总

| 步骤 | 操作 | 请求 | 结果 |
|------|------|------|------|
| 1 | 访问客户端首页 | `GET /` | ✅ HTTP 200 |
| 2 | 点击 OAuth2 登录 | `GET /oauth2/authorization/messaging-client-oidc` | ✅ HTTP 302 → 授权服务器 |
| 3 | 到达登录页 | `GET /login` | ✅ HTTP 200 |
| 4 | 提交登录 | `POST /login` (admin/123456) | ✅ HTTP 302 → 授权端点 |
| 5 | 授权确认 | `POST /oauth2/authorize` (同意) | ✅ HTTP 302 → 携带 code |
| 6 | code 换 token | `GET /login/oauth2/code/...?code=...` | ✅ 内部自动换 token |
| 7 | 访问用户信息 | `GET /user` | ✅ HTTP 200 (显示 admin) |
| 8 | 访问消息 API | `GET /messages` | ✅ HTTP 200 (显示消息数据) |
| 9 | 无 Token 访问资源 | `GET /api/messages` | ✅ HTTP 401 (JWT 验证生效) |
| 10 | JWKS 公钥 | `GET /oauth2/jwks` | ✅ HTTP 200 (RSA 公钥) |

---

## 8. 数据库设计

### 7.1 业务表（本项目自建）

| 表名 | 说明 |
|------|------|
| `sys_user` | 用户表，实现 UserDetails |
| `sys_role` | 角色表 |
| `sys_permission` | 权限表 |
| `sys_user_role` | 用户-角色关联表 |
| `sys_role_permission` | 角色-权限关联表 |
| `sys_message` | 消息表 |

### 7.2 OAuth2 系统表（Spring Authorization Server 自动创建）

| 表名 | 说明 |
|------|------|
| `oauth2_registered_client` | 注册的客户端信息 |
| `oauth2_authorization` | 授权信息（Token、授权码等） |
| `oauth2_authorization_consent` | 用户授权确认记录 |

---

## 9. API 接口

### 8.1 授权服务器端点

| 端点 | 方法 | 说明 |
|------|------|------|
| `GET /login` | GET | 登录页面 |
| `GET /oauth2/authorize` | GET | 授权端点（发起授权码流程） |
| `POST /oauth2/token` | POST | 令牌端点（code 换 token） |
| `GET /oauth2/jwks` | GET | JWKS 公钥端点 |
| `GET /userinfo` | GET | OIDC 用户信息端点 |
| `GET /oauth2/consent` | GET | 授权确认页面 |

### 8.2 资源服务器 API（需 Bearer Token）

| 端点 | 方法 | 权限 | 说明 |
|------|------|------|------|
| `/api/messages` | GET | SCOPE_message.read | 消息列表 |
| `/api/messages` | POST | SCOPE_message.write | 创建消息 |
| `/api/messages/{id}` | GET | SCOPE_message.read | 单条消息 |
| `/api/messages/{id}` | PUT | SCOPE_message.write | 更新消息 |
| `/api/messages/{id}` | DELETE | SCOPE_message.write | 删除消息 |
| `/api/user/info` | GET | SCOPE_profile | 当前用户信息 |
| `/api/user/profile` | GET | SCOPE_profile | JWT 声明信息 |

### 8.3 客户端页面

| 端点 | 说明 |
|------|------|
| `http://127.0.0.1:9002/` | 首页 |
| `http://127.0.0.1:9002/messages` | 消息管理（需登录） |
| `http://127.0.0.1:9002/user` | 用户信息（需登录） |

---

## 10. 核心设计说明

### 9.1 用户认证

- 从内存用户升级到数据库用户存储
- `SysUser` 实现 `UserDetails` 接口
- `CustomUserDetailsService` 从数据库加载用户及角色
- 密码使用 BCrypt 加密

### 9.2 JWT 配置

- 使用 RSA 2048 位非对称加密
- 启动时动态生成密钥对
- 资源服务器通过 JWKS 端点获取公钥验证签名

### 9.3 单体模式设计

- `allinone` 模块依赖 `server` + `resource`
- `resource` 的 `ResourceServerConfig` 标注 `@Profile("!allinone")`
- `allinone` 激活 `allinone` profile，resource 的独立安全配置不加载
- 授权服务器的 `defaultSecurityFilterChain` 已包含 JWT 验证，统一处理所有请求

### 9.4 权限控制

- RBAC 模型：用户 -> 角色 -> 权限
- 方法级权限：`@PreAuthorize("hasAuthority('SCOPE_message.read')")`
- Scope 权限来自 OAuth2 授权范围
- Role 权限来自数据库角色配置

---

## 11. 名词解释

本文档对项目中使用的 OAuth2 / Spring Security 相关术语进行详细解释。

### 10.1 核心角色（Roles）

OAuth2 协议定义了四个核心角色：

| 角色 | 英文 | 本项目对应 | 说明 |
|------|------|-----------|------|
| **资源所有者** | Resource Owner | 用户（admin/user） | 拥有受保护资源的最终用户，授权第三方应用访问其资源 |
| **客户端** | Client | b21-oauth2-client (9002) | 代表资源所有者访问受保护资源的应用，需获得用户授权 |
| **授权服务器** | Authorization Server | b21-oauth2-server (9000) | 认证用户并签发 Access Token 的服务器 |
| **资源服务器** | Resource Server | b21-oauth2-resource (9001) | 托管受保护资源、验证 Token 并响应请求的服务器 |

```
资源所有者（用户）
    │ 授权
    ▼
客户端 ──── 请求 Token ────> 授权服务器（认证用户 + 签发 Token）
    │                              │
    │ 使用 Token 访问资源           │ 暴露 JWKS 公钥
    ▼                              │
资源服务器 <──── 验证签名 ──────────┘
```

### 10.2 授权模式（Grant Types）

OAuth2 定义了多种授权模式，本项目支持以下四种：

**授权码模式（Authorization Code Grant）** — 最常用，适用于有后端的 Web 应用

```
1. 客户端将用户重定向到授权服务器的 /oauth2/authorize
2. 用户登录并同意授权
3. 授权服务器返回一个一次性授权码（code）到客户端的 redirect_uri
4. 客户端用 code 到 /oauth2/token 换取 Access Token
```

- **安全性最高**：Token 不经过用户浏览器，通过后端直接交换
- **本项目配置**：`messaging-client` 客户端使用此模式

**客户端凭证模式（Client Credentials Grant）** — 服务间调用，无用户参与

```
客户端 → POST /oauth2/token (grant_type=client_credentials + client_id + client_secret)
      ← 返回 Access Token
```

- **适用场景**：微服务之间的后台调用、定时任务
- **本项目配置**：`messaging-client` 支持此模式

**刷新令牌模式（Refresh Token Grant）** — 用于续期 Access Token

```
客户端 → POST /oauth2/token (grant_type=refresh_token + refresh_token)
      ← 返回新的 Access Token + 新的 Refresh Token
```

- **Access Token**：短期有效（通常几分钟到几小时）
- **Refresh Token**：长期有效（通常几天到几个月）
- **本项目配置**：`messaging-client` 和 `device-message-client` 均支持

**设备码模式（Device Code Grant）** — 适用于输入受限的设备（如智能电视）

```
设备 → POST /oauth2/device_authorization → 获取 user_code 和 verification_uri
设备显示 user_code 和 URL
用户在另一台设备（手机/电脑）上打开 URL 并输入 user_code 授权
设备轮询 /oauth2/token 直到用户完成授权 → 获取 Token
```

- **本项目配置**：`device-message-client` 使用此模式（公共客户端，无密钥）

### 10.3 令牌相关（Tokens）

**Access Token（访问令牌）**
- 客户端用来访问资源服务器的"通行证"
- 本项目使用 JWT 格式，通过 `Authorization: Bearer {token}` 携带
- 自包含（Self-contained），资源服务器无需查询数据库即可验证

**Refresh Token（刷新令牌）**
- 用于在 Access Token 过期后获取新的 Token，无需用户重新登录
- 必须安全存储，泄露后可长期获取新 Token

**ID Token（身份令牌）**
- OIDC 协议引入，用于向客户端传递用户身份信息
- JWT 格式，包含用户标识（sub）、签发时间（iat）、过期时间（exp）等
- 与 Access Token 区别：ID Token 用于客户端识别用户，Access Token 用于访问资源服务器

### 10.4 JWT（JSON Web Token）

JSON Web Token 是一种开放标准（RFC 7519），用于在各方之间安全地传输信息。

```
eyJhbGciOiJSUzI1NiJ9.      ← Header（头部）：声明令牌类型和签名算法
eyJzdWIiOiIxIiwibmFtZSI6...  ← Payload（载荷）：包含声明（Claims）
SflKxwRJSMeKKF2QT4fwpMe...  ← Signature（签名）：私钥签名，确保不被篡改
```

三部分用 `.` 分隔，均使用 Base64URL 编码。

本项目使用 RSA 非对称加密签名 JWT：

| 密钥 | 位置 | 用途 |
|------|------|------|
| **私钥** | 授权服务器（保密） | 对 JWT 进行数字签名 |
| **公钥** | 通过 JWKS 端点公开 | 资源服务器验证 JWT 签名 |

### 10.5 JWKS（JSON Web Key Set）

JWKS 是授权服务器暴露公钥的标准方式，端点为 `/oauth2/jwks`。

```json
{
  "keys": [
    {
      "kty": "RSA",
      "kid": "key-id-1",
      "use": "sig",
      "n": "modulus...",
      "e": "AQAB"
    }
  ]
}
```

**kid**（Key ID）：标识具体的密钥，支持密钥轮换（定期更换密钥对，新旧密钥共存一段时间）。

### 10.6 Scope（授权范围）

Scope 定义了客户端请求的权限范围，用户在授权确认页面上可以看到并选择。

**OIDC 标准 Scope**

| Scope | 说明 |
|-------|------|
| `openid` | OIDC 必须，签发 ID Token |
| `profile` | 获取用户基本资料（姓名、头像等） |
| `email` | 获取用户邮箱 |
| `phone` | 获取用户手机号 |

**自定义 Scope**

| Scope | 说明 |
|-------|------|
| `message.read` | 读取消息 |
| `message.write` | 创建和修改消息 |

**Spring Security 中的 Scope 映射**

Spring Security 将 JWT 中的 scope 自动转换为 `SCOPE_` 前缀的 GrantedAuthority：

```
JWT claim:  "scope": "message.read"
     ↓
Authority:  "SCOPE_message.read"
     ↓
@PreAuthorize("hasAuthority('SCOPE_message.read')")
```

### 10.7 客户端类型（Client Types）

**机密客户端（Confidential Client）**
- 能够安全保管客户端密钥的应用，运行在服务端
- 认证方式：`client_secret_basic` 或 `client_secret_post`
- 本项目：`messaging-client`（密钥: 123456）

**公共客户端（Public Client）**
- 无法安全保管客户端密钥的应用，运行在用户设备（手机 App、SPA）
- 认证方式：`none`（无密钥），依赖 PKCE 防止授权码拦截攻击
- 本项目：`device-message-client`

### 10.8 Spring Security 核心接口

**UserDetails** — Spring Security 的用户抽象接口，包含用户名、密码、权限列表和账户状态。本项目中 `SysUser` 实体直接实现此接口。

**UserDetailsService** — 加载用户详情的接口：

```java
UserDetails loadUserByUsername(String username);
```

本项目中 `CustomUserDetailsService` 实现此接口，从数据库加载用户。

**GrantedAuthority** — 权限的抽象表示：

| 类型 | 示例 | 使用方式 |
|------|------|----------|
| Role（角色） | `ROLE_ADMIN`, `ROLE_USER` | `hasRole('ADMIN')`（自动补全 ROLE_ 前缀） |
| Scope（权限） | `SCOPE_message.read` | `hasAuthority('SCOPE_message.read')` |

**SecurityContextHolder** — 存储当前线程的认证信息：

```
SecurityContextHolder
    └── SecurityContext
            └── Authentication（认证令牌）
                    ├── principal（用户身份）
                    ├── credentials（凭证）
                    └── authorities（权限列表）
```

### 10.9 OIDC（OpenID Connect）

OIDC 是构建在 OAuth2 之上的身份认证层，增加了：

- **ID Token**：标准化的用户身份令牌（JWT 格式）
- **UserInfo 端点**：`/userinfo`，通过 Access Token 获取用户信息
- **标准 Scope**：`openid`, `profile`, `email`, `phone`
- **发现端点**：`/.well-known/openid-configuration`，暴露服务器配置

### 10.10 其他重要概念

**redirect_uri（回调地址）**

授权码模式下，授权服务器在用户授权后重定向回客户端的地址。OAuth 2.1 要求精确匹配，不能使用通配符。

- `http://127.0.0.1:9002/login/oauth2/code/messaging-client-oidc`（客户端回调）
- `http://127.0.0.1:9003/login/oauth2/code/messaging-client-oidc`（单体回调）

**PKCE（Proof Key for Code Exchange）**

用于公共客户端防止授权码拦截攻击的扩展机制。客户端生成 `code_verifier` 和 `code_challenge`，授权请求时发送 `code_challenge`，令牌交换时发送 `code_verifier`，授权服务器验证两者匹配才签发 Token。

**Consent（授权确认）**

用户在授权服务器上确认授予客户端哪些权限的过程。当客户端配置 `requireAuthorizationConsent=true` 时触发，展示 scope 列表供用户勾选。授权确认记录存储在 `oauth2_authorization_consent` 表。

**Bearer Token（不记名令牌）**

一种 HTTP 认证方案，请求头格式：`Authorization: Bearer eyJhbGciOiJSUzI1NiJ9...`。"Bearer" 表示"持有此令牌的人即可访问"，因此必须通过 HTTPS 传输防止泄露。

---

## 12. 常见问题

### Q: 如何添加新的 OAuth2 客户端？
A: 修改 `AuthorizationConfig.java` 的 `registeredClientRepository` 方法，添加新的 `RegisteredClient` 配置。重启后自动更新数据库。

### Q: 单体模式下 OAuth2 流程是否可用？
A: 可以。allinone:9003 同时作为授权服务器和客户端回调地址，已配置支持 `http://127.0.0.1:9003/login/oauth2/code/messaging-client-oidc`。

### Q: 数据库表如何初始化？
A: 启动 server 或 allinone 时，`spring.sql.init` 会自动执行 `schema.sql`（建表）和 `data.sql`（初始数据）。使用 `INSERT IGNORE` 避免重复插入。

### Q: 资源服务器如何验证 JWT？
A: 微服务模式下通过 `jwkSetUri("http://localhost:9000/oauth2/jwks")` 获取公钥。单体模式下由授权服务器的本地 `JwtDecoder` 处理。

### Q: JWT 签名密钥为什么每次启动都重新生成？
A: 当前使用 `generateRsaKey()` 动态生成，方便演示。生产环境应使用固定密钥（从文件或 Keystore 加载），否则重启后旧 JWT 全部失效。

### Q: 授权码和令牌存储在哪里？
A: 授权码和令牌信息存储在数据库表 `oauth2_authorization` 中，由 `JdbcOAuth2AuthorizationService` 管理。客户端信息存储在 `oauth2_registered_client`，授权确认记录存储在 `oauth2_authorization_consent`。

---

## 13. 架构对比：OAuth2 Server vs Sa-Token Demo

本项目（`b21-springboot3-oauth2`）与 `a30-sa-token/a3001-sa-token-demo` 共享**完全相同的 RBAC 数据模型**（用户、角色、权限码），方便对比两种不同架构的实现差异。

### 13.1 对比总览

| 对比维度 | b21-oauth2-server (本项目) | a3001-sa-token-demo (参考) |
|---------|--------------------------|---------------------------|
| **安全框架** | Spring Security 6 + Spring Authorization Server | Sa-Token (sa-token-spring-boot-starter) |
| **认证方式** | 表单登录 + OAuth2 授权码模式 | Sa-Token 登录（StpUtil.login） |
| **权限加载** | UserDetailsService → DB 加载角色+权限码 → GrantedAuthority | StpInterface → DB 加载 roleKey + perms |
| **权限控制** | @PreAuthorize("hasAuthority('xxx')") + URL pattern | 拦截器 + sys_menu perms 校验 |
| **超管放行** | 由权限码全集隐式覆盖（超管角色绑定全部菜单） | 拦截器中显式判断 superAdminRoles |
| **令牌格式** | JWT（RSA 非对称签名） | Sa-Token 自定义格式（可配 JWT） |
| **会话管理** | Spring Security Session + 可选 JWT 无状态 | Sa-Token Token（支持 Redis 持久化） |
| **适用场景** | 企业级 OAuth2 生态、多客户端、SSO | 轻量级单体/微服务权限、快速开发 |
| **数据库表** | 统一 RBAC 5 表 + OAuth2 3 表 | 统一 RBAC 5 表 |
| **测试端口** | 9000 | 13001 |

### 13.2 权限校验对比

**b21-oauth2-server（Spring Security 方式）：**
```java
@PreAuthorize("hasAuthority('goods:get')")
@GetMapping("/get")
public Map<String, String> get() { ... }
```

**a3001-sa-token-demo（Sa-Token 方式）：**
```java
// 拦截器自动从 sys_menu 表查询当前 URI 对应的 perms，然后：
StpUtil.checkPermission(menu.getPerms());
```

### 13.3 统一 RBAC 数据

两者共享相同的测试账号和权限体系（见 6.4 节），可以直接用相同的账号在两个系统上对照验证权限效果。

RBAC 测试用例（两个系统通用）：

| 测试用户 | 角色 | goods/get | goods/add | orders/get | orders/add | admin/get |
|---------|------|-----------|-----------|------------|------------|-----------|
| jim | SUPER_ADMIN | ✅ | ✅ | ✅ | ✅ | ✅ |
| lucy | GOODS_ADMIN | ✅ | ✅ | ❌ | ❌ | ❌ |
| tom | ORDER_ADMIN | ❌ | ❌ | ✅ | ✅ | ❌ |
| jack | GOODS_VIEWER | ✅ | ❌ | ❌ | ❌ | ❌ |
| alice | ORDER_VIEWER | ❌ | ❌ | ✅ | ❌ | ❌ |
| dave | ACCOUNT_ADMIN | ❌ | ❌ | ❌ | ❌ | ✅ |
| eric | ACCOUNT | ❌ | ❌ | ❌ | ❌ | ❌ |

---

## 14. 参考文档

- [Spring Security OAuth2 Authorization Server](https://docs.spring.io/spring-authorization-server/docs/current/reference/html/)
- [MyBatis-Plus 官方文档](https://baomidou.com/)
- [Spring Boot 3 官方文档](https://docs.spring.io/spring-boot/docs/current/reference/html/)
- [OAuth 2.0 规范 (RFC 6749)](https://datatracker.ietf.org/doc/html/rfc6749)
- [OpenID Connect 核心规范](https://openid.net/specs/openid-connect-core-1_0.html)
- [JWT 规范 (RFC 7519)](https://datatracker.ietf.org/doc/html/rfc7519)
- [Sa-Token 官方文档](https://sa-token.cc/)