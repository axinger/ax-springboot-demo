<template>
  <div class="home-page">
    <!-- ==================== 顶部 header ==================== -->
    <div class="home-header">
      <div class="header-left">
        <h2 class="header-title">Sa-Token RBAC 验证台</h2>
      </div>
      <div class="header-right">
        <el-tag :type="userStore.isSuperAdmin ? 'danger' : 'primary'" size="large" effect="dark">
          {{ userStore.roles.join(' + ') || '未分配角色' }}
        </el-tag>
        <el-tag type="info" size="large" style="margin-left: 8px;">
          {{ userStore.permissions.length }} 个权限码
        </el-tag>
        <el-button type="danger" size="small" plain @click="handleLogout">
          <el-icon><SwitchButton /></el-icon>退出登录
        </el-button>
      </div>
    </div>

    <!-- ==================== 主体区域 ==================== -->
    <div class="home-body">
      <!-- 左侧 aside 300px -->
      <div class="home-aside">
        <!-- 用户凭证 -->
        <el-card shadow="never" class="info-card">
          <template #header>
            <span class="card-title">当前用户凭证</span>
          </template>

          <div class="info-section">
            <p class="info-label">拥有的 role（角色）：</p>
            <div class="tag-list">
              <el-tag v-for="r in userStore.roles" :key="r" type="primary" class="info-tag">{{ r }}</el-tag>
              <el-tag v-if="!userStore.roles.length" type="info">暂无</el-tag>
            </div>
          </div>

          <div class="info-section">
            <p class="info-label">拥有的 permission（权限码）：</p>
            <div class="tag-list">
              <el-tag v-for="p in userStore.permissions" :key="p" type="success" class="info-tag">{{ p }}</el-tag>
              <el-tag v-if="!userStore.permissions.length" type="info">暂无</el-tag>
            </div>
          </div>
        </el-card>

        <!-- 前端颗粒度控制（按钮级） -->
        <el-card shadow="never" class="info-card">
          <template #header>
            <span class="card-title">前端颗粒度控制（按钮级）</span>
          </template>

          <p class="hint">有权限显示按钮，无权限自动隐藏</p>

          <el-table :data="permissionsTable" border size="default" :show-header="false">
            <el-table-column prop="module" label="模块" width="80">
              <template #default="{ row }">
                <el-tag :type="row.tagType" size="small" effect="dark">{{ row.module }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="desc" label="操作说明" min-width="100" />
            <el-table-column label="按钮" width="110" align="center">
              <template #default="{ row }">
                <el-button
                  v-if="userStore.hasPermission(row.perm)"
                  :type="row.btnType" size="small"
                  @click="handleGranularityClick(row)"
                >{{ row.label }}</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>

        <!-- 管理后台入口（仅超管/账号管理员可见） -->
        <el-card shadow="never" class="info-card" v-if="userStore.hasRole('ACCOUNT_ADMIN') || userStore.isSuperAdmin">
          <template #header><span class="card-title">管理后台</span></template>
          <router-link to="/admin">
            <el-button type="danger" size="small" style="width: 100%">
              <el-icon><Setting /></el-icon> 进入系统管理（用户/角色/权限）
            </el-button>
          </router-link>
        </el-card>
      </div>

      <!-- 右侧 main -->
      <div class="home-main">
        <el-card shadow="never" class="api-card">
          <template #header>
            <span class="card-title">接口访问验证（调用真实后端，返回状态码反映权限结果）</span>
          </template>

          <div v-for="group in apiGroups" :key="group.name" class="api-group">
            <h4 class="group-title">{{ group.name }}</h4>
            <el-table
              :data="group.apis"
              border
              size="default"
              class="api-table"
              :row-class-name="(row: any) => row.row.status === 'ok' ? 'row-ok' : row.row.status === 'fail' ? 'row-fail' : ''">
              <el-table-column prop="label" label="接口" width="160" />
              <el-table-column prop="path" label="路径" width="200" />
              <el-table-column prop="permission" label="所需权限码" width="160">
                <template #default="{ row }">
                  <code class="perm-code">{{ row.permission }}</code>
                </template>
              </el-table-column>
              <el-table-column prop="roles" width="200">
                <template #header>需要角色</template>
                <template #default="{ row }">
                  <span class="need-text">{{ row.roles }}</span>
                </template>
              </el-table-column>
              <el-table-column label="状态" width="120" align="center">
                <template #default="{ row }">
                  <el-tag v-if="row.status === 'idle'" type="info" size="small">待测试</el-tag>
                  <el-tag v-else-if="row.status === 'loading'" type="warning" size="small">请求中...</el-tag>
                  <el-tag v-else-if="row.status === 'ok'" type="success" size="small">✅ 200 通过</el-tag>
                  <el-tag v-else type="danger" size="small">❌ 403 无权限</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="返回内容" min-width="220">
                <template #default="{ row }">
                  <code class="response-cell">{{ row.response || '—' }}</code>
                </template>
              </el-table-column>
              <el-table-column label="测试" width="100" align="center" fixed="right">
                <template #default="{ row }">
                  <el-button
                    type="primary"
                    size="small"
                    :loading="row.status === 'loading'"
                    @click="testApi(row)">测试</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-card>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { SwitchButton, Setting } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'
import { get } from '@/utils/request'

const router = useRouter()
const userStore = useUserStore()

// 颗粒度权限表（左文字 + 右按钮，有权限显示按钮，无权限隐藏）
const permissionsTable = [
  { module: '商品', perm: 'goods:add',   label: '新增商品', desc: '新增商品（需 goods:add）',       btnType: 'primary',  tagType: 'warning' as const },
  { module: '商品', perm: 'goods:del',   label: '删除商品', desc: '删除商品（需 goods:del）',       btnType: 'danger',   tagType: 'warning' as const },
  { module: '商品', perm: 'goods:report',label: '商品报表', desc: '查看商品报表（跨模块万能钥匙）',  btnType: 'success',  tagType: 'warning' as const },
  { module: '订单', perm: 'orders:add',  label: '新增订单', desc: '新增订单（需 orders:add）',      btnType: 'primary',  tagType: 'primary' as const },
  { module: '订单', perm: 'orders:del',  label: '删除订单', desc: '删除订单（需 orders:del）',      btnType: 'danger',   tagType: 'primary' as const },
  { module: '订单', perm: 'orders:report',label:'订单报表', desc: '查看订单报表（跨模块万能钥匙）', btnType: 'success',  tagType: 'primary' as const },
  { module: '管理', perm: 'admin:add',   label: '账号管理', desc: '管理用户/角色（需 admin:add）',   btnType: 'warning',  tagType: 'info'    as const },
]

function handleGranularityClick(row: any) {
  ElMessage.success(`点击了「${row.label}」按钮，有 ${row.perm} 权限`)
}

// ==================== 接口分组配置 ====================
interface ApiRow {
  path: string
  label: string
  permission: string
  roles: string
  status: 'idle' | 'loading' | 'ok' | 'fail'
  response: string
}

interface ApiGroup {
  name: string
  apis: ApiRow[]
}

const apiGroups = reactive<ApiGroup[]>([
  {
    name: '🔐 认证模块',
    apis: [
      { path: '/auth/tokenInfo',         label: 'Token 信息',   permission: '仅需登录',         roles: '已登录',    status: 'idle', response: '' },
      { path: '/system/user/getInfo',    label: '获取用户凭证',  permission: '获取 roles/perms', roles: '已登录',    status: 'idle', response: '' },
    ]
  },
  {
    name: '🛍️ 商品模块',
    apis: [
      { path: '/goods/get',              label: '查看商品',     permission: 'goods:get',          roles: 'GOODS_VIEWER / GOODS_ADMIN', status: 'idle', response: '' },
      { path: '/goods/add',              label: '添加商品',     permission: 'goods:add',          roles: 'GOODS_ADMIN',              status: 'idle', response: '' },
      { path: '/goods/del',              label: '删除商品',     permission: 'goods:del',          roles: 'GOODS_ADMIN',              status: 'idle', response: '' },
      { path: '/goods/update',           label: '修改商品',     permission: 'goods:update',        roles: 'GOODS_ADMIN',              status: 'idle', response: '' },
      { path: '/goods/report',           label: '商品报表',     permission: 'goods:report',        roles: 'GOODS_ADMIN / cross-module', status: 'idle', response: '' },
    ]
  },
  {
    name: '📦 订单模块',
    apis: [
      { path: '/orders/get',             label: '查看订单',     permission: 'orders:get',         roles: 'ORDER_VIEWER / ORDER_ADMIN', status: 'idle', response: '' },
      { path: '/orders/add',             label: '添加订单',     permission: 'orders:add',         roles: 'ORDER_ADMIN',                status: 'idle', response: '' },
      { path: '/orders/del',             label: '删除订单',     permission: 'orders:del',         roles: 'ORDER_ADMIN',                status: 'idle', response: '' },
      { path: '/orders/update',          label: '修改订单',     permission: 'orders:update',       roles: 'ORDER_ADMIN',                status: 'idle', response: '' },
      { path: '/orders/report',          label: '订单报表',     permission: 'orders:report',       roles: 'ORDER_ADMIN / cross-module',   status: 'idle', response: '' },
    ]
  },
  {
    name: '⚙️ 管理模块',
    apis: [
      { path: '/admin/get',              label: '查看管理',     permission: 'admin:get',          roles: 'ACCOUNT_ADMIN', status: 'idle', response: '' },
      { path: '/admin/add',              label: '添加管理',     permission: 'admin:add',          roles: 'ACCOUNT_ADMIN', status: 'idle', response: '' },
      { path: '/admin/del',              label: '删除管理',     permission: 'admin:del',          roles: 'ACCOUNT_ADMIN', status: 'idle', response: '' },
      { path: '/admin/update',           label: '修改管理',     permission: 'admin:update',        roles: 'ACCOUNT_ADMIN', status: 'idle', response: '' },
    ]
  },
  {
    name: '🧪 测试模块',
    apis: [
      { path: '/test/test1',             label: '测试接口 1',   permission: '无需特殊权限',         roles: '已登录', status: 'idle', response: '' },
      { path: '/test/test3',             label: '测试接口 3',   permission: '无需特殊权限',         roles: '已登录', status: 'idle', response: '' },
    ]
  },
])

// ==================== 测试接口 ====================
async function testApi(row: ApiRow) {
  row.status = 'loading'
  row.response = ''
  try {
    // get() 返回 { code, msg, data }（request 拦截器已统一处理 401/其他错误reject）
    const res: any = await get(row.path)
    row.status = 'ok'
    row.response = JSON.stringify(res?.data ?? res ?? 'success')
  } catch (e: any) {
    // 拦截器已弹 ElMessage，这里只记录行的状态
    row.status = 'fail'
    const status = e?.response?.status
    if (status === 403) {
      row.response = '403 Forbidden'
    } else if (status === 401) {
      row.response = '401 未登录'
    } else {
      row.response = e?.message || e?.response?.data?.msg || '请求失败'
    }
  }
}

// ==================== 退出登录 ====================
function handleLogout() {
  userStore.fedLogOut()
  ElMessage.info('已退出')
  router.push('/login')
}
</script>

<style scoped>
.home-page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: #f0f2f5;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
}

