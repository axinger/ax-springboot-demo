# a34-keycloak SSO + RBAC 测试结果

本文档记录 Keycloak SSO 项目的完整测试结果，参照 a3001-sa-token-demo 的 RBAC 模型。

## 测试环境

| 组件 | 地址 | 说明 |
|------|------|------|
| Keycloak Server | http://keycloak.local:16300 | Docker 部署，版本 26.x |
| App1 商品管理系统 | http://localhost:13401 | Spring Boot 2.7 + Keycloak Adapter |
| App2 订单管理系统 | http://localhost:13402 | Spring Boot 2.7 + Keycloak Adapter |

## 测试页面（HTML 可视化界面）

两个应用都提供了 Web 测试页面，可以在浏览器中直观验证 SSO 和权限：

| 应用 | 测试页面地址 | 功能 |
|------|-------------|------|
| App1 商品系统 | http://localhost:13401/index.html | SSO 登录、商品接口权限测试、SSO 跨应用验证 |
| App2 订单系统 | http://localhost:13402/index.html | SSO 登录、订单接口权限测试、SSO 跨应用验证 |

### 测试页面功能说明

每个测试页面包含以下功能模块：

1. **用户信息** - 显示当前登录状态、用户名、角色列表
2. **权限测试** - 一键测试各接口访问权限，✅ 表示有权限，❌ 表示无权限
3. **SSO 跨应用验证** - 验证登录 App1 后，App2 是否自动登录（单点登录）
4. **公开接口** - 测试无需登录的公开接口

### 自定义登录页（Keycloak Theme）

企业应用中，通常需要自定义 Keycloak 登录页以符合企业品牌形象：

**Docker Compose 挂载方式**：

```yaml
keycloak:
  volumes:
    # 挂载自定义主题目录
    - ${VOLUMES_HOME}/keycloak/themes:/opt/keycloak/themes
```

**目录结构**：

```
keycloak/themes/
└── my-company/                    # 自定义主题名
    ├── login/
    │   ├── login.ftl              # 登录页模板
    │   ├── theme.properties       # 主题配置
    │   └── resources/
    │       ├── css/
    │       │   └── style.css      # 自定义样式
    │       └── img/
    │           └── logo.png       # 企业 Logo
    └── common/
        └── resources/             # 公共资源
```

**切换主题方式**：
1. 登录 Keycloak Admin Console
2. 进入 Realm → Settings → Themes
3. 在 "Login theme" 下拉框选择自定义主题（如 `my-company`）
4. 保存后，下次登录页面即显示自定义样式

## 用户与角色配置

参照 a3001-sa-token-demo 的 RBAC 模型，统一用户角色体系：

| 用户 | 密码 | 角色 | 商品模块权限 | 订单模块权限 |
|------|------|------|-------------|-------------|
| **jim** | 123456 | SUPER_ADMIN | 全部 ✅ | 全部 ✅ |
| **admin** | 123456 | ROOT | 全部 ✅ | 全部 ✅ |
| **lucy** | 123456 | GOODS_ADMIN | 全部 ✅ | 无 ❌ |
| **tom** | 123456 | ORDER_ADMIN | 无 ❌ | 全部 ✅ |
| **jack** | 123456 | GOODS_VIEWER | 只读 ✅ | 无 ❌ |
| **alice** | 123456 | ORDER_VIEWER | 无 ❌ | 只读 ✅ |
| **bob** | 123456 | GOODS_VIEWER + ORDER_VIEWER | 只读 ✅ | 只读 ✅ |
| **charlie** | 123456 | GOODS_VIEWER + ORDER_ADMIN | 只读 ✅ | 全部 ✅ |
| **dave** | 123456 | ACCOUNT_ADMIN | 无 ❌ | 无 ❌ |
| **eric** | 123456 | ACCOUNT | 无 ❌ | 无 ❌ |

## 角色权限矩阵

### App1 商品管理系统（/goods/*）

