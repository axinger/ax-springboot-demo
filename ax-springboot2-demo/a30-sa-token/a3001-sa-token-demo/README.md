# a3001-sa-token-demo

基于 **Sa-Token + MyBatis-Plus + MySQL** 的 Spring Boot 2 RBAC 权限认证示例。

参考 [RuoYi-Vue-Plus](https://gitee.com/dromara/RuoYi-Vue-Plus) 的成熟模式，使用**拦截器集中鉴权**替代 Controller 面上的 `@SaCheckPermission` / `@SaCheckRole` 注解，
**用户/角色/权限数据全部存储在 MySQL**，遵循业界标准 RBAC 三级模型（用户 → 角色 → 权限码）。

---

## 零、快速上手

### 环境准备

- Java 17+
- MySQL 5.7+ （创建数据库 `sa_token_demo`）
- Redis

### 启动步骤

```bash
# 1. 创建数据库并初始化表 + 示例数据
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS sa_token_demo DEFAULT CHARSET utf8mb4;"
mysql -u root -p sa_token_demo < src/main/resources/sql/init.sql

# 2. 修改 application.yml 中的数据库密码
# spring.datasource.password: root ← 改成你的 MySQL 密码

# 3. 启动（端口 13001）
mvn spring-boot:run
```

### 启动后访问

打开 `a3001-sa-token-demo.http`，先跑登录，然后逐个运行业务接口验证。

---

## 一、名词解释（先搞懂概念）

| 名词 | 通俗解释 | 类比 | 本项目中的例子 |
|---|---|---|---|
| **User（用户）** | 系统中登录的"人"，有账号密码 | 公司员工 | jim、lucy、tom |
| **Role（角色）** | 一组权限的集合，代表"身份" | 职位（经理、员工、实习生） | `GOODS_ADMIN`、`ORDER_VIEWER` |
| **Permission（权限码）** | 某个具体操作的通行证 | 门卡、钥匙 | `goods:report`、`system:menu:list` |
| **Menu/接口** | 受保护的操作入口 | 一个个房间 | `/goods/get`、`/orders/add` |
| **RBAC** | Role-Based Access Control，"基于角色的访问控制" | 业界主流权限模型 | 本文核心 |
| **超管** | SUPER_ADMIN，绕过全部校验的超级管理员 | 万能钥匙、公司老板 | jim |
| **Token** | 登录后的"临时身份证"，每次请求带上 | 工牌 | JWT 无状态 Token |

### 最关键的一句话

> **用户基于角色，角色基于权限。**
>
> User 不直接关联 Permission，而是关联 Role；Role 关联着一批 Permission。User 通过 Role 间接拥有一组 Permission。

用集合公式表达：

```
用户 jim 的权限 = jim 拥有的所有角色的权限合集
               = SUPER_ADMIN 角色的权限
               = {全部接口的访问权}
```

---

## 二、RBAC 三级模型（业界标准结构）

### 2.1 关系图

```
┌──────────┐   多对多    ┌──────────┐   多对多    ┌──────────────┐
│          │ ────────→  │          │ ─────────→  │              │
│  User    │            │  Role    │            │  Permission  │
│  (用户)   │ ←────────  │  (角色)   │ ←───────── │  (权限码)     │
│          │  sys_user  │          │  sys_menu  │              │
└──────────┘  _role     └──────────┘  _role     └──────────────┘
                          _menu
```

**记忆口诀：用户绑角色，角色绑菜单/权限码。**

### 2.2 实际类比：公司管理系统

```
┌──────────────────────────────────────────────────────────┐
│                        RBAC 三级                          │
├──────────┬────────────────────────────────────────────── ┤
│ User     │  张三、李四、王五                              │
├──────────┼───────────────────────────────────────────────┤
│ Role     │  商品管理员(GOODS_ADMIN) = 负责商品全部操作       │
│ (身份)   │  商品查看者(GOODS_VIEWER) = 只能看商品           │
│          │  订单管理员(ORDER_ADMIN) = 负责订单全部操作       │
├──────────┼───────────────────────────────────────────────┤
│ Permission│  goods:get、goods:add、goods:del、goods:update │
│ (操作)   │  orders:get、orders:add、orders:del、...       │
│          │  system:menu:list、system:menu:add             │
└──────────┴───────────────────────────────────────────────┘

张三 → 商品管理员 → {goods:get, goods:add, goods:del, goods:update}
李四 → 商品查看者 → {goods:get}                      （只能看不能改）
王五 → 商品查看者 + 订单管理员                         （跨模块混合身份）
```

### 2.3 RuoYi 真实的三张表对应

RuoYi 的数据库（`sys_user_role`、`sys_role_menu`）就是实现的这个三级关联：

| 表 | 作用 | 本项目 yml 对应 |
|---|---|---|
| `sys_user_role(user_id, role_id)` | 用户 ↔ 角色 | `user-list.role: [...]` |
| `sys_role_menu(role_id, menu_id)` | 角色 ↔ 菜单 | `api-path-list.role: [...]` |
| `sys_menu.perms = 'system:menu:list'` | 菜单上的权限码 | `api-path-list.path` |

> **RuoYi 用户是绑 role，然后 role 绑 menu(perms)**，正是 "用户基于角色，角色基于权限"。

---

## 三、核心设计：为什么用「角色 OR 权限」

### 3.1 接口配置长这样

```yaml
api-path-list:
  - path: /goods/report              # 新建一个"商品报表"接口
    description: "商品报表（跨部门可查看）"
    role:
      - code: "GOODS_ADMIN"          # 商品组内部 → 有这角色直接过
    permission:
      - code: "goods:report"         # 跨部门领导 → 用这个"万能钥匙"过
```

> 超管（SUPER_ADMIN）不配在这里，因为他在拦截器里全部放行。

### 3.2 为什么 OR 而不是 AND？

```
场景：订单组领导(tom) 需要查看商品报表 /goods/report

如果用 AND（同时满足角色 + 权限）：
  tom 不是商品组的人，拿不到 GOODS_ADMIN 角色
  → 永远 403 ❌（不合理，他应该能看报表）

如果用 OR（角色满足 或 权限满足，任一即可）：
  给 tom 发一个 "goods:report" 万能钥匙
  → tom 虽然不是商品组，但拥有 permission goods:report
  → 直接通过 ✅

结论：OR = 更灵活，满足"跨模块临时授权"的真实业务场景
```

### 3.3 完整校验流程图

```
请求（带上 Token）
  │
  ▼
┌─────────────────────────────────────────────┐
│  ① 登录校验                                  │
│    match-path-list 中 && 不在白名单            │
│    → StpUtil.checkLogin()                   │
│    → 未登录 → 302/401                       │
└─────────────────────────────────────────────┘
  │ 已登录
  ▼
┌─────────────────────────────────────────────┐
│  ② 角色/权限校验（按接口配置走）               │
│                                              │
│    是 SUPER_ADMIN？ ──是──→ ✅ 直接放行        │
│         │否                                  │
│    有配置的任一角色？─是──→ ✅ 通过            │
│         │否                                  │
│    有配置的任一权限？─是──→ ✅ 万能钥匙通过     │
│         │否                                  │
│    都没有 ─────────────→ ❌ 403               │
└─────────────────────────────────────────────┘
  │ 通过
  ▼
  进入 Controller 执行业务（Controller 上无需任何注解）
```

---

## 四、application.yml 配置说明

### 4.1 鉴权路径三元组 + 超管角色列表

```yaml
auth-config:
  # 超管角色列表（多个）—— 拥有这些角色之一直接放行，无需走接口权限校验
  super-admin-roles:
    - SUPER_ADMIN      # 一级超管
    - ROOT             # 二级超管（如系统管理员）

  ignore-path-list: [...]       # 完全跳过拦截器（Swagger、静态资源）
  match-path-list: [/**]        # 需要鉴权的路径范围
  not-match-path-list: [/auth/login]  # 登录白名单（match 中但免登录）
```

三者关系：`实际被拦截 = match-path-list - not-match-path-list - ignore-path-list`

### 4.1.1 为什么需要多个超管角色？

企业场景中，超管不一定是唯一的：
- `SUPER_ADMIN` — 最高管理员
- `ROOT` — 系统运维管理员（技术岗，不是业务管理员）
- `SECURITY_ADMIN` — 安全审计员（只读查看，不操作业务）

通过 yml 列表配置，可以灵活扩展，不需要改 Java 代码。

### 4.2 api-path-list（接口权限清单）

20 个接口的受控规则：

| 路径 | role | permission | 校验逻辑 |
|---|---|---|---|
| `/auth/*` | 空 | 空 | 仅登录（login 在白名单已开放） |
| `/goods/get` | GOODS_VIEWER, GOODS_ADMIN | 空 | 有其一即可 |
| `/goods/add` | GOODS_ADMIN | 空 | 仅管理员 |
| `/goods/del` | GOODS_ADMIN | 空 | 仅管理员 |
| `/goods/update` | GOODS_ADMIN | 空 | 仅管理员 |
| **`/goods/report`** | **GOODS_ADMIN** | **orders:report** | **角色 OR 权限：商品组 或 持有万能钥匙的跨组领导** |
| `/orders/get` | ORDER_VIEWER, ORDER_ADMIN | 空 | 有其一即可 |
| `/orders/add` | ORDER_ADMIN | 空 | 仅管理员 |
| `/orders/del` | ORDER_ADMIN | 空 | 仅管理员 |
| `/orders/update` | ORDER_ADMIN | 空 | 仅管理员 |
| **`/orders/report`** | **ORDER_ADMIN** | **goods:report** | **角色 OR 权限：订单组 或 持有万能钥匙的跨组领导** |
| `/admin/*` | ACCOUNT_ADMIN | 空 | 全给账号管理员 |
| `/test/*` | 空 | 空 | 仅登录 |

> 当前 20 个接口全用 role 校验（主流用法）。permission 字段预留给以后"跨模块万能钥匙"场景（如订单组长看商品报表，配一个 permission 即可）。

### 4.3 user-list（9 个测试用户覆盖所有 RBAC 场景）

```yaml
- userId: "2"
  username: "lucy"
  password: "123456"
  org: { id: "2", name: "商品部", region: "2楼" }
  role:                       # 用户只绑定角色，不直接绑权限码
    - "GOODS_ADMIN"           # 角色名称（该角色隐含 goods:* 全套操作权）
```

| 用户 | 角色 | 身份 | 测试覆盖场景 |
|---|---|---|---|
| jim | **SUPER_ADMIN** | 超管 | 全局直通 |
| lucy | `GOODS_ADMIN` | 商品模块管理员 | 商品全操作 ✅，其他模块 ❌ |
| tom | `ORDER_ADMIN` | 订单模块管理员 | 订单全操作 ✅，其他模块 ❌ |
| jack | `GOODS_VIEWER` | 商品只读 | goods/get ✅，goods/add|del|update ❌ |
| alice | `ORDER_VIEWER` | 订单只读 | orders/get ✅，orders 写操作 ❌ |
| bob | `GOODS_VIEWER`, `ORDER_VIEWER` | 双模块只读 | 商品读 ✅ + 订单读 ✅ |
| charlie | `GOODS_VIEWER`, `ORDER_ADMIN` | 混合身份 | 商品读 ✅ + 订单全操作 ✅ |
| dave | `ACCOUNT_ADMIN` | 账号管理 | admin/* 全 ✅ |
| eric | `ACCOUNT` | 实习生 | 仅登录可访问 test/*，业务接口全 ❌ |

---

## 五、预期结果矩阵

### 主表

| 用户 | g/get | g/add | g/del | o/get | o/update | admin/get | test |
|---|---|---|---|---|---|---|---|
| **jim (SUPER)** | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| **lucy** | ✅ | ✅ | ✅ | ❌ | ❌ | ❌ | ✅ |
| **tom** | ❌ | ❌ | ❌ | ✅ | ✅ | ❌ | ✅ |
| **jack** | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ |
| **alice** | ❌ | ❌ | ❌ | ✅ | ❌ | ❌ | ✅ |
| **bob** | ✅ | ❌ | ❌ | ✅ | ❌ | ❌ | ✅ |
| **charlie** | ✅ | ❌ | ❌ | ✅ | ✅ | ❌ | ✅ |
| **dave** | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ | ✅ |
| **eric** | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ |
| **admin (ROOT)** | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |

### 报表互看（验证 role OR permission）

| 用户 | `/goods/report`（商品报表） | `/orders/report`（订单报表） |
|---|---|---|
| **jim** | ✅ (超管) | ✅ (超管) |
| **lucy** | ✅ (GOODS_ADMIN 角色) | ✅ (goods:report 万能钥匙) |
| **tom** | ✅ (orders:report 万能钥匙) | ✅ (ORDER_ADMIN 角色) |
| **jack** | ❌ | ❌ |
| **alice** | ❌ | ❌ |
| **bob** | ❌ | ❌ |
| **charlie** | ❌ | ✅ (ORDER_ADMIN 角色) |
| **dave** | ❌ | ❌ |
| **eric** | ❌ | ❌ |
| **admin** | ✅ (超管) | ✅ (超管) |

行 = 用户，列 = 接口，✅ = 通过，❌ = 无权限。这 10 个用户 × 22 个接口可以完整验证 RBAC 的"用户-角色-权限"链路，特别是跨模块报表互看验证 role OR permission 的设计价值。

---

## 六、与 RuoYi 注解方式的对比

| 维度 | RuoYi 注解方式（传统） | 本项目拦截器方式 |
|---|---|---|
| 超管判断 | `@SaCheckRole(SUPER_ADMIN)` 在每个方法上重复 | 一次拦截器统一放行 |
| 角色 + 权限关系 | `@SaCheckRole + @SaCheckPermission` = **AND** | 拦截器 = **OR**（更灵活） |
| 改权限规则 | 改 Java 注解 + 重新编译 | 改 `application.yml` 即可 |
| 集中审计 | 要逐个 Controller 查看 | 打开 yml `api-path-list` 全看清 |
| 热更新 | 重启 | 可接 Nacos/Apollo 实现不重启改权限 |

---

## 七、数据库表结构（SQL 位于 `src/main/resources/sql/init.sql`）

```
┌──────────────┐     ┌────────────────┐     ┌──────────────┐     ┌────────────────┐     ┌──────────────┐
│   sys_user   │     │ sys_user_role  │     │   sys_role   │     │ sys_role_menu  │     │   sys_menu   │
│  (用户表)    │────→│ (用户-角色)    │────→│  (角色表)    │────→│ (角色-菜单)    │────→│ (菜单/权限)  │
│              │     │                │     │              │     │                │     │              │
│ user_id      │     │ user_id        │     │ role_id      │     │ role_id        │     │ menu_id      │
│ user_name    │     │ role_id        │     │ role_key     │     │ menu_id        │     │ path         │
│ password     │     │                │     │ role_name    │     │                │     │ perms        │
│ dept_id      │     │                │     │ data_scope   │     │                │     │ menu_type    │
└──────────────┘     └────────────────┘     └──────────────┘     └────────────────┘     └──────────────┘

  用户                关联表               角色                 关联表              菜单/按钮
  用户名密码         谁拥有什么角色        GOODS_ADMIN         角色绑了哪些菜单       /goods/query
                                                                           → perms = "goods:query"
```

**10 个测试用户 | 8 种角色 | 22 个菜单/接口**

| 用户 | role_key | 权限码（perms，通过角色自动获得） |
|---|---|---|
| jim | SUPER_ADMIN | 超管全部放行 |
| admin | ROOT | 超管全部放行 |
| lucy | GOODS_ADMIN | goods:get/add/del/update/report + orders/report + 测试 |
| tom | ORDER_ADMIN | orders:get/add/del/update/report + goods/report + 测试 |
| jack | GOODS_VIEWER | goods:get + 测试 |
| alice | ORDER_VIEWER | orders:get + 测试 |
| bob | GOODS_VIEWER + ORDER_VIEWER | goods:get + orders:get + 测试 |
| charlie | GOODS_VIEWER + ORDER_ADMIN | goods:get + orders:* + 测试 |
| dave | ACCOUNT_ADMIN | admin:* + 测试 |
| eric | ACCOUNT | 仅测试 |

### Java Entity 对应

| 表 | Entity | Mapper |
|---|---|---|
| `sys_user` | `SysUser.java` | `SysUserMapper.java` |
| `sys_role` | `SysRole.java` | `SysRoleMapper.java` |
| `sys_menu` | `SysMenu.java` | `SysMenuMapper.java` |
| `sys_user_role` | `SysUserRole.java` | `SysUserRoleMapper.java` |
| `sys_role_menu` | `SysRoleMenu.java` | `SysRoleMenuMapper.java` |

---

## 八、项目关键类速览（已支持多超管角色配置）

| 类 | 职责 |
|---|---|
| `MySaTokenConfig` | 注册 `StpLogicJwtForSimple` JWT 逻辑 + `@MapperScan` |
| `MyWebMvcConfigurer` | 注册拦截器：登录校验 + RBAC 权限校验（受控菜单从 `sys_menu` 表缓存加载） |
| `AuthConfigProperties` | 绑定 `auth-config.*` 配置（超管角色列表、白名单 ignore 路径） |
| `UserDetailsServiceImpl` | 从 MySQL 加载：`sys_user` 校验登录 + 三级查询（user→role→menu）返回角色/权限码 |
| `StpInterfaceImpl` | Sa-Token 回调接口，返回当前登录用户的 role 列表和 permission 列表 |

---

## 八、扩展：以后加「跨模块万能钥匙」的步骤

**场景**：订单组长（tom）需要查看商品报表 `/goods/report`，但不能操作商品。

**只需改 yml，零 Java 代码改动**：

```yaml
# 第 1 步：api-path-list 加接口（同时配 role 和 permission，满足其一即可）
api-path-list:
  - path: /goods/report
    description: "商品报表（跨部门）"
    role:
      - GOODS_ADMIN             # 商品组内部：有角色直接过
    permission:
      - goods:report            # 跨部门：一枚万能钥匙

# 第 2 步：给 tom 加一条 permission（不改他的角色，他还是订单组长）
user-list:
  - username: "tom"
    role: [ORDER_ADMIN]                        # 身份不变
    permission: [goods:report]                 # 多这一行就能看报表
```

**效果**：tom 是订单组长（角色还是 ORDER_ADMIN），但多了一枚 `goods:report` 万能钥匙，所以能访问 `/goods/report`。

### 当前项目的完整报表互看配置（已配好，可直接验证）

#### ① tom（订单组长）配置了商品报表万能钥匙

```yaml
- userId: "3"
  username: "tom"
  role: [ORDER_ADMIN]                # 身份：订单组长
  permission: [orders:report]        # 万能钥匙：可看商品报表
```

| tom 的访问 | `/goods/get` | `/goods/add` | **`/goods/report`** | `/orders/*` |
|---|---|---|---|---|
| 结果 | ❌ | ❌ | ✅ (permission) | ✅ (role) |

#### ② lucy（商品管理员）配置了订单报表万能钥匙

```yaml
- userId: "2"
  username: "lucy"
  role: [GOODS_ADMIN]                # 身份：商品管理员
  permission: [goods:report]        # 万能钥匙：可看订单报表
```

| lucy 的访问 | `/goods/*` | `/orders/get` | `/orders/add` | **`/orders/report`** |
|---|---|---|---|---|
| 结果 | ✅ (role) | ❌ | ❌ | ✅ (permission) |

---

## 十、测试方法

### 方法一：IntelliJ HTTP Client（推荐）

打开 `a3001-sa-token-demo.http`：
1. 顶部 `@username = xxx` 选一个用户（取消注释）
2. 运行登录请求 → `{{token}}` 自动填入
3. 逐个运行业务接口，对比矩阵预期

### 方法二：docker-jar 模块

```bash
mvn clean package -DskipTests
cd target
java -jar a3001-sa-token-demo.jar
```

---

## 十二、扩展建议

- **多超管角色热更新**：`super-admin-roles` 已修改为 yml 列表，新增超管角色无需改代码
- **持久化到数据库**：当前 user-list 硬编码在 yml，生产替换为 `sys_user`/`sys_role`/`sys_menu` 表（参考 Ruoyi SQL 脚本）
- **权限缓存**：user 的 role 列表可加 Redis 缓存，避免每次解析配置
- **数据权限**：在此基础上加"数据范围"（看全部/看本部门/看自己），类似 RuoYi 的 `sys_role.data_scope`
- **前端菜单联动**：api-path-list 可直接生成前端菜单树 + 按钮权限指令（v-permission）