/* ============ header ============ */
.home-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 60px;
  padding: 0 24px;
  background: linear-gradient(90deg, #409EFF 0%, #367fce 100%);
  color: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  z-index: 10;
}
.header-title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  letter-spacing: 1px;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

/* ============ body ============ */
.home-body {
  display: flex;
  flex: 1;
  overflow: hidden;
}

/* ============ aside ============ */
.home-aside {
  width: 300px;
  min-width: 300px;
  padding: 16px;
  background: #f5f7fa;
  overflow-y: auto;
  border-right: 1px solid #e6ebf5;
}
.info-card {
  margin-bottom: 16px;
}
.card-title {
  font-weight: 600;
  font-size: 15px;
  color: #303133;
}
.info-section {
  margin-bottom: 14px;
}
.info-section:last-child {
  margin-bottom: 0;
}
.info-label {
  margin: 0 0 6px 0;
  font-size: 13px;
  color: #606266;
  font-weight: 500;
}
.tag-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.info-tag {
  font-size: 12px;
}
.hint {
  font-size: 12px;
  color: #909399;
  margin: 0 0 10px 0;
}

/* ============ main ============ */
.home-main {
  flex: 1;
  padding: 16px;
  overflow-y: auto;
}
.api-card {
  min-width: 900px;
}
.api-group {
  margin-bottom: 24px;
}
.api-group:last-child {
  margin-bottom: 0;
}
.group-title {
  margin: 0 0 12px 0;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  border-left: 4px solid #409EFF;
  padding-left: 10px;
}
.api-table {
  width: 100%;
}
.perm-code {
  font-size: 12px;
  color: #e6a23c;
  background: #fdf6ec;
  padding: 2px 6px;
  border-radius: 3px;
}
.need-text {
  font-size: 12px;
  color: #909399;
}
.response-cell {
  font-size: 12px;
  color: #606266;
  word-break: break-all;
  line-height: 1.4;
}
</style>

<style>
/* 全局：表格行颜色区分 */
.row-ok   td { background-color: #f0f9eb !important; }
.row-fail td { background-color: #fef0f0 !important; }
</style>
