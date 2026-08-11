# a34-keycloak：Spring Boot 2 + Keycloak 单点登录（SSO）+ 多业务权限

本项目演示两个 Spring Boot 2.7 应用通过 **Keycloak 26** 实现单点登录（SSO），共用同一个用户 Realm 和 Client，但**各自拥有独立的业务功能和权限模型**。

## 业务场景

| 应用 | 业务系统 | 端口 | 业务角色 | 权限 |
|------|----------|------|----------|------|
| **App1** `a34-01-keycloak` | CMS 内容管理系统 | 13401 | `cms-viewer` | article:view |
| | | | `cms-editor` | article:view, create, edit |
| | | | `cms-admin` | article:view, create, edit, delete, publish |
| **App2** `a34-02-keycloak` | 电商订单系统 | 13402 | `order-viewer` | order:view |
| | | | `order-manager` | order:view, ship, refund, cancel, export |

**SSO 效果**：用户登录 App1 后，访问 App2 时 Keycloak 自动认可已有会话，无需再次输入密码。两个应用根据各自配置的角色返回**不同的业务权限**。

## 目录

- [一、架构概览](#一架构概览)
- [二、技术栈](#二技术栈)
- [三、项目结构](#三项目结构)
- [四、Keycloak 配置](#四keycloak-配置)
  - [4.1 Docker 部署 Keycloak](#41-docker-部署-keycloak)
  - [4.2 Realm / Client / Role / User 创建](#42-realm--client--role--user-创建)
  - [4.3 业务角色设计](#43-业务角色设计)
- [五、Spring Boot 应用配置](#五spring-boot-应用配置)
  - [5.1 依赖](#51-依赖)
  - [5.2 application.yml 配置项说明](#52-applicationyml-配置项说明)
  - [5.3 受保护资源与角色约束](#53-受保护资源与角色约束)
- [六、SSO 验证步骤](#六sso-验证步骤)
- [七、踩坑记录](#七踩坑记录)
  - [7.1 redirect_uri 不匹配（Keycloak 26 + Adapter 21.0.1）](#71-redirect_uri-不匹配keycloak-26--adapter-2101)
  - [7.2 URL 通配符 ** 不被 Keycloak 支持](#72-url-通配符--不被-keycloak-支持)
- [八、关键知识点](#八关键知识点)
- [九、名词解释](#九名词解释)
  - [9.1 Keycloak 核心术语](#91-keycloak-核心术语)
  - [9.2 OAuth 2.0 / OpenID Connect 术语](#92-oauth-20--openid-connect-术语)
  - [9.3 认证与会话术语](#93-认证与会话术语)
  - [9.4 本项目专有名词](#94-本项目专有名词)
- [十、常见问题排查](#十常见问题排查)
- [十一、HTML 测试页面](#十一html-测试页面)
- [十二、自定义登录主题（Keycloak Theme）](#十二自定义登录主题keycloak-theme)
  - [12.1 为什么需要自定义](#121-为什么需要)
  - [12.2 主题类型](#122-主题类型)
  - [12.3 Docker Compose 挂载方式](#123-docker-compose-挂载方式)
  - [12.4 主题目录结构](#124-主题目录结构)
  - [12.5 切换主题](#125-切换主题)
- [十三、参考资源](#十三参考资源)

---

---

## 一、架构概览

```
┌─────────────────────────┐   ┌─────────────────────────┐
│  App 3401 (CMS)         │   │  App 3402 (Shop)        │
│  内容管理系统            │   │  电商订单系统            │
│  (port 13401)           │   │  (port 13402)           │
│                         │   │                         │
│  /cms/public/*          │   │  /shop/public/*         │  ← 公开接口
│  /cms/articles          │   │  /shop/orders           │  ← 需业务角色
│  /cms/admin             │   │  /shop/admin            │  ← 需管理员角色
│                         │   │                         │
│  角色: cms-viewer       │   │  角色: order-viewer     │
│       cms-editor        │   │       order-manager     │
│       cms-admin         │   │                         │
└───────────┬─────────────┘   └─────────────┬───────────┘
            │                               │
            │    ┌──────────────────────┐   │
            └───►│  Keycloak 26         │◄──┘
                 │  (port 16300)        │
                 │                      │
                 │  Realm: Test_a       │
                 │  Client:             │
                 │   ms-content-sample  │
                 └──────────────────────┘
```

**SSO 流程**：
1. 用户访问 App1 的 `/cms/articles` → 被重定向到 Keycloak 登录页
2. 用户输入用户名密码 → Keycloak 认证成功，设置会话 Cookie，回调 App1
3. App1 用授权码换取 Token，根据 `cms-*` 角色返回**文章管理权限** → 访问成功
4. 用户访问 App2 的 `/shop/orders` → 被重定向到 Keycloak
5. Keycloak 发现已有活跃会话 → **自动认可，无需再次登录**，直接回调 App2
6. App2 用授权码换取 Token，根据 `order-*` 角色返回**订单管理权限** → SSO 生效

---

## 二、技术栈

| 组件 | 版本 |
|------|------|
| Spring Boot | 2.7.18 |
| Java | 21 |
| Keycloak Server | 26.x（Docker 部署） |
| Keycloak Spring Boot Adapter | 25.0.3（keycloak-adapter-bom） |
| Maven | 多模块项目 |

---

## 三、项目结构

```
a34-keycloak/
├── pom.xml                          # 父 POM，管理 keycloak-adapter-bom 版本
├── README.md                        # 本文档
├── a34-01-keycloak/                 # 应用1（端口 13401）
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/github/axinger/
│       │   ├── A3401Application.java
│       │   ├── config/
│       │   │   └── FilterConfig.java        # 注册 iss 参数过滤 Filter
│       │   ├── filter/
│       │   │   └── KeycloakRedirectUriFilter.java  # 修复 redirect_uri 的 Filter
│       │   └── controller/
│       │       ├── LoginController.java     # /a（公开） + /articles（受保护）
│       │       └── LogoutController.java    # 登出（已注释）
│       └── resources/
│           └── application.yml
└── a34-02-keycloak/                 # 应用2（端口 13402）
    └── ...（结构同上）
```

---

## 四、Keycloak 配置

### 4.1 Docker 部署 Keycloak

使用 Keycloak 26 镜像，管理账号 `admin` / `admin123`：

```bash
docker run -d --name keycloak26 \
  -p 16300:8080 \
  -e KC_BOOTSTRAP_ADMIN_USERNAME=admin \
  -e KC_BOOTSTRAP_ADMIN_PASSWORD=admin123 \
  quay.io/keycloak/keycloak:26 start-dev
```

> **注意**：Keycloak 26 默认使用 `/auth` 路径前缀已被移除（新版已无 `/auth`），但本项目配置保留 `/auth` 前缀仍可正常工作。

### 4.2 Realm / Client / Role / User 创建

通过 Keycloak Admin REST API 创建（需先获取 master realm 的 admin token）：

#### ① 获取 Admin Token

```bash
curl -s http://localhost:16300/auth/realms/master/protocol/openid-connect/token \
  -X POST \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=admin-cli&username=admin&password=admin123"
```

#### ② 创建 Realm `Test_a`

```bash
curl -s -X POST http://localhost:16300/auth/admin/realms \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"realm": "Test_a", "enabled": true, "sslRequired": "none"}'
```

#### ③ 创建 Client `ms-content-sample`

```bash
curl -s -X POST http://localhost:16300/auth/admin/realms/Test_a/clients \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "clientId": "ms-content-sample",
    "enabled": true,
    "publicClient": true,
    "protocol": "openid-connect",
    "standardFlowEnabled": true,
    "directAccessGrantsEnabled": true,
    "redirectUris": [
      "http://localhost:13401/*",
      "http://localhost:13402/*",
      "http://keycloak.local:13401/*",
      "http://keycloak.local:13402/*"
    ],
    "webOrigins": [
      "http://localhost:13401",
      "http://localhost:13402",
      "http://keycloak.local:13401",
      "http://keycloak.local:13402"
    ]
  }'
```

**关键配置说明**：

| 配置项 | 值 | 说明 |
|--------|-----|------|
| `publicClient` | `true` | 公开客户端（无 client-secret），适合前端/SPA |
| `standardFlowEnabled` | `true` | 启用授权码模式（Authorization Code Flow） |
| `directAccessGrantsEnabled` | `true` | 启用密码模式（Resource Owner Password Credentials） |
| `redirectUris` | 两个应用地址 | 允许的回调地址白名单（通配符匹配） |
| `webOrigins` | 两个应用地址 | 允许的 Web 来源（CORS） |

#### ④ 创建 Realm Role `user-role`

```bash
curl -s -X POST http://localhost:16300/auth/admin/realms/Test_a/roles \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name": "user-role", "description": "Standard user role for SSO apps"}'
```

#### ⑤ 创建用户 `testuser` 并分配角色

```bash
# 创建用户
curl -s -X POST http://localhost:16300/auth/admin/realms/Test_a/users \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "enabled": true,
    "email": "testuser@example.com",
    "firstName": "Test",
    "lastName": "User",
    "credentials": [{"type": "password", "value": "password123", "temporary": false}]
  }'

# 分配角色（Keycloak 26 需通过 role-mappings 接口单独分配）
USER_ID=$(curl -s "http://localhost:16300/auth/admin/realms/Test_a/users?username=testuser" \
  -H "Authorization: Bearer $TOKEN" | python -c "import sys,json; print(json.load(sys.stdin)[0]['id'])")

ROLE_JSON=$(curl -s "http://localhost:16300/auth/admin/realms/Test_a/roles/user-role" \
  -H "Authorization: Bearer $TOKEN")

curl -s -X POST "http://localhost:16300/auth/admin/realms/Test_a/users/$USER_ID/role-mappings/realm" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "[$ROLE_JSON]"
```

> **注意**：Keycloak 26 创建用户时，请求体中的 `realmRoles` 字段**不会**自动生效，必须通过 `/role-mappings/realm` 接口显式分配角色。

#### ⑥ 创建业务角色并分配

本项目为两个应用设计了独立的业务角色体系：

```bash
# === App1: CMS 内容管理角色 ===
curl -s -X POST http://localhost:13400/auth/admin/realms/Test_a/roles \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name": "cms-viewer", "description": "CMS 文章浏览者"}'

curl -s -X POST http://localhost:16300/auth/admin/realms/Test_a/roles \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name": "cms-editor", "description": "CMS 文章编辑者"}'

curl -s -X POST http://localhost:16300/auth/admin/realms/Test_a/roles \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name": "cms-admin", "description": "CMS 管理员"}'

# === App2: 订单管理角色 ===
curl -s -X POST http://localhost:16300/auth/admin/realms/Test_a/roles \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name": "order-viewer", "description": "订单查看者"}'

curl -s -X POST http://localhost:16300/auth/admin/realms/Test_a/roles \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name": "order-manager", "description": "订单经理"}'

# === 批量分配给 testuser（使用角色 ID）===
ROLES_JSON=$(curl -s "http://localhost:16300/auth/admin/realms/Test_a/roles" \
  -H "Authorization: Bearer $TOKEN" | python -c "
import sys, json
roles = json.load(sys.stdin)
filtered = [r for r in roles if r['name'] in ['cms-viewer','cms-editor','cms-admin','order-viewer','order-manager']]
result = [{'id': r['id'], 'name': r['name'], 'clientRole': False} for r in filtered]
print(json.dumps(result))
")

curl -s -X POST "http://localhost:16300/auth/admin/realms/Test_a/users/$USER_ID/role-mappings/realm" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "$ROLES_JSON"
```

### 4.3 业务角色设计

两个应用共用同一个用户，但通过**不同的 Realm 角色**实现业务权限隔离：

```
testuser
 │
 ├── CMS 内容管理角色
 │    ├── cms-viewer   → article:view
 │    ├── cms-editor   → article:view, create, edit
 │    └── cms-admin    → article:view, create, edit, delete, publish
 │
 └── 电商订单管理角色
      ├── order-viewer   → order:view
      └── order-manager  → order:view, ship, refund, cancel, export
```

**设计原则**：
- 角色命名带业务前缀（`cms-` / `order-`），避免跨应用冲突
- 每个应用只检查自己业务前缀的角色
- 同一用户在不同应用中拥有不同的权限集合

**权限对照表**：

| 应用 | 角色 | 权限 |
|------|------|------|
| App1 CMS | `cms-viewer` | 查看文章 |
| App1 CMS | `cms-editor` | 查看、创建、编辑文章 |
| App1 CMS | `cms-admin` | 查看、创建、编辑、删除、发布文章 |
| App2 Shop | `order-viewer` | 查看订单 |
| App2 Shop | `order-manager` | 查看、发货、退款、取消、导出订单 |

---

## 五、Spring Boot 应用配置

### 5.1 依赖

```xml
<dependency>
    <groupId>org.keycloak</groupId>
    <artifactId>keycloak-spring-boot-starter</artifactId>
</dependency>
```

版本由父 POM 的 `keycloak-adapter-bom:25.0.3` 统一管理。

### 5.2 application.yml 配置项说明

```yaml
server:
  port: 13401  # App2 使用 13402

keycloak:
  public-client: true                  # 公开客户端，不发送 client-secret
  auth-server-url: http://keycloak.local:16300/auth  # Keycloak 地址
  realm: Test_a                        # Realm 名称
  resource: ms-content-sample          # Client ID
  securityConstraints:                 # 安全约束（URL 角色保护）
    - authRoles:
        - user-role                    # 访问需具备的角色
      securityCollections:
        - name: user-role-mappings
          patterns:
            - /articles               # 受保护的 URL 模式
```

**配置项详解**：

| 配置项 | 说明 |
|--------|------|
| `public-client` | `true` = 公开客户端（不持有 secret），适用于无法安全存储密钥的场景 |
| `auth-server-url` | Keycloak 认证服务器地址（含 `/auth` 上下文路径） |
| `realm` | 用户所在的 Realm（租户隔离单位） |
| `resource` | 对应的 Client ID |
| `securityConstraints` | 声明式安全约束：哪些 URL 需要哪些角色 |
| `authRoles` | 允许访问的角色列表 |
| `securityCollections.patterns` | 受保护的 URL 路径模式（Ant 风格） |

### 5.3 受保护资源与角色约束

本示例定义了两个端点：

```java
@GetMapping("/a")
public Object index() {
    return List.of(1);  // 公开接口，无需登录
}

@GetMapping("/articles")
public HashMap<Object, Object> search(Principal principal) {
    // 受保护接口，需登录且具备 user-role 角色
    if (principal instanceof KeycloakPrincipal) {
        AccessToken accessToken = ((KeycloakPrincipal<?>) principal)
            .getKeycloakSecurityContext().getToken();
        String username = accessToken.getPreferredUsername();
        Set<String> roles = accessToken.getRealmAccess().getRoles();
        log.info("当前登录用户：{}, 角色：{}", username, roles);
    }
    return null;
}
```

**访问控制矩阵**：

| 端点 | 未登录用户 | 已登录无角色 | 已登录有 user-role |
|------|-----------|-------------|-------------------|
| `/a` | ✓ 200 | ✓ 200 | ✓ 200 |
| `/articles` | → 302 登录 | ✗ 403 | ✓ 200 |

---

## 六、SSO 验证步骤

### 1. 启动应用

```bash
# 终端1：启动 App1
cd a34-01-keycloak && mvn spring-boot:run

# 终端2：启动 App2
cd a34-02-keycloak && mvn spring-boot:run
```

### 2. 验证公开接口

```bash
curl http://localhost:13401/a    # → [1] HTTP 200
curl http://localhost:13402/a    # → [1] HTTP 200
```

### 3. 验证受保护接口（触发登录）

```bash
curl -i http://localhost:13401/articles
# → HTTP 302 Location: http://keycloak.local:16300/auth/realms/Test_a/...（跳转登录）
```

### 4. 完整 SSO 流程（使用 Cookie 模拟浏览器会话）

```bash
# Step 1: 访问 App1 受保护资源 → 跳转 Keycloak
REDIRECT=$(curl -s -i -c cookies.txt http://localhost:13401/articles | grep -i "^location:" | sed 's/location: //i' | tr -d '\r')

# Step 2: 获取登录页 → 提取表单 action
LOGIN_PAGE=$(curl -s -c cookies.txt -b cookies.txt "$REDIRECT")
ACTION=$(echo "$LOGIN_PAGE" | grep -o 'action="[^"]*authenticate[^"]*"' | head -1 | sed 's/action="//;s/"$//;s/&amp;/\&/g')

# Step 3: 提交登录
APP_REDIRECT=$(curl -s -i -c cookies.txt -b cookies.txt -X POST "$ACTION" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "username=testuser&password=password123" \
  | grep -i "^location:" | sed 's/location: //i' | tr -d '\r')

# Step 4: App1 完成认证
curl -s -o /dev/null -c cookies.txt -b cookies.txt -L "$APP_REDIRECT"
# → HTTP 200（登录成功）

# Step 5: 访问 App2（使用同一 Cookie）→ SSO 自动登录，无需再次输入密码
curl -s -w "\nHTTP %{http_code}" -c cookies.txt -b cookies.txt http://localhost:13402/articles
# → HTTP 200（SSO 成功）
```

### 5. 验证结果

两个应用的日志均输出：

```
当前登录用户：testuser, 角色：[user-role, offline_access, default-roles-test_a, uma_authorization]
```

---

## 七、踩坑记录：Keycloak 26 + Adapter 25.0.3 的 redirect_uri 不匹配问题

### 7.1 现象

- 用户登录后，Keycloak 回调应用
- 应用尝试用授权码（code）换取 Token 时失败
- Keycloak 返回 `400 Bad Request`：`{"error":"invalid_grant","error_description":"Incorrect redirect_uri"}`
- 应用最终返回 **403 Forbidden**

### 7.2 根因分析

通过开启 `org.keycloak: TRACE` 日志，并在 Keycloak 服务端查看事件日志，发现：

```
Saved redirectUri: http://localhost:13401/articles
redirectUri parameter: http://localhost:13401/articles?iss=http%3A%2F%2Fkeycloak.local%3A16300%2Fauth%2Frealms%2FTest_a
```

**问题本质**：

Keycloak 26 遵循 [RFC 9207](https://datatracker.ietf.org/doc/html/rfc9207)（OAuth 2.0 Authorization Server Issuer Identification），在授权码回调 URL 中新增了 `iss`（issuer）参数。

Keycloak Spring Boot Adapter 25.0.3 在重构 `redirect_uri` 用于 Token 交换时，**没有剥离 `iss` 参数**，导致发送给 Token 端点的 `redirect_uri` 变成了：

```
http://localhost:13401/articles?iss=http%3A%2F%2Fkeycloak.local%3A16300%2Fauth%2Frealms%2FTest_a
```

Keycloak 服务端将此与最初保存的 `http://localhost:13401/articles` 比对，发现不匹配，拒绝交换。

**版本兼容性**：
- Keycloak Server ≥ 18 开始支持 RFC 9207 的 `iss` 参数
- Keycloak Java Adapter 25.0.3 **未适配**此变更
- 此问题在更高版本的 adapter 中已修复

### 7.3 解决方案

由于升级 adapter 版本可能引入其他兼容性风险，本方案采用 **Servlet Filter 前置剥离 `iss` 参数** 的方式修复。

#### KeycloakRedirectUriFilter.java

```java
package com.github.axinger.filter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

/**
 * Keycloak 26+ 在回调 URL 中添加 iss（issuer）参数（遵循 RFC 9207）。
 * Keycloak Spring Boot adapter 25.0.3 在重构 redirect_uri 时会把 iss 参数拼进去，
 * 导致 Keycloak 服务端校验 redirect_uri 不匹配（"Incorrect redirect_uri"）。
 *
 * 此 Filter 在 adapter 处理回调前移除 iss 参数，保证 redirect_uri 与最初请求一致。
 */
public class KeycloakRedirectUriFilter implements javax.servlet.Filter {

    @Override
    public void doFilter(javax.servlet.ServletRequest request,
                         javax.servlet.ServletResponse response,
                         FilterChain chain) throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        String iss = httpRequest.getParameter("iss");
        if (iss != null) {
            chain.doFilter(new HttpServletRequestWrapper(httpRequest) {
                @Override public String getParameter(String name) {
                    return "iss".equals(name) ? null : super.getParameter(name);
                }
                @Override public Map<String, String[]> getParameterMap() {
                    Map<String, String[]> map = new HashMap<>(super.getParameterMap());
                    map.remove("iss");
                    return map;
                }
                @Override public Enumeration<String> getParameterNames() {
                    return Collections.enumeration(getParameterMap().keySet());
                }
                @Override public String[] getParameterValues(String name) {
                    return "iss".equals(name) ? null : super.getParameterValues(name);
                }
                @Override public String getQueryString() {
                    String qs = super.getQueryString();
                    return qs == null ? null :
                        qs.replaceAll("&?iss=[^&]*", "").replaceFirst("^&", "");
                }
            }, response);
        } else {
            chain.doFilter(request, response);
        }
    }
}
```

#### FilterConfig.java（注册 Filter，确保最先执行）

```java
package com.github.axinger.config;

import com.github.axinger.filter.KeycloakRedirectUriFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FilterConfig {

    @Bean
    public FilterRegistrationBean<KeycloakRedirectUriFilter> keycloakRedirectUriFilter() {
        FilterRegistrationBean<KeycloakRedirectUriFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new KeycloakRedirectUriFilter());
        registration.addUrlPatterns("/*");
        registration.setOrder(Integer.MIN_VALUE);  // 最高优先级，先于 Keycloak 过滤器
        registration.setName("keycloakRedirectUriFilter");
        return registration;
    }
}
```

**设计要点**：
- `setOrder(Integer.MIN_VALUE)` 确保 Filter 在 Keycloak 认证链**之前**执行
- 仅在请求包含 `iss` 参数时才包装请求（无 `iss` 时零开销）
- 同时重写 `getParameter`、`getParameterMap`、`getQueryString` 确保所有读取路径都剥离 `iss`

#### 日志配置（调试用）

排查问题时建议开启以下日志级别（`application.yml`）：

```yaml
logging:
  level:
    org.keycloak: TRACE          # Keycloak adapter 详细日志
    org.springframework.security: DEBUG
    org.apache.http.wire: DEBUG  # HTTP 请求体（可见 Token 请求参数）
    org.apache.http.headers: DEBUG
```

### 7.2 URL 通配符 `**` 不被 Keycloak 支持

**现象**：配置 `securityCollections.patterns` 为 `/cms/admin/**` 时，启动日志出现 `Suspicious URL pattern` 警告，且该路径的安全约束不生效。

**根因**：Keycloak 的 `securityConstraints` 基于 Java EE Servlet 规范的 URL 映射，仅支持：
- `/path/*` — 单级路径通配
- `*.ext` — 扩展名匹配
- `/exact` — 精确匹配

**不支持** `**`（多级递归通配），这是 Spring Security 的 Ant 路径语法，不是 Servlet 规范的一部分。

**解决方案**：使用单级通配符 `*`，并将 Controller 路径改为单级：

```yaml
# ❌ 错误：Keycloak 不支持 **
patterns:
  - /cms/admin/**

# ✅ 正确：使用单级通配
patterns:
  - /cms/admin/*
```

```java
// Controller 对应单级路径
@GetMapping("/admin")  // 不是 /admin/dashboard
public Map<String, Object> adminDashboard(Principal principal) { ... }
```

---

## 八、关键知识点

### 8.1 SSO 的本质

单点登录的核心是 **IdP（Identity Provider）侧的会话保持**：
- 用户第一次登录时，Keycloak 在自己的域下设置 `KEYCLOAK_IDENTITY` / `KEYCLOAK_SESSION` Cookie
- 后续其他应用重定向到 Keycloak 时，Keycloak 发现已有活跃会话 → 直接颁发授权码，无需重新认证
- 每个应用各自用授权码换取 Token 并建立**本地会话**（JSESSIONID）

### 8.2 多应用 SSO 的前提条件

两个应用要实现 SSO，必须满足：
1. **同一 Realm**：用户、角色、客户端都在同一个 Realm 下
2. **同一 Client**（或 Client Scope 一致）：决定 Token 中的角色/权限信息相同
3. **Cookie 域可达**：Keycloak 的会话 Cookie 在 IdP 域下，浏览器每次请求 IdP 都会携带
4. **redirectUris 白名单**：每个应用的回调地址都必须在 Client 的 `redirectUris` 中注册

### 8.3 授权码模式（Authorization Code Flow）

```
Browser                    App1                      Keycloak
  |                          |                          |
  |── GET /articles ────────►|                          |
  |                          |── 302 redirect ────────►|
  |◄─────────────────────────|                          |
  |                          |                          |
  |── GET /auth/.../login ──────────────────────────►|
  |◄── login page ──────────────────────────────────|
  |                          |                          |
  |── POST credentials ─────────────────────────────►|
  |                          |                          |
  |                          |◄── 302 redirect (code) ──|
  |◄── 302 redirect ────────|                          |
  |                          |                          |
  |── GET /articles?code=xx ►|                          |
  |                          |── POST /token (code) ──►|
  |                          |◄── access_token ────────|
  |◄── 200 + session cookie |                          |
```

### 8.4 Keycloak 中的核心概念

| 概念 | 英文 / 缩写 | 中文说明 |
|------|-------------|----------|
| **Realm** | Realm | **租户隔离单位**。每个 Realm 拥有独立的用户、角色、客户端、认证配置和主题。不同 Realm 之间的数据完全隔离。本项目使用 `Test_a` 作为 Realm 名称 |
| **Client** | Client | **接入 Keycloak 的应用实体**，定义认证方式（public/confidential）、回调地址（redirectUris）、访问类型等。本项目中两个应用共用同一个 Client `ms-content-sample` |
| **Role** | Role | **角色**，用于权限控制。分为 Realm 级别（跨客户端通用）和 Client 级别（仅对特定客户端有效）。本项目使用 `cms-*` 和 `order-*` 系列角色 |
| **User** | User | **用户实体**，属于某个 Realm，可拥有凭证（密码）、属性、角色映射和组成员关系。本项目的 `testuser` 即是一个 User |
| **publicClient** | Public Client | **公开客户端**，不持有 client_secret，适合前端/SPA/移动端等无法安全存储密钥的环境 |
| **confidentialClient** | Confidential Client | **机密客户端**，持有 client_secret，适合后端服务器等可安全存储密钥的环境 |
| **Resource** | Resource | **资源**，在 Keycloak 中通常指 Client 对应的资源服务器。`keycloak.resource` 配置项即为 Client ID |
| **Scope** | Scope | **权限范围**，定义 Token 的访问权限。常用值：`openid`（启用 OIDC）、`profile`、`email` |
| **redirect_uri** | redirect_uri | **重定向 URI**，授权码模式中授权服务器回调应用的地址。必须在 Client 的 `redirectUris` 白名单中注册 |
| **auth-server-url** | — | **认证服务器地址**，Keycloak 的访问 URL（含 `/auth` 上下文路径）。所有应用指向同一个 Keycloak 实例 |
| **securityConstraints** | — | **安全约束**，声明哪些 URL 路径需要哪些角色才能访问。在 `application.yml` 的 `keycloak.securityConstraints` 中配置 |
| **AccessToken** | Access Token | **访问令牌**，用于访问受保护资源的凭证。通常为 JWT 格式，包含用户身份、权限、有效期等信息 |
| **RefreshToken** | Refresh Token | **刷新令牌**，用于在 Access Token 过期后获取新的 Access Token，无需用户重新登录 |
| **ID Token** | ID Token | **身份令牌**（JWT），包含用户认证信息（如用户 ID、认证时间、发行者等）。用于客户端识别用户身份 |
| **JWT** | JSON Web Token | **JSON Web Token**，一种开放标准（RFC 7519），用于在各方之间以 JSON 对象安全地传输信息。Keycloak 的 Token 均为 JWT 格式 |
| **IdP** | Identity Provider | **身份提供方**，负责认证用户并颁发身份断言/令牌。本项目中 Keycloak 充当 IdP |
| **SP** | Service Provider | **服务提供方**，依赖 IdP 完成认证的应用。本项目中两个 Spring Boot 应用都是 SP |
| **SAML** | Security Assertion Markup Language | **安全断言标记语言**，基于 XML 的开放标准，用于在 IdP 和 SP 之间交换认证和授权数据（本项目未使用，Keycloak 支持） |
| **OIDC** | OpenID Connect | **开放身份连接**，构建在 OAuth 2.0 之上的身份认证协议，增加了 ID Token 和 UserInfo 端点。本项目使用的协议 |
| **SSO** | Single Sign-On | **单点登录**，用户只需登录一次，即可访问多个相互信任的应用系统 |
| **SLO** | Single Logout | **单点登出**，用户在一个应用登出后，同时终止所有关联应用的会话 |

### 8.5 Keycloak 26 的重要变更

- 遵循 RFC 9207，回调 URL 新增 `iss` 参数
- 默认移除 `/auth` 上下文路径（但兼容保留）
- 管理控制台 UI 全面升级（PatternFly 5）
- 数据库 ping 协议更新

### 8.6 redirect_uri 校验机制

Keycloak 在授权码模式中有两次 `redirect_uri` 使用：
1. **授权请求**：`GET /auth?...&redirect_uri=http://app/callback` → Keycloak 保存此值
2. **Token 请求**：`POST /token` 时再次携带 `redirect_uri` → Keycloak 与保存的值**严格比对**

两次必须**完全一致**（包括路径、参数），否则返回 `invalid_grant: Incorrect redirect_uri`。

---

## 九、名词解释

### 9.1 Keycloak 核心术语

| 名词 | 英文 / 缩写 | Web 页面中文显示 | 中文说明 |
|------|-------------|-----------------|----------|
| **Realm** | Realm | **管理领域** | **租户隔离单元**。每个 Realm 拥有独立的用户、角色、客户端、认证配置和主题。不同 Realm 之间的数据完全隔离。本项目使用 `Test_a` 作为 Realm 名称 |
| **Test_a** | — | **Test_a** | 本项目中创建的 **Realm 名称**（示例命名，表示 Test 环境 a 组）。所有 SSO 用户、客户端、角色都定义在此 Realm 下 |
| **Client** | Client | **应用客户端** | 接入 Keycloak 的应用实体，代表一个需要认证服务的应用程序。定义了认证协议、回调地址、访问类型（public/confidential）等。本项目中两个应用共用同一个 Client `ms-content-sample` |
| **ms-content-sample** | — | **内容示例应用** | 本项目中创建的 **Client ID**（示例命名，表示微服务内容示例）。两个 Spring Boot 应用通过此 Client 接入 Keycloak 实现 SSO |
| **Role** | Role | **角色** | 用于权限控制。分为 Realm 级别（跨客户端通用）和 Client 级别（仅对特定客户端有效）。本项目使用 `cms-*` 和 `order-*` 系列角色 |
| **user-role** | — | **用户角色** | 本项目中创建的 **Realm 级别角色**，用于控制对受保护资源的访问权限 |
| **User** | User | **用户** | 属于某个 Realm 的实体，可拥有凭证（密码）、属性、角色映射和组成员关系 |
| **testuser** | — | **测试用户** | 本项目中创建的测试用户，密码 `password123`，已分配多个业务角色，用于 SSO 验证 |
| **Identity Provider** | IdP | **身份提供方** | 负责认证用户并颁发身份断言/令牌。本项目中 Keycloak 充当 IdP |
| **Service Provider** | SP | **服务提供方** | 依赖 IdP 完成认证的应用。本项目中两个 Spring Boot 应用都是 SP |
| **redirectUris** | — | **回调地址白名单** | Client 配置中允许的回调地址列表。Keycloak 只允许向此列表中的地址回调，防止授权码被劫持 |

**其他常用 Keycloak 术语对照**：

| 英文 | Web 页面中文显示 | 说明 |
|------|-----------------|------|
| Authentication | 认证 | 验证用户身份的过程（"你是谁"） |
| Authorization | 授权 | 验证用户是否有权限执行某操作（"你能做什么"） |
| Principal | 当前用户 | 当前认证用户的安全身份标识 |
| Credential | 凭证 | 用户证明身份的信息（如密码、证书、OTP） |
| Token | 令牌 | 授权服务器颁发的访问凭证 |
| Claim | 声明 | JWT 中包含的用户信息字段（如 name, email, realm_access） |
| Session | 会话 | 服务器维护的用户状态信息 |
| Tenant | 租户 | 在多租户架构中隔离的组织/客户单位 |
| Federation | 身份联邦 | 将多个身份源联合起来统一认证 |
| Broker | 身份代理 | 在不同 IdP 之间转发认证请求的中间件 |
| Scope | 权限范围 | 定义 Token 的权限边界 |
| Consent | 用户授权 | 用户授权第三方应用访问其资源的过程 |
| Client Adapter | 客户端适配器 | 集成 Keycloak 到应用的库/插件 |
| Admin Console | 管理控制台 | Keycloak 的 Web 管理界面 |
| User Federation | 用户联邦 | 将外部用户存储（LDAP/AD）同步到 Keycloak |
| Identity Brokering | 身份代理 | 将认证请求转发到外部 IdP（如 Google、GitHub） |

**其他常用 Keycloak 术语对照**：

| 英文 | 中文 | 说明 |
|------|------|------|
| Authentication | 认证 | 验证用户身份的过程（"你是谁"） |
| Authorization | 授权 | 验证用户是否有权限执行某操作（"你能做什么"） |
| Principal | 主体 | 当前认证用户的安全身份标识 |
| Credential | 凭证 | 用户证明身份的信息（如密码、证书、OTP） |
| Token | 令牌 | 授权服务器颁发的访问凭证 |
| Claim | 声明 | JWT 中包含的用户信息字段（如 name, email, realm_access） |
| Session | 会话 | 服务器维护的用户状态信息 |
| Tenant | 租户 | 在多租户架构中隔离的组织/客户单位 |
| Federation | 联邦 | 将多个身份源联合起来统一认证 |
| Broker | 代理 | 在不同 IdP 之间转发认证请求的中间件 |
| Scope | 范围/作用域 | 定义 Token 的权限边界 |
| Consent | 同意 | 用户授权第三方应用访问其资源的过程 |
| Client Adapter | 客户端适配器 | 集成 Keycloak 到应用的库/插件 |
| Admin Console | 管理控制台 | Keycloak 的 Web 管理界面 |
| User Federation | 用户联邦 | 将外部用户存储（LDAP/AD）同步到 Keycloak |
| Identity Brokering | 身份代理 | 将认证请求转发到外部 IdP（如 Google、GitHub） |

### 9.2 OAuth 2.0 / OpenID Connect 术语

| 名词 | 英文 / 缩写 | 解释 |
|------|-------------|------|
| **OAuth 2.0** | OAuth 2.0 | **授权框架**，允许第三方应用在无需获取用户密码的情况下，获取对用户资源的有限访问权限。RFC 6749 |
| **OpenID Connect** | OIDC | **身份认证层**，构建在 OAuth 2.0 之上的身份认证协议。扩展了 OAuth 2.0，增加了 ID Token 和 UserInfo 端点。本项目使用的协议 |
| **Authorization Code** | — | **授权码**，授权码模式中由授权服务器颁发的一次性临时码，应用用它来交换 Access Token |
| **Access Token** | — | **访问令牌**，用于访问受保护资源的凭证。通常为 JWT 格式，包含用户身份、权限、有效期等信息 |
| **Refresh Token** | — | **刷新令牌**，用于在 Access Token 过期后获取新的 Access Token，无需用户重新登录 |
| **ID Token** | — | **身份令牌**（JWT），包含用户认证信息（如用户 ID、认证时间、发行者等）。用于客户端识别用户身份 |
| **JWT** | JSON Web Token | **JSON Web Token**，一种开放标准（RFC 7519），用于在各方之间以 JSON 对象安全地传输信息。Keycloak 的 Token 均为 JWT 格式 |
| **Grant Type** | — | **授权类型**，OAuth 2.0 定义的四种授权方式：授权码（authorization_code）、密码（password）、客户端凭证（client_credentials）、刷新令牌（refresh_token） |
| **Authorization Code Flow** | — | **授权码模式**，最安全的授权流程：用户被重定向到授权服务器登录 → 返回授权码 → 应用后端用授权码交换 Token。本项目使用的模式 |
| **Resource Owner Password Credentials** | ROPC | **密码模式**，用户直接将用户名密码交给应用，应用换取 Token。适用于受信任的客户端，安全性较低 |
| **scope** | — | **权限范围**，定义 Token 的访问权限范围。常用值：`openid`（启用 OIDC）、`profile`、`email` |
| **issuer / iss** | iss | **发行者**，Token 的签发者标识（通常是授权服务器的 URL）。Keycloak 26 起在回调中新增此参数（RFC 9207） |
| **client_id** | — | **客户端标识**，应用的唯一 ID，用于向 Keycloak 标识请求来源 |
| **client_secret** | — | **客户端密钥**，机密客户端（confidential client）持有的密码，用于向 Keycloak 证明客户端身份 |
| **public client** | — | **公开客户端**，不持有 client_secret 的客户端（如 SPA、移动端），无法安全存储密钥 |
| **confidential client** | — | **机密客户端**，持有 client_secret 的客户端（如后端服务器），可安全存储密钥 |

### 9.3 认证与会话术语

| 名词 | 英文 / 缩写 | 解释 |
|------|-------------|------|
| **SSO** | Single Sign-On | **单点登录**，用户只需登录一次，即可访问多个相互信任的应用系统 |
| **SAML** | Security Assertion Markup Language | **安全断言标记语言**，基于 XML 的开放标准，用于在 IdP 和 SP 之间交换认证和授权数据（本项目未使用，Keycloak 支持） |
| **Session** | — | **会话**，服务器为用户维护的状态信息。Keycloak 侧会话（KEYCLOAK_SESSION Cookie）实现 SSO；应用侧会话（JSESSIONID）维持登录态 |
| **Cookie** | — | **小型文本数据**，服务器发送到浏览器并保存在本地，每次请求自动携带。Keycloak 用 `KEYCLOAK_IDENTITY`、`KEYCLOAK_SESSION` 维持认证状态 |
| **JSESSIONID** | — | **Tomcat 会话 Cookie**，Java Web 应用用于维持用户会话的标识符。应用完成 Keycloak 认证后建立本地 JSESSIONID |
| **Callback** | — | **回调**，授权服务器认证完成后将用户重定向回应用的过程，通常携带授权码（code） |
| **Logout / SLO** | Single Logout | **登出 / 单点登出**，用户在一个应用登出后，同时终止所有关联应用的会话 |

### 9.4 本项目专有名词

| 名词 | 解释 |
|------|------|
| **a34-01-keycloak** | 本项目子模块1，**CMS 内容管理系统**，运行在 **端口 13401** |
| **a34-02-keycloak** | 本项目子模块2，**电商订单系统**，运行在 **端口 13402** |
| **App 3401 (CMS)** | 内容管理应用，业务端点 `/cms/*`，使用 `cms-*` 系列角色 |
| **App 3402 (Shop)** | 订单管理应用，业务端点 `/shop/*`，使用 `order-*` 系列角色 |
| **keycloak.local** | Keycloak 服务器的**主机名**（需配置 hosts 文件或 DNS 解析指向 Keycloak 所在机器） |
| **keycloak26** | Docker 容器名称，运行 Keycloak 26.x 版本 |
| **CmsController** | App1 的控制器，提供 `/cms/articles`、`/cms/admin` 等文章管理端点 |
| **OrderController** | App2 的控制器，提供 `/shop/orders`、`/shop/admin` 等订单管理端点 |
| **KeycloakRedirectUriFilter** | 本项目自定义的 **Servlet Filter**，用于在 Keycloak adapter 处理回调前剥离 `iss` 参数，修复 redirect_uri 不匹配问题 |
| **FilterConfig** | Spring 配置类，注册 `KeycloakRedirectUriFilter` 并设置最高执行优先级（`Order = Integer.MIN_VALUE`） |
| **keycloak-adapter-bom** | Keycloak 适配器 BOM（Bill of Materials），统一管理 adapter 依赖版本，本项目使用 **21.0.1** |
| **cms-viewer / cms-editor / cms-admin** | App1 内容管理系统的三个角色，权限递增 |
| **order-viewer / order-manager** | App2 订单管理系统的两个角色，权限递增 |
| **article:view / article:create / ...** | App1 的细粒度权限标识，根据角色动态返回 |
| **order:view / order:ship / ...** | App2 的细粒度权限标识，根据角色动态返回 |

---

## 十、常见问题排查

| 问题现象 | 可能原因 | 排查方法 |
|----------|----------|----------|
| 403 Forbidden | 用户已登录但无所需角色 | 检查 `keycloak.securityConstraints` 中的角色名是否与 Keycloak 中一致 |
| `Incorrect redirect_uri` | redirect_uri 被篡改或参数污染 | 开启 `org.keycloak: TRACE` + Keycloak 服务端事件日志 |
| `Realm does not exist` | Realm 名称拼写错误或未创建 | `GET /auth/realms/{realm}` 验证返回 HTTP 200 |
| 无限重定向循环 | 应用无法建立本地会话 / Token 交换失败 | 检查浏览器 Cookie 是否启用；查看应用日志 |
| 登录后仍跳转登录页 | `iss` 参数未剥离（adapter 21 + KC26） | 确认 `KeycloakRedirectUriFilter` 已注册且 `Order` 最优先 |
| 用户创建后角色未生效 | KC26 用户创建接口不处理 `realmRoles` 字段 | 必须通过 `/role-mappings/realm` 接口显式分配角色 |
| `No state cookie` | 跨域或 Cookie 路径不一致导致状态丢失 | 确保 Keycloak 与应用使用同一域名或正确配置 Cookie |
| `Suspicious URL pattern` 警告 | Keycloak 不支持 `**` 通配符 | 改用单级 `*` 通配，Controller 路径改为单级（如 `/admin` 而非 `/admin/*`） |
| 管理后台路径 404 / 安全约束不生效 | URL 模式使用了 `**` 或未匹配 | 检查 `securityCollections.patterns` 是否使用 Keycloak 支持的语法 |

### 查看 Keycloak 事件日志

```bash
docker logs keycloak26 2>/dev/null | grep "CODE_TO_TOKEN\|LOGIN\|LOGIN_ERROR"
```

### 手动验证用户认证（密码模式）

```bash
curl -s -X POST "http://localhost:16300/auth/realms/Test_a/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=ms-content-sample&username=testuser&password=password123" \
  | python -m json.tool
```

---

## 十一、HTML 测试页面

两个应用都提供了 Web 测试页面，可以在浏览器中直观验证 SSO 和权限：

| 应用 | 测试页面地址 | 功能 |
|------|-------------|------|
| App1 商品系统 | http://localhost:13401/index.html | SSO 登录、商品接口权限测试、SSO 跨应用验证 |
| App2 订单系统 | http://localhost:13402/index.html | SSO 登录、订单接口权限测试、SSO 跨应用验证 |

### 测试页面功能

每个测试页面包含：
- **用户信息**：显示当前登录状态、用户名、角色列表
- **权限测试**：一键测试各接口访问权限（✅ 有权限，❌ 无权限）
- **SSO 跨应用验证**：验证登录 App1 后，App2 是否自动登录
- **公开接口**：测试无需登录的公开接口

### 认证接口（/auth/*）

参照 sa-token 的接口设计，提供程序化登录能力：

| 接口 | 方法 | 说明 |
|------|------|------|
| `/auth/login` | POST | 程序化登录（Password Grant），传入 username/password 返回 Token |
| `/auth/isLogin` | GET | 查询登录状态 |
| `/auth/tokenInfo` | GET | 查询 Token 详情（用户名、角色、有效期等） |
| `/auth/logout` | POST | 登出 |
| `/auth/logoutUrl` | GET | 获取 Keycloak 完整登出 URL（单点登出 SLO） |

---

## 十二、自定义登录主题（Keycloak Theme）

### 12.1 为什么需要

企业几乎不会使用 Keycloak 默认登录页，常见需求：

| 需求 | 说明 |
|------|------|
| 品牌 Logo | 显示公司/产品 Logo |
| 企业配色 | 符合 VI 规范的背景色、按钮色 |
| 自定义字段 | 如手机号验证码、企业邮箱后缀限制 |
| 多语言 | 根据用户浏览器语言自动切换 |
| 合规声明 | 隐私政策、用户协议链接 |

### 12.2 主题类型

Keycloak 支持 4 种主题类型：

| 主题类型 | 说明 | 配置文件 |
|----------|------|----------|
| **Login** | 用户登录页面（SSO 入口） | `login/login.ftl` |
| **Account** | 用户账户管理页面 | `account/index.ftl` |
| **Admin** | Keycloak 管理控制台 | `admin/resources/css/admin.css` |
| **Email** | 邮件模板（验证、密码重置） | `email/html/*.ftl` |

### 12.3 Docker Compose 挂载方式

在 `docker-compose.yml` 中添加 volumes 挂载：

```yaml
keycloak:
  image: docker.m.daocloud.io/keycloak/keycloak:26.7
  container_name: keycloak26
  volumes:
    # 挂载自定义主题目录
    - ${VOLUMES_HOME}/keycloak/themes:/opt/keycloak/themes
  # ... 其他配置
```

### 12.4 主题目录结构

```
D:\opt\mydata\keycloak\themes\enterprise\
├── login\                          # 登录主题
│   ├── login.ftl                   # 登录模板
│   ├── theme.properties            # 主题配置（parent=keycloak）
│   └── resources\
│       └── css\
│           └── login.css           # 登录样式
├── account\                        # 账户主题
│   ├── index.ftl                   # 账户主页
│   ├── theme.properties            # （parent=base）
│   └── resources\
│       └── css\
│           └── account.css
├── admin\                          # 管理控制台主题
│   ├── theme.properties            # （parent=keycloak.v2）
│   └── resources\
│       └── css\
│           └── admin.css
└── email\                          # 邮件主题
    ├── theme.properties
    └── html\
        ├── email-verification.ftl   # 邮箱验证邮件
        ├── password-reset.ftl      # 密码重置邮件
        └── executeActions.ftl      # 安全操作确认邮件
```

### 12.5 切换主题

1. 登录 Keycloak Admin Console：`http://keycloak.local:16300/auth/admin/`
2. 进入 Realm `Test_a` → Settings → Themes
3. 选择对应的主题类型：
   - **Login theme** → `enterprise`
   - **Account theme** → `enterprise`
   - **Admin theme** → `enterprise`
   - **Email theme** → `enterprise`
4. 保存后刷新登录页即可看到效果

### 12.6 踩坑记录

#### 账户主题 parent 不能是 keycloak

```properties
# ❌ 错误：Not found parent theme 'keycloak'
parent=keycloak

# ✅ 正确：账户主题 parent 必须是 base
parent=base
```

#### 管理主题 parent 是 keycloak.v2

```properties
# ✅ 正确
parent=keycloak.v2
```

#### FreeMarker 变量不能为 null

```ftl
<!-- ❌ 错误：${url.accountUrl} 在 index.ftl 中不可用 -->
<form action="${url.accountUrl}" method="post">

<!-- ✅ 正确：使用固定路径或检查变量存在 -->
<form method="post" action="/account/">
```

### 12.7 主题添加中文描述

Keycloak 主题下拉框只显示主题目录名（如 `enterprise`），不支持在 `theme.properties` 中添加描述。

**解决方案**：通过 Realm 的 `displayNameHtml` 属性设置中文显示名称。

```bash
# 设置 Realm 显示名称（含 HTML 样式）
curl -s -X PUT "http://localhost:16300/auth/admin/realms/Test_a" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"displayNameHtml": "<span style=\"color:#4F46E5;\">企业统一认证</span>"}'
```

---

## 十三、Token 失效控制（踢人下线）

### 13.1 Token 失效方式

| 方式 | API/操作 | 说明 |
|------|----------|------|
| **用户主动登出** | `POST /protocol/openid-connect/logout` | 用户点击退出登录 |
| **Admin 撤销会话** | `POST /auth/admin/realms/{realm}/users/{id}/logout` | 管理员踢人下线 |
| **Token 过期** | 自动（默认 5 分钟） | 到达 `accessTokenLifespan` 后失效 |
| **修改密码** | 自动使所有 Token 失效 | 安全事件触发 |
| **禁用用户** | `PUT /users/{id}` 设置 `enabled: false` | 账号管控 |

### 13.2 Admin API 踢人下线

```bash
# 1. 获取 Admin Token
TOKEN=$(curl -s http://localhost:16300/auth/realms/master/protocol/openid-connect/token \
  -X POST -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=admin-cli&username=admin&password=admin123" \
  | python -c "import sys,json; print(json.load(sys.stdin)['access_token'])")

# 2. 获取用户 ID
USER_ID=$(curl -s "http://localhost:16300/auth/admin/realms/Test_a/users?username=jim" \
  -H "Authorization: Bearer $TOKEN" \
  | python -c "import sys,json; print(json.load(sys.stdin)[0]['id'])")

# 3. 撤销用户所有会话（踢人下线）
curl -s -X POST "http://localhost:16300/auth/admin/realms/Test_a/users/$USER_ID/logout" \
  -H "Authorization: Bearer $TOKEN"
```

### 13.3 Token 过期时间配置

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `accessTokenLifespan` | 300秒 (5分钟) | Access Token 有效期 |
| `ssoSessionIdleTimeout` | 1800秒 (30分钟) | SSO 会话空闲超时 |
| `ssoSessionMaxLifespan` | 36000秒 (10小时) | SSO 会话最大生命周期 |
| `offlineSessionIdleTimeout` | 2592000秒 (30天) | 离线会话空闲超时 |

```bash
# 修改 Token 过期时间为 10 分钟
curl -s -X PUT "http://localhost:16300/auth/admin/realms/Test_a" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"accessTokenLifespan": 600}'
```

### 13.4 应用层 Token 失效（Spring Boot）

在 Spring Boot 应用中，可以通过以下方式控制：

```java
@RestController
public class TokenController {

    /**
     * 用户登出 - 清除本地会话
     */
    @PostMapping("/auth/logout")
    public Map<String, Object> logout(HttpServletRequest request) throws ServletException {
        request.logout(); // 清除 Spring Security 上下文
        return Map.of("code", 200, "msg", "登出成功");
    }

    /**
     * 获取 Keycloak 完整登出 URL（单点登出 SLO）
     */
    @GetMapping("/auth/logoutUrl")
    public Map<String, Object> logoutUrl() {
        String logoutUrl = String.format(
            "%s/realms/%s/protocol/openid-connect/logout?post_logout_redirect_uri=%s",
            authServerUrl, realm, redirectUri);
        return Map.of("code", 200, "data", Map.of("logoutUrl", logoutUrl));
    }
}
```

---

## 十四、参考资源

- [Keycloak 官方文档](https://www.keycloak.org/documentation)
- [Keycloak Spring Boot Adapter 指南](https://www.keycloak.org/docs/latest/securing_apps/index.html#_spring_boot_adapter)
- [Keycloak Server Development - Themes](https://www.keycloak.org/docs/latest/server_development/#themes)
- [RFC 9207 - OAuth 2.0 Authorization Server Issuer Identification](https://datatracker.ietf.org/doc/html/rfc9207)
- [OpenID Connect Core 1.0](https://openid.net/specs/openid-connect-core-1_0.html)
- [OAuth 2.0 Authorization Code Flow](https://datatracker.ietf.org/doc/html/rfc6749#section-4.1)