| 接口 | SUPER_ADMIN/ROOT | GOODS_ADMIN | GOODS_VIEWER | 其他 |
|------|------------------|-------------|--------------|------|
| `/goods/get` | ✅ | ✅ | ✅ | ❌ 403 |
| `/goods/add` | ✅ | ✅ | ❌ 403 | ❌ 403 |
| `/goods/del` | ✅ | ✅ | ❌ 403 | ❌ 403 |
| `/goods/update` | ✅ | ✅ | ❌ 403 | ❌ 403 |
| `/goods/report` | ✅ | ✅ | ❌ 403 | ❌ 403 |

### App2 订单管理系统（/orders/*）

| 接口 | SUPER_ADMIN/ROOT | ORDER_ADMIN | ORDER_VIEWER | 其他 |
|------|------------------|-------------|--------------|------|
| `/orders/get` | ✅ | ✅ | ✅ | ❌ 403 |
| `/orders/add` | ✅ | ✅ | ❌ 403 | ❌ 403 |
| `/orders/del` | ✅ | ✅ | ❌ 403 | ❌ 403 |
| `/orders/update` | ✅ | ✅ | ❌ 403 | ❌ 403 |
| `/orders/report` | ✅ | ✅ | ❌ 403 | ❌ 403 |

## 测试结果

### 1. jim（SUPER_ADMIN 超管）

```
━━━ jim (SUPER_ADMIN) ━━━
  App1 商品模块:
    /goods/get -> goods:get ✅
    /goods/add -> goods:add ✅
    /goods/del -> goods:del ✅
    /goods/update -> goods:update ✅
    /goods/report -> goods:report ✅
  App2 订单模块 (SSO 自动登录):
    /orders/get -> orders:get ✅
    /orders/add -> orders:add ✅
    /orders/del -> orders:del ✅
    /orders/update -> orders:update ✅
    /orders/report -> orders:report ✅
```

**结论**：超管拥有全部权限，SSO 自动登录成功。

### 2. lucy（GOODS_ADMIN 商品管理员）

```
━━━ lucy (GOODS_ADMIN) ━━━
  App1 商品模块:
    /goods/get -> goods:get ✅
    /goods/add -> goods:add ✅
    /goods/del -> goods:del ✅
    /goods/update -> goods:update ✅
    /goods/report -> goods:report ✅
  App2 订单模块 (SSO):
    /orders/get -> DENIED ❌
    /orders/add -> DENIED ❌
    /orders/del -> DENIED ❌
    /orders/update -> DENIED ❌
    /orders/report -> DENIED ❌
```

**结论**：商品管理员拥有商品模块全部权限，但无法访问订单模块（SSO 生效但无权限）。

### 3. jack（GOODS_VIEWER 商品查看者）

```
━━━ jack (GOODS_VIEWER) ━━━
  App1 商品模块:
    /goods/get -> goods:get ✅
    /goods/add -> DENIED ❌
    /goods/del -> DENIED ❌
    /goods/update -> DENIED ❌
    /goods/report -> DENIED ❌
  App2 订单模块 (SSO):
    /orders/get -> DENIED ❌
    /orders/add -> DENIED ❌
    /orders/del -> DENIED ❌
    /orders/update -> DENIED ❌
    /orders/report -> DENIED ❌
```

**结论**：商品查看者仅能查看商品，无法操作商品或访问订单模块。

### 4. SSO 自动登录验证

```
用户登录 App1 后访问 App2:
1. GET /orders/get → 302 跳转 Keycloak
2. Keycloak 检测到已有活跃会话 → 自动认可（无需输入密码）
3. 302 回调 App2 → App2 完成 code exchange
4. 访问成功（SSO 生效）
```

**结论**：SSO 正常工作，用户在 App1 登录后，App2 自动完成认证。

## 测试命令

### 登录并获取 Cookie

