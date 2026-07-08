<template>
  <div class="admin-layout">
    <!-- 顶部 -->
    <div class="admin-header">
      <h2>⚙️ 系统管理后台</h2>
      <div class="header-right">
        <el-tag :type="userStore.isSuperAdmin ? 'danger' : 'primary'" effect="dark" size="large">
          {{ userStore.roles.join(' + ') }}
        </el-tag>
        <el-button type="info" plain size="small" @click="goBack">← 返回首页</el-button>
        <el-button type="danger" plain size="small" @click="handleLogout">退出登录</el-button>
      </div>
    </div>

    <!-- 数据统计卡片 -->
    <div class="stats-row">
      <el-card shadow="hover" class="stat-card" @click="activeTab = 'user'">
        <div class="stat-num">{{ stats.users }}</div>
        <div class="stat-label">用户总数</div>
      </el-card>
      <el-card shadow="hover" class="stat-card" @click="activeTab = 'role'">
        <div class="stat-num">{{ stats.roles }}</div>
        <div class="stat-label">角色总数</div>
      </el-card>
      <el-card shadow="hover" class="stat-card" @click="activeTab = 'menu'">
        <div class="stat-num">{{ stats.menus }}</div>
        <div class="stat-label">受控接口</div>
      </el-card>
      <el-card shadow="hover" class="stat-card" @click="activeTab = 'perm'">
        <div class="stat-num">{{ stats.perms }}</div>
        <div class="stat-label">权限码</div>
      </el-card>
    </div>

    <!-- 主内容 -->
    <el-card shadow="never" class="admin-main">
      <el-tabs v-model="activeTab" type="border-card" @tab-change="onTabChange">

        <!-- ============ 用户管理 ============ -->
        <el-tab-pane label="👤 用户管理" name="user">
          <el-form :inline="true" :model="userQuery">
            <el-form-item label="用户名"><el-input v-model="userQuery.userName" clearable placeholder="搜索用户名" /></el-form-item>
            <el-form-item label="状态">
              <el-select v-model="userQuery.status" clearable placeholder="全部" style="width: 110px">
                <el-option label="正常" value="0" /><el-option label="停用" value="1" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="loadUsers">查询</el-button>
              <el-button @click="resetUserQuery">重置</el-button>
            </el-form-item>
          </el-form>

          <div class="toolbar">
            <el-button type="primary" @click="openUserDialog('add')">➕ 新增用户</el-button>
            <el-button type="danger" :disabled="!userSelection.length" @click="batchDeleteUser">🗑 批量删除 ({{ userSelection.length }})</el-button>
          </div>

          <el-table :data="userList" border stripe @selection-change="userSelection = $event" v-loading="userLoading">
            <el-table-column type="selection" width="45" />
            <el-table-column prop="userId" label="ID" width="55" />
            <el-table-column prop="userName" label="用户名" width="110" />
            <el-table-column prop="nickName" label="昵称" width="110" />
            <el-table-column label="角色" min-width="220">
              <template #default="{ row }">
                <el-tag v-for="r in row.roleNames || []" :key="r" size="small" style="margin: 2px">{{ r }}</el-tag>
                <span v-if="!row.roleNames?.length" class="muted">无</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="80">
              <template #default="{ row }">
                <el-switch v-model="row.status" active-value="0" inactive-value="1"
                  @change="val => changeStatus(row, val)" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="200" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="openUserDialog('edit', row)">编辑</el-button>
                <el-button type="warning" link size="small" @click="resetPwd(row)">改密</el-button>
                <el-button type="danger" link size="small" @click="delUser(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <el-pagination
            v-model:current-page="userQuery.pageNum" v-model:page-size="userQuery.pageSize"
            :total="userTotal" layout="total, sizes, prev, pager, next"
            @size-change="loadUsers" @current-change="loadUsers"
            style="margin-top: 12px; display: flex; justify-content: flex-end;"
          />
        </el-tab-pane>

        <!-- ============ 角色管理 ============ -->
        <el-tab-pane label="🛡 角色管理" name="role">
          <el-form :inline="true" :model="roleQuery">
            <el-form-item label="角色名"><el-input v-model="roleQuery.roleName" clearable placeholder="搜索角色名" /></el-form-item>
            <el-form-item label="标识"><el-input v-model="roleQuery.roleKey" clearable placeholder="搜索标识" /></el-form-item>
            <el-form-item>
              <el-button type="primary" @click="loadRoles">查询</el-button>
              <el-button @click="resetRoleQuery">重置</el-button>
            </el-form-item>
          </el-form>

          <div class="toolbar">
            <el-button type="primary" @click="openRoleDialog('add')">➕ 新增角色</el-button>
            <el-button type="danger" @click="batchDeleteRole" :disabled="!roleSelection.length">🗑 批量删除 ({{ roleSelection.length }})</el-button>
          </div>

          <el-table :data="roleList" border stripe v-loading="roleLoading" @selection-change="roleSelection = $event">
            <el-table-column prop="roleId" label="ID" width="55" />
            <el-table-column prop="roleName" label="角色名" width="130" />
            <el-table-column prop="roleKey" label="标识" width="160">
              <template #default="{ row }"><code class="perm-code">{{ row.roleKey }}</code></template>
            </el-table-column>
            <el-table-column prop="roleSort" label="排序" width="65" />
            <el-table-column label="状态" width="75">
              <template #default="{ row }">
                <el-tag :type="row.status === '0' ? 'success' : 'info'" size="small">{{ row.status === '0' ? '正常' : '停用' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="已绑定权限" min-width="280">
              <template #default="{ row }">
                <el-tag v-for="p in row.permList || []" :key="p" size="small" type="success" style="margin: 2px">{{ p }}</el-tag>
                <span v-if="!row.permList?.length" class="muted">无</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="openRoleDialog('edit', row)">编辑</el-button>
                <el-button type="danger" link size="small" @click="delRole(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <el-pagination
            v-model:current-page="roleQuery.pageNum" v-model:page-size="roleQuery.pageSize"
            :total="roleTotal" layout="total, sizes, prev, pager, next"
            @size-change="loadRoles" @current-change="loadRoles"
            style="margin-top: 12px; display: flex; justify-content: flex-end;"
          />
        </el-tab-pane>

        <!-- ============ 权限/菜单管理 ============ -->
        <el-tab-pane label="🔑 权限接口管理" name="menu">
          <div class="toolbar">
            <el-button type="primary" @click="openMenuDialog('add')">➕ 新增权限接口</el-button>
          </div>

          <el-table :data="menuTreeList" row-key="menuId" border stripe
                    :tree-props="{ children: 'children' }" default-expand-all v-loading="menuLoading">
            <el-table-column prop="menuName" label="名称" min-width="160" />
            <el-table-column prop="menuType" label="类型" width="75">
              <template #default="{ row }">
                <el-tag v-if="row.menuType === 'M'" type="info" size="small">目录</el-tag>
                <el-tag v-else-if="row.menuType === 'C'" type="primary" size="small">菜单</el-tag>
                <el-tag v-else type="warning" size="small">按钮</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="path" label="接口路径" width="170">
              <template #default="{ row }"><code class="path-code">{{ row.path || '—' }}</code></template>
            </el-table-column>
            <el-table-column prop="perms" label="权限码" width="200">
              <template #default="{ row }">
                <code :class="row.perms ? 'perm-code' : 'muted'">{{ row.perms || 'NULL' }}</code>
              </template>
            </el-table-column>
            <el-table-column prop="orderNum" label="排序" width="60" />
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="openMenuDialog('add', null, row)">新增下级</el-button>
                <el-button type="primary" link size="small" @click="openMenuDialog('edit', row)">编辑</el-button>
                <el-button v-if="!row.children?.length" type="danger" link size="small" @click="delMenu(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- ============ 权限码总览 ============ -->
        <el-tab-pane label="📋 权限码矩阵" name="perm">
          <p class="hint">这里列出所有受控接口的 路径↔权限码 对应关系，是 RBAC 鉴权的核心映射</p>
          <el-table :data="permList" border stripe>
            <el-table-column prop="path" label="接口路径" width="200">
              <template #default="{ row }"><code class="path-code">{{ row.path }}</code></template>
            </el-table-column>
            <el-table-column prop="perms" label="权限码（Sa-Token checkPermission）" width="250">
              <template #default="{ row }"><code class="perm-code">{{ row.perms }}</code></template>
            </el-table-column>
            <el-table-column prop="menuName" label="归属菜单" width="150" />
            <el-table-column label="可被以下角色使用" min-width="300">
              <template #default="{ row }">
                <el-tag v-for="r in row.roleNames || []" :key="r" size="small" style="margin: 2px">{{ r }}</el-tag>
                <span v-if="!row.roleNames?.length" class="muted">无角色绑定</span>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

      </el-tabs>
    </el-card>

    <!-- ===================== 用户 对话框 ===================== -->
    <el-dialog v-model="userDialog.visible" :title="userDialog.mode === 'add' ? '新增用户' : '编辑用户'" width="520">
      <el-form :model="userDialog.form" label-width="80px">
        <el-form-item label="用户名">
          <el-input v-model="userDialog.form.userName" :disabled="userDialog.mode === 'edit'" placeholder="登录账号" />
        </el-form-item>
        <el-form-item label="昵称"><el-input v-model="userDialog.form.nickName" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="userDialog.form.email" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="userDialog.form.phoneNumber" /></el-form-item>
        <el-form-item label="角色" required>
          <el-select v-model="userDialog.form.roleIds" multiple placeholder="选择角色（可多选）" style="width: 100%">
            <el-option v-for="r in roleOptions" :key="r.roleId" :label="`${r.roleName} (${r.roleKey})`" :value="r.roleId" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="userDialog.form.status">
            <el-radio value="0">正常</el-radio>
            <el-radio value="1">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="userDialog.form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="userDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="submitUser">确定</el-button>
      </template>
    </el-dialog>

    <!-- ===================== 角色 对话框 ===================== -->
    <el-dialog v-model="roleDialog.visible" :title="roleDialog.mode === 'add' ? '新增角色' : '编辑角色'" width="600">
      <el-form :model="roleDialog.form" label-width="90px">
        <el-form-item label="角色名"><el-input v-model="roleDialog.form.roleName" placeholder="如 商品管理员" /></el-form-item>
        <el-form-item label="角色标识" required>
          <el-input v-model="roleDialog.form.roleKey" placeholder="如 GOODS_ADMIN（英文大写+下划线）" />
        </el-form-item>
        <el-form-item label="排序"><el-input-number v-model="roleDialog.form.roleSort" :min="0" /></el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="roleDialog.form.status"><el-radio value="0">正常</el-radio><el-radio value="1">停用</el-radio></el-radio-group>
        </el-form-item>
        <el-form-item label="菜单权限" required>
          <el-tree ref="menuTreeRef" :data="menuTreeData" show-checkbox node-key="menuId"
                   :default-checked-keys="roleDialog.form.menuIds"
                   :props="{ label: 'menuName', children: 'children' }" class="menu-tree" />
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="roleDialog.form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="roleDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="submitRole">确定</el-button>
      </template>
    </el-dialog>

    <!-- ===================== 菜单 对话框 ===================== -->
    <el-dialog v-model="menuDialog.visible" :title="menuDialog.mode === 'add' ? '新增权限接口' : '编辑权限接口'" width="520">
      <el-form :model="menuDialog.form" label-width="100px">
        <el-form-item label="上级菜单">
          <el-tree-select v-model="menuDialog.form.parentId" :data="menuTreeData"
            node-key="menuId" check-strictly default-expand-all
            :props="{ label: 'menuName', children: 'children' }" placeholder="留空=顶级目录" style="width: 100%" />
        </el-form-item>
        <el-form-item label="名称"><el-input v-model="menuDialog.form.menuName" placeholder="如 查看商品" /></el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="menuDialog.form.menuType">
            <el-radio value="M">目录</el-radio><el-radio value="C">菜单(页面)</el-radio><el-radio value="F">按钮(接口)</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="接口路径" v-if="menuDialog.form.menuType !== 'M'">
          <el-input v-model="menuDialog.form.path" placeholder="如 /goods/get（需与 Controller 路径一致）" />
        </el-form-item>
        <el-form-item label="权限码" v-if="menuDialog.form.menuType !== 'M'">
          <el-input v-model="menuDialog.form.perms" placeholder="如 goods:get（Sa-Token checkPermission 校验码）" />
        </el-form-item>
        <el-form-item label="排序"><el-input-number v-model="menuDialog.form.orderNum" :min="0" /></el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="menuDialog.form.status"><el-radio value="0">正常</el-radio><el-radio value="1">停用</el-radio></el-radio-group>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="menuDialog.form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="menuDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="submitMenu">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { ElTree } from 'element-plus'
import { useUserStore } from '@/store/user'
import {
  listUser, getUser, addUser, updateUser, deleteUser, resetUserPwd, changeUserStatus,
  listRole, getRole, addRole, updateRole, deleteRole, roleOptionSelect, roleMenuTreeselect,
  listMenu, getMenu, addMenu, updateMenu, deleteMenu, treeSelect
} from '@/api/system'

const router = useRouter()
const userStore = useUserStore()
const activeTab = ref('user')
const menuTreeRef = ref<InstanceType<typeof ElTree>>()

// ============ 统计数据 ============
const stats = reactive({ users: 0, roles: 0, menus: 0, perms: 0 })

// ============ 菜单树缓存 ============
const menuTreeData = ref<any[]>([])
const allMenuList = ref<any[]>([])

async function loadMenuTree() {
  const res: any = await treeSelect()
  menuTreeData.value = res?.data || res || []
}

async function refreshAllStats() {
  const [u, r, m]: any[] = await Promise.all([listUser({ pageNum: 1, pageSize: 1 }), listRole({ pageNum: 1, pageSize: 1 }), listMenu({})])
  stats.users = u?.data?.total || 0
  stats.roles = r?.data?.total || 0
  const menuData = m?.data || m || []
  const flat = Array.isArray(menuData) ? flattenTree(menuData) : []
  allMenuList.value = flat
  stats.menus = flat.filter((x: any) => x.menuType === 'F').length
  stats.perms = flat.filter((x: any) => x.perms).length
}

function flattenTree(tree: any[]): any[] {
  const out: any[] = []
  for (const node of tree) {
    out.push(node)
    if (node.children?.length) out.push(...flattenTree(node.children))
  }
  return out
}

// ============ 权限码矩阵（path ↔ perms ↔ roles）============
const permList = ref<any[]>([])

async function loadPermList() {
  await loadMenus()  // 确保菜单数据已加载
  const flat: any[] = allMenuList.value
  if (!flat.length) { permList.value = []; return }

  // 一次性拉取所有角色
  const rolesRes: any = await listRole({ pageNum: 1, pageSize: 100 })
  const roles = rolesRes?.data?.records || rolesRes?.data?.rows || rolesRes?.data?.list || []

  // 并行查询每个角色绑定的菜单
  const roleBindPromises = roles.map(async (role: any) => {
    const mr: any = await roleMenuTreeselect(role.roleId)
    const d = mr?.data || mr || {}
    return { role, checkedIds: d.checkedKeys || d.menuIds || [] }
  })
  const roleBinds = await Promise.all(roleBindPromises)

  // 为每个 permission 找到绑了它的角色名
  for (const m of flat) {
    if (!m.perms) continue
    m.roleNames = []
    for (const { role, checkedIds } of roleBinds) {
      if (checkedIds.includes(m.menuId)) {
        m.roleNames.push(role.roleName)
      }
    }
  }
  permList.value = flat.filter((x: any) => x.perms)
}

// ============ 用户 ============
const userQuery = reactive({ userName: '', status: '', pageNum: 1, pageSize: 10 })
const userList = ref<any[]>([])
const userTotal = ref(0)
const userSelection = ref<any[]>([])
const userLoading = ref(false)
const roleOptions = ref<any[]>([])
const userDialog = reactive({
  visible: false, mode: 'add' as 'add' | 'edit',
  form: { userId: undefined, userName: '', nickName: '', email: '', phoneNumber: '', remark: '', status: '0', roleIds: [] as number[] }
})

async function loadUsers() {
  userLoading.value = true
  try {
    const res: any = await listUser({ ...userQuery })
    const data = res?.data || res
    const list = data?.records || data?.rows || data?.list || []
    // 角色 ID → roleKey 映射（后端直接返回 roles: [1,3,...]）
    list.forEach((u: any) => {
      const roleIds: number[] = u.roles || []
      u.roleNames = roleIds.map((rid: number) => {
        const role = roleOptions.value.find(r => r.roleId === rid)
        return role?.roleKey || role?.roleName || `role${rid}`
      })
    })
    userList.value = list
    userTotal.value = data?.total || 0
  } finally { userLoading.value = false }
}

function resetUserQuery() { userQuery.userName = ''; userQuery.status = ''; loadUsers() }

function openUserDialog(mode: 'add' | 'edit', row?: any) {
  userDialog.mode = mode
  if (mode === 'edit' && row) {
    // 列表已带 roles:[roleId,...]，直接用（不再调 getUser）
    userDialog.form = {
      userId: row.userId, userName: row.userName, nickName: row.nickName,
      email: row.email || '', phoneNumber: row.phoneNumber || '',
      remark: row.remark || '', status: row.status,
      roleIds: row.roles || []
    }
    userDialog.visible = true
  } else {
    userDialog.form = { userId: undefined, userName: '', nickName: '', email: '', phoneNumber: '', remark: '', status: '0', roleIds: [] }
    userDialog.visible = true
  }
}

async function submitUser() {
  const payload = { user: { ...userDialog.form }, roleIds: userDialog.form.roleIds }
  if (userDialog.mode === 'add') { await addUser(payload); ElMessage.success('新增成功') }
  else { await updateUser(payload); ElMessage.success('修改成功') }
  userDialog.visible = false
  loadUsers(); refreshAllStats()
}

async function changeStatus(row: any, val: string) {
  try { await changeUserStatus({ userId: row.userId, status: val }); ElMessage.success('状态已更新') }
  catch { row.status = val === '0' ? '1' : '0' }
}

async function resetPwd(row: any) {
  await ElMessageBox.prompt('请输入新密码', '重置密码', { inputValue: '123456', confirmButtonText: '确定', cancelButtonText: '取消' })
    .then(async ({ value }) => { await resetUserPwd({ userId: row.userId, password: value }); ElMessage.success('密码已重置为 ' + value) })
    .catch(() => {})
}

async function delUser(row: any) {
  await ElMessageBox.confirm(`确定删除用户「${row.userName}」？`, '提示', { type: 'warning' })
  await deleteUser([row.userId]); ElMessage.success('删除成功'); loadUsers(); refreshAllStats()
}

async function batchDeleteUser() {
  const ids = userSelection.value.map((u: any) => u.userId)
  await ElMessageBox.confirm(`确定删除 ${ids.length} 个用户？`, '提示', { type: 'warning' })
  await deleteUser(ids); ElMessage.success('删除成功'); loadUsers(); refreshAllStats()
}

// ============ 角色 ============
const roleQuery = reactive({ roleName: '' as string, roleKey: '' as string, pageNum: 1, pageSize: 10 })
const roleList = ref<any[]>([])
const roleTotal = ref(0)
const roleLoading = ref(false)
const roleSelection = ref<any[]>([])
const roleDialog = reactive({
  visible: false, mode: 'add' as 'add' | 'edit',
  form: { roleId: undefined, roleName: '', roleKey: '', roleSort: 0, status: '0', remark: '', menuIds: [] as number[] }
})

function resetRoleQuery() { roleQuery.roleName = ''; roleQuery.roleKey = ''; loadRoles() }

async function loadRoles() {
  roleLoading.value = true
  try {
    const res: any = await listRole({ ...roleQuery })
    const data = res?.data || res
    const roles = data?.records || data?.rows || data?.list || []
    // 加载每个角色的已绑定 perms
    for (const role of roles) {
      const mr: any = await roleMenuTreeselect(role.roleId)
      const mrData = mr?.data || mr || {}
      const checkedIds = mrData.checkedKeys || []
      const menuPerms = checkedIds.map((id: number) => allMenuList.value.find((m: any) => m.menuId === id)?.perms).filter(Boolean)
      role.permList = menuPerms
    }
    roleList.value = roles
    roleTotal.value = data?.total || 0
  } finally { roleLoading.value = false }
}

function openRoleDialog(mode: 'add' | 'edit', row?: any) {
  roleDialog.mode = mode
  if (mode === 'edit' && row) {
    getRole(row.roleId).then((res: any) => {
      const d = res?.data || res || {}
      roleDialog.form = { roleId: d.roleId, roleName: d.roleName, roleKey: d.roleKey, roleSort: d.roleSort || 0, status: d.status, remark: d.remark || '', menuIds: d.menuIds || [] }
      nextTick(() => menuTreeRef.value?.setCheckedKeys(roleDialog.form.menuIds || []))
      roleDialog.visible = true
    })
  } else {
    roleDialog.form = { roleId: undefined, roleName: '', roleKey: '', roleSort: 0, status: '0', remark: '', menuIds: [] }
    nextTick(() => menuTreeRef.value?.setCheckedKeys([]))
    roleDialog.visible = true
  }
}

async function submitRole() {
  const checked = menuTreeRef.value?.getCheckedKeys() || []
  const half = menuTreeRef.value?.getHalfCheckedKeys() || []
  const payload = { role: { ...roleDialog.form }, menuIds: [...checked, ...half] as number[] }
  if (roleDialog.mode === 'add') { await addRole(payload); ElMessage.success('新增成功') }
  else { await updateRole(payload); ElMessage.success('修改成功') }
  roleDialog.visible = false
  loadRoles(); refreshAllStats()
}

async function batchDeleteRole() {
  const ids = roleSelection.value.map((r: any) => r.roleId)
  await ElMessageBox.confirm(`确定删除选中的 ${ids.length} 个角色？`, '提示', { type: 'warning' })
  await deleteRole(ids); ElMessage.success('删除成功'); loadRoles(); refreshAllStats()
}

async function delRole(row: any) {
  await ElMessageBox.confirm(`确定删除角色「${row.roleName}」？`, '提示', { type: 'warning' })
  await deleteRole([row.roleId]); ElMessage.success('删除成功'); loadRoles(); refreshAllStats()
}

// ============ 菜单（权限接口）============
const menuLoading = ref(false)
const menuTreeList = ref<any[]>([])
const menuDialog = reactive({
  visible: false, mode: 'add' as 'add' | 'edit',
  form: { menuId: undefined, parentId: 0, menuName: '', menuType: 'F', path: '', perms: '', orderNum: 0, status: '0', remark: '' }
})

async function loadMenus() {
  menuLoading.value = true
  try {
    const res: any = await listMenu({})
    const data = res?.data || res || []
    const isTree = Array.isArray(data) && data.some((d: any) => d.children?.length)
    menuTreeList.value = isTree ? data : buildTree(Array.isArray(data) ? data : [])
  } finally { menuLoading.value = false }
}

function buildTree(list: any[]): any[] {
  const map = new Map<number, any>()
  const roots: any[] = []
  list.forEach(item => map.set(item.menuId, { ...item, children: [] }))
  map.forEach(item => {
    if (item.parentId && item.parentId !== 0 && map.has(item.parentId)) {
      map.get(item.parentId).children.push(item)
    } else { roots.push(item) }
  })
  return roots
}

function openMenuDialog(mode: 'add' | 'edit', row?: any, parent?: any) {
  menuDialog.mode = mode
  if (mode === 'edit' && row) {
    getMenu(row.menuId).then((res: any) => {
      const d = res?.data || res || {}
      menuDialog.form = { ...d }
      menuDialog.visible = true
    })
  } else {
    menuDialog.form = { menuId: undefined, parentId: parent ? parent.menuId : 0, menuName: '', menuType: parent ? (parent.menuType === 'M' ? 'C' : 'F') : 'M', path: '', perms: '', orderNum: 0, status: '0', remark: '' }
    menuDialog.visible = true
  }
}

async function submitMenu() {
  if (menuDialog.mode === 'add') { await addMenu({ ...menuDialog.form }); ElMessage.success('新增成功') }
  else { await updateMenu({ ...menuDialog.form }); ElMessage.success('修改成功') }
  menuDialog.visible = false
  loadMenus(); loadMenuTree(); refreshAllStats(); loadPermList()
}

async function delMenu(row: any) {
  if (row.children?.length) { ElMessage.warning('有子菜单，不允许删除'); return }
  await ElMessageBox.confirm(`确定删除「${row.menuName}」？`, '提示', { type: 'warning' })
  await deleteMenu(row.menuId); ElMessage.success('删除成功'); loadMenus(); loadMenuTree(); refreshAllStats(); loadPermList()
}

// ============ Tab 切换时按需加载 ============
function onTabChange(tab: string) {
  if (tab === 'perm' && permList.value.length === 0) loadPermList()
}

// ============ 初始化 ============
onMounted(() => {
  loadUsers(); loadRoles(); loadMenus(); loadMenuTree(); refreshAllStats()
  roleOptionSelect().then((res: any) => { roleOptions.value = res?.data || res || [] })
})

function goBack() { router.push('/') }
function handleLogout() { userStore.fedLogOut(); ElMessage.info('已退出') }
</script>

<style scoped>
.admin-layout { padding: 16px; background: #f0f2f5; min-height: 100vh; }
.admin-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.admin-header h2 { margin: 0; }
.header-right { display: flex; align-items: center; gap: 10px; }
.stats-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 16px; }
.stat-card { cursor: pointer; text-align: center; transition: transform .2s; }
.stat-card:hover { transform: translateY(-4px); }
.stat-num { font-size: 32px; font-weight: bold; color: #409EFF; }
.stat-label { font-size: 13px; color: #909399; margin-top: 4px; }
.admin-main { border-radius: 8px; }
.toolbar { margin-bottom: 12px; }
.search-form { margin-bottom: 12px; }
.hint { font-size: 12px; color: #909399; margin: 0 0 12px 0; }
.muted { color: #c0c4cc; font-size: 12px; }
.perm-code { font-size: 12px; color: #e6a23c; background: #fdf6ec; padding: 2px 6px; border-radius: 3px; }
.path-code { font-size: 12px; color: #409EFF; background: #ecf5ff; padding: 2px 6px; border-radius: 3px; }
.menu-tree { max-height: 300px; overflow-y: auto; border: 1px solid #ebeef5; border-radius: 4px; padding: 8px; }
</style>