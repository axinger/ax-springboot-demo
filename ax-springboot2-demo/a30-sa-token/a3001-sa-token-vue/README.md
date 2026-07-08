# a3001-sa-token-vue

Sa-Token RBAC 前端验证项目，**接口报文格式完全对齐 RuoYi-Vue-Plus / plus-ui**。

## 接口规范（与 plus-ui 一致）

| 接口 | 方法 | 请求 | 响应 |
|---|---|---|---|
| 登录 | POST | `/auth/login` `{username, password, clientId, grantType}` | `{code:200, data:{accessToken, refreshToken}}` |
| 用户信息 | GET | `/system/user/getInfo` | `{code:200, data:{roles:[...], permissions:[...]}}` |
| 注销 | POST | `/auth/logout` | `{code:200}` |

- Token 存储：`Authorization: Bearer <accessToken>`（与后端 Sa-Token `token-prefix: Bearer` 配置配合）
- `code === 200` 成功；`401` 跳转登录；`403` 按钮禁用提示无权限

## 启动

```bash
# 1. 装依赖
cd a3001-sa-token-vue
npm install       # 或 pnpm install

# 2. 确保后端已启动
# 后端端口 13001，本前端通过 vite proxy 经 /api 代理过去

# 3. 启动前端
npm run dev       # http://localhost:5173
```

## 使用

1. 打开 `http://localhost:5173/login`
2. 点击"快速登录"选一个用户（如 lucy）
3. 进入首页：
   - 左侧：看到当前用户持有的 角色 + 权限码
   - 左侧：按钮级权限有/无直接看禁用状态
   - 右侧：5 个模块 22 个接口，逐个点击"请求"发真实请求，观察 200/403

## 角色权限对照表

| 用户 | role_key | get | add/del/update | 报表 | admin |
|---|---|---|---|---|---|
| jim | SUPER_ADMIN | ✅全部 | ✅ | ✅ | ✅ |
| admin | ROOT | ✅全部 | ✅ | ✅ | ✅ |
| lucy | GOODS_ADMIN | goods✅ | goods✅ | orders:report✅ | ❌ |
| tom | ORDER_ADMIN | orders✅ | orders✅ | goods:report✅ | ❌ |
| jack | GOODS_VIEWER | goods✅ | ❌ | ❌ | ❌ |
| alice | ORDER_VIEWER | orders✅ | ❌ | ❌ | ❌ |
| bob | 双VIEWER | goods✅+orders✅ | ❌ | ❌ | ❌ |
| charlie | VIEWER+ADMIN | orders✅ | orders✅ | ❌ | ❌ |
| dave | ACCOUNT_ADMIN | ❌ | ❌ | ❌ | ✅ |
| eric | ACCOUNT | ❌ | ❌ | ❌ | ❌ |

## 管理系统入口

在首页（/）左侧"管理后台"卡片 → 点击按钮进入 `/admin`（仅超管和 ACCOUNT_ADMIN 可见）。

管理后台包含 3 个 Tab：

### 用户管理
- 列表展示：用户名、昵称、角色、状态
- 搜索：按用户名 / 状态筛选
- 新增/编辑：绑定多个角色（el-select 多选）
- 操作：编辑、重置密码、停用/启用、删除（批量删除）
- 权限：`@SaCheckPermission` → 后端通过 DB 判断

### 角色管理
- 列表展示：角色名、标识、绑定权限数
- 新增/编辑：角色基本信息 + 树形菜单权限勾选（el-tree）
- 菜单权限勾选后保存 → 后端写 `sys_role_menu` 关联表
- 删除：已关联用户的角色不允许删除

### 菜单权限管理
- **树形表格**：目录 / 菜单(页面) / 按钮(接口) 三级
- 每行展示：**路径(path) ↔ 权限码(perms)** 对应关系
- 关键理解：`path = /goods/get` → `perms = goods:get` → Sa-Token 用它做权限校验
- 新增/编辑/删除：维护受控接口清单（删除时检查是否被角色引用）

> 菜单管理表格中**直接展示了 path↔perms 对应关系**（接口路径 ↔ Sa-Token 校验码），这是理解 RBAC 链路的关键。

## 项目结构

```
src/
├── api/
│   ├── login.ts        登录 API（格式同 plus-ui）
│   ├── system.ts       用户/角色/菜单 管理 API
│   └── types.ts        请求/响应类型
├── router/index.ts     路由 + 守卫（未登录跳转 /login）
├── store/user.ts       Pinia store（token/roles/permissions）
├── utils/request.ts    axios 封装（Bearer Token、200 判断、401 跳转）
└── views/
    ├── Login.vue       登录页（手动输入 + 快速登录）
    ├── Home.vue        首页（角色展示 + 接口验证表格）
    └── Admin.vue       系统管理（用户/角色/菜单 CRUD）
```