```bash
# 清除旧 Cookie
rm -f /tmp/sso_test.txt

# Step 1: 触发登录（访问受保护接口）
KC_URL=$(curl -s -i -c /tmp/sso_test.txt -b /tmp/sso_test.txt \
  "http://localhost:13401/goods/get" 2>/dev/null \
  | grep -i "^location:" | sed 's/location: //i' | tr -d '\r')

# Step 2: 获取登录表单
LOGIN_PAGE=$(curl -s -c /tmp/sso_test.txt -b /tmp/sso_test.txt "$KC_URL" 2>/dev/null)
LOGIN_ACTION=$(echo "$LOGIN_PAGE" | grep -o 'action="[^"]*authenticate[^"]*"' \
  | head -1 | sed 's/action="//;s/"$//;s/&amp;/\&/g')

# Step 3: 提交登录（替换 username/password）
LOGIN_RESP=$(curl -s -i -c /tmp/sso_test.txt -b /tmp/sso_test.txt -X POST "$LOGIN_ACTION" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "username=jim&password=123456" 2>/dev/null)

# Step 4: 处理 VERIFY_PROFILE（Keycloak 26 首次登录需要）
ACTION_URL=$(echo "$LOGIN_RESP" | grep -i "^location:" | sed 's/location: //i' | tr -d '\r')
if echo "$ACTION_URL" | grep -q "required-action"; then
  PROFILE_PAGE=$(curl -s -c /tmp/sso_test.txt -b /tmp/sso_test.txt "$ACTION_URL" 2>/dev/null)
  PROFILE_ACTION=$(echo "$PROFILE_PAGE" | grep -o 'action="[^"]*required-action[^"]*"' \
    | head -1 | sed 's/action="//;s/"$//;s/&amp;/\&/g')
  curl -s -i -c /tmp/sso_test.txt -b /tmp/sso_test.txt -X POST "$PROFILE_ACTION" \
    -H "Content-Type: application/x-www-form-urlencoded" \
    -d "email=jim%40example.com&firstName=Jim&lastName=Zhang&username=jim" 2>/dev/null \
    | grep -i "^location:" | sed 's/location: //i' | tr -d '\r' > /tmp/callback.txt
  APP_CB=$(cat /tmp/callback.txt)
else
  APP_CB="$ACTION_URL"
fi

# Step 5: 完成 App1 认证
curl -s -o /dev/null -c /tmp/sso_test.txt -b /tmp/sso_test.txt -L "$APP_CB" 2>/dev/null

# Step 6: 访问受保护接口
curl -s -b /tmp/sso_test.txt "http://localhost:13401/goods/get" | python -m json.tool
```

### 快速测试脚本

```bash
#!/bin/bash
# 测试用户 SSO + RBAC
USER=$1
PASSWORD=${2:-123456}

rm -s /tmp/${USER}_sso.txt

# 登录流程
KC_URL=$(curl -s -i -c /tmp/${USER}_sso.txt -b /tmp/${USER}_sso.txt \
  "http://localhost:13401/goods/get" 2>/dev/null | grep -i "^location:" | sed 's/location: //i' | tr -d '\r')
LOGIN_PAGE=$(curl -s -c /tmp/${USER}_sso.txt -b /tmp/${USER}_sso.txt "$KC_URL" 2>/dev/null)
LOGIN_ACTION=$(echo "$LOGIN_PAGE" | grep -o 'action="[^"]*authenticate[^"]*"' | head -1 | sed 's/action="//;s/"$//;s/&amp;/\&/g')
LOGIN_RESP=$(curl -s -i -c /tmp/${USER}_sso.txt -b /tmp/${USER}_sso.txt -X POST "$LOGIN_ACTION" \
  -H "Content-Type: application/x-www-form-urlencoded" -d "username=${USER}&password=${PASSWORD}" 2>/dev/null)

# 处理 VERIFY_PROFILE
ACTION_URL=$(echo "$LOGIN_RESP" | grep -i "^location:" | sed 's/location: //i' | tr -d '\r')
if echo "$ACTION_URL" | grep -q "required-action"; then
  PROFILE_PAGE=$(curl -s -c /tmp/${USER}_sso.txt -b /tmp/${USER}_sso.txt "$ACTION_URL" 2>/dev/null)
  PROFILE_ACTION=$(echo "$PROFILE_PAGE" | grep -o 'action="[^"]*required-action[^"]*"' | head -1 | sed 's/action="//;s/"$//;s/&amp;/\&/g')
  PROFILE_RESP=$(curl -s -i -c /tmp/${USER}_sso.txt -b /tmp/${USER}_sso.txt -X POST "$PROFILE_ACTION" \
    -H "Content-Type: application/x-www-form-urlencoded" -d "email=${USER}%40example.com&firstName=${USER}&lastName=Test&username=${USER}" 2>/dev/null)
  APP_CB=$(echo "$PROFILE_RESP" | grep -i "^location:" | sed 's/location: //i' | tr -d '\r')
else
  APP_CB="$ACTION_URL"
fi
curl -s -o /dev/null -c /tmp/${USER}_sso.txt -b /tmp/${USER}_sso.txt -L "$APP_CB" 2>/dev/null

echo "=== $USER 权限测试 ==="
echo "App1 商品模块:"
for ep in get add del update report; do
  RESULT=$(curl -s -b /tmp/${USER}_sso.txt "http://localhost:13401/goods/$ep" 2>/dev/null)
  PERM=$(echo "$RESULT" | python -c "import sys,json;print(json.load(sys.stdin).get('permission','DENIED'))" 2>/dev/null)
  echo "  /goods/$ep -> $PERM"
done

# App2 SSO 自动登录
APP2_LOC=$(curl -s -i -c /tmp/${USER}_sso.txt -b /tmp/${USER}_sso.txt "http://localhost:13402/orders/get" 2>/dev/null | grep -i "^location:" | head -1 | sed 's/location: //i' | tr -d '\r')
APP2_CB=$(curl -s -i -c /tmp/${USER}_sso.txt -b /tmp/${USER}_sso.txt "$APP2_LOC" 2>/dev/null | grep -i "^location:" | head -1 | sed 's/location: //i' | tr -d '\r')
curl -s -o /dev/null -c /tmp/${USER}_sso.txt -b /tmp/${USER}_sso.txt -L "$APP2_CB" 2>/dev/null

echo "App2 订单模块 (SSO):"
for ep in get add del update report; do
  RESULT=$(curl -s -b /tmp/${USER}_sso.txt "http://localhost:13402/orders/$ep" 2>/dev/null)
  PERM=$(echo "$RESULT" | python -c "import sys,json;print(json.load(sys.stdin).get('permission','DENIED'))" 2>/dev/null)
  echo "  /orders/$ep -> $PERM"
done
```

## 与 sa-token 对比

| 特性 | Keycloak SSO (a34) | Sa-Token (a30) |
|------|-------------------|----------------|
| 认证方式 | OAuth 2.0 / OIDC | 自有 Token 机制 |
| 会话管理 | Keycloak 侧会话 + 应用本地会话 | 应用本地会话 |
| 单点登录 | ✅ 跨应用自动登录 | ❌ 单应用 |
| 角色管理 | Keycloak Admin Console | 数据库表 |
| 权限粒度 | Realm Role | Role + Permission 码 |
| 适用场景 | 企业级多应用 SSO | 单应用 RBAC |

## 已知问题

1. **VERIFY_PROFILE**：Keycloak 26 首次登录需要用户填写 Email（Update Account Information），需手动提交表单
2. **Cookie 跨域**：curl 测试时 Cookie 不能完美模拟浏览器跨域行为，建议使用真实浏览器测试
3. **iss 参数**：Keycloak 26 回调 URL 新增 `iss` 参数，已通过 `KeycloakRedirectUriFilter` 修复
