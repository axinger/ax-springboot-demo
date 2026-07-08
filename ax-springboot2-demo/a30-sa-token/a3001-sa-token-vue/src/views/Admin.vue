<template>
  <div class="admin-page">
    <el-card shadow="never">
      <el-tabs v-model="activeTab">
        <!-- ==================== 用户管理 ==================== -->
        <el-tab-pane label="用户管理" name="user">
          <!-- 搜索栏 -->
          <el-form :inline="true" :model="userQuery" class="search-form">
            <el-form-item label="用户名"><el-input v-model="userQuery.userName" placeholder="请输入用户名" clearable /></el-form-item>
            <el-form-item label="状态">
              <el-select v-model="userQuery.status" placeholder="全部" clearable style="width: 120px">
                <el-option label="正常" value="0" />
                <el-option label="停用" value="1" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="loadUsers">查询</el-button>
              <el-button @click="resetUserQuery">重置</el-button>
            </el-form-item>
          </el-form>

          <!-- 操作栏 -->
          <div class="toolbar">
            <el-button type="primary" @click="openUserDialog('add')">新增用户</el-button>
            <el-button type="danger" :disabled="!userSelection.length" @click="batchDeleteUser">批量删除</el-button>
          </div>

          <!-- 用户表格 -->
          <el-table :data="userList" border @selection-change="userSelection = $event">
            <el-table-column type="selection" width="50" />
            <el-table-column prop="userId" label="ID" width="60" />
            <el-table-column prop="userName" label="用户名" width="120" />
            <el-table-column prop="nickName" label="昵称" width="120" />
            <el-table-column label="角色" min-width="200">
              <template #default="{ row }">
                <el-tag v-for="r in row.roleNames || []" :key="r" size="small" style="margin: 2px">{{ r }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="80">
              <template #default="{ row }">
                <el-switch
                  v-model="row.status"
                  active-value="0" inactive-value="1"
                  @change="val => handleStatusChange(row, val)"
                />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="220" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="openUserDialog('edit', row)">编辑</el-button>
                <el-button type="warning" link size="small" @click="handleResetPwd(row)">重置密码</el-button>
                <el-button type="danger" link size="small" @click="handleDelUser(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <!-- 分页 -->
          <el-pagination
            v-model:current-page="userQuery.pageNum"
            v-model:page-size="userQuery.pageSize"
            :total="userTotal"
            layout="total, sizes, prev, pager, next"
            @size-change="loadUsers" @current-change="loadUsers"
            style="margin-top: 12px; justify-content: flex-end; display: flex;"
          />
        </el-tab-pane>

        <!-- ==================== 角色管理 ==================== -->
        <el-tab-pane label="角色管理" name="role">
          <el-form :inline="true" :model="roleQuery" class="search-form">
            <el-form-item label="角色名"><el-input v-model="roleQuery.roleName" placeholder="请输入角色名" clearable /></el-form-item>
            <el-form-item>
              <el-button type="primary" @click="loadRoles">查询</el-button>
            </el-form-item>
          </el-form>

          <div class="toolbar">
            <el-button type="primary" @click="openRoleDialog('add')">新增角色</el-button>
            <el-button type="danger" :disabled="!roleSelection.length" @click="batchDeleteRole">批量删除</el-button>
          </div>

          <el-table :data="roleList" border @selection-change="roleSelection = $event">
            <el-table-column type="selection" width="50" />
            <el-table-column prop="roleId" label="ID" width="60" />
            <el-table-column prop="roleName" label="角色名" width="140" />
            <el-table-column prop="roleKey" label="角色标识" width="140">
              <template #default="{ row }">
                <code class="perm-code">{{ row.roleKey }}</code>
              </template>
            </el-table-column>
            <el-table-column prop="roleSort" label="排序" width="70" />
            <el-table-column label="状态" width="80">
              <template #default="{ row }">
                <el-tag :type="row.status === '0' ? 'success' : 'info'">{{ row.status === '0' ? '正常' : '停用' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="绑定权限数" width="100" align="center">
              <template #default="{ row }">
                <el-tag type="info" size="small">{{ (row.menuIds || []).length }} 个</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="openRoleDialog('edit', row)">编辑</el-button>
                <el-button type="danger" link size="small" @click="handleDelRole(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <el-pagination
            v-model:current-page="roleQuery.pageNum"
            v-model:page-size="roleQuery.pageSize"
            :total="roleTotal"
            layout="total, sizes, prev, pager, next"
            @size-change="loadRoles" @current-change="loadRoles"
            style="margin-top: 12px; justify-content: flex-end; display: flex;"
          />
        </el-tab-pane>

        <!-- ==================== 菜单（权限）管理 ==================== -->
        <el-tab-pane label="菜单权限管理" name="menu">
          <el-form :inline="true" :model="menuQuery" class="search-form">
            <el-form-item label="菜单名"><el-input v-model="menuQuery.menuName" placeholder="请输入菜单名" clearable /></el-form-item>
            <el-form-item>
              <el-button type="primary" @click="loadMenus">查询</el-button>
            </el-form-item>
          </el-form>

          <div class="toolbar">
            <el-button type="primary" @click="openMenuDialog('add')">新增菜单</el-button>
          </div>

          <!-- 树形菜单表格 -->
          <el-table
            :data="menuTreeList"
            row-key="menuId"
            border
            :tree-props="{ children: 'children' }"
            default-expand-all
          >
            <el-table-column prop="menuName" label="菜单/按钮名称" min-width="180" />
            <el-table-column prop="menuType" label="类型" width="80">
              <template #default="{ row }">
                <el-tag v-if="row.menuType === 'M'" type="info">目录</el-tag>
                <el-tag v-else-if="row.menuType === 'C'" type="primary">菜单</el-tag>
                <el-tag v-else type="warning">按钮</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="path" label="接口路径" width="180">
              <template #default="{ row }">
                <code class="path-code">{{ row.path || '—' }}</code>
              </template>
            </el-table-column>
            <el-table-column prop="perms" label="权限码（Sa-Token 校验）" width="200">
              <template #default="{ row }">
                <code class="perm-code">{{ row.perms || '—' }}</code>
              </template>
            </el-table-column>
            <el-table-column prop="orderNum" label="排序" width="70" />
            <el-table-column label="状态" width="80">
              <template #default="{ row }">
                <el-tag :type="row.status === '0' ? 'success' : 'info'" size="small">{{ row.status === '0' ? '正常' : '停用' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="openMenuDialog('add', null, row)">新增</el-button>
                <el-button type="primary" link size="small" @click="openMenuDialog('edit', row)">编辑</el-button>
                <el-button type="danger" link size="small" @click="handleDelMenu(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <!-- ==================== 用户新增/编辑 对话框 ==================== -->
    <el-dialog v-model="userDialog.visible" :title="userDialog.mode === 'add' ? '新增用户' : '编辑用户'" width="500px">
      <el-form :model="userDialog.form" label-width="80px">
        <el-form-item label="用户名"><el-input v-model="userDialog.form.userName" :disabled="userDialog.mode === 'edit'" /></el-form-item>
        <el-form-item label="昵称"><el-input v-model="userDialog.form.nickName" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="userDialog.form.email" /></el-form-item>
        <el-form-item label="手机"><el-input v-model="userDialog.form.phoneNumber" /></el-form-item>
        <el-form-item label="角色">
          <el-select v-model="userDialog.form.roleIds" multiple placeholder="选择角色" style="width: 100%">
            <el-option v-for="r in roleOptions" :key="r.roleId" :label="r.roleName" :value="r.roleId" />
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

    <!-- ==================== 角色新增/编辑 对话框 ==================== -->
    <el-dialog v-model="roleDialog.visible" :title="roleDialog.mode === 'add' ? '新增角色' : '编辑角色'" width="600px">
      <el-form :model="roleDialog.form" label-width="80px">
        <el-form-item label="角色名"><el-input v-model="roleDialog.form.roleName" /></el-form-item>
        <el-form-item label="角色标识"><el-input v-model="roleDialog.form.roleKey" placeholder="如 GOODS_ADMIN" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="roleDialog.form.roleSort" :min="0" /></el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="roleDialog.form.status">
            <el-radio value="0">正常</el-radio>
            <el-radio value="1">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="菜单权限">
          <el-tree
            ref="menuTreeRef"
            :data="menuTreeData"
            show-checkbox
            node-key="menuId"
            :default-checked-keys="roleDialog.form.menuIds || []"
            :props="{ label: 'menuName', children: 'children' }"
            class="menu-tree"
          />
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="roleDialog.form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="roleDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="submitRole">确定</el-button>
      </template>
    </el-dialog>

    <!-- ==================== 菜单新增/编辑 对话框 ==================== -->
    <el-dialog v-model="menuDialog.visible" :title="menuDialog.mode === 'add' ? '新增菜单' : '编辑菜单'" width="500px">
      <el-form :model="menuDialog.form" label-width="100px">
        <el-form-item label="上级菜单">
          <el-tree-select
            v-model="menuDialog.form.parentId"
            :data="menuTreeData"
            node-key="menuId"
            :props="{ label: 'menuName', children: 'children' }"
            check-strictly
            placeholder="选择上级（不选=顶级目录）"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="名称"><el-input v-model="menuDialog.form.menuName" /></el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="menuDialog.form.menuType">
            <el-radio value="M">目录</el-radio>
            <el-radio value="C">菜单(页面)</el-radio>
            <el-radio value="F">按钮(接口)</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="接口路径" v-if="menuDialog.form.menuType !== 'M'">
          <el-input v-model="menuDialog.form.path" placeholder="如 /goods/get" />
        </el-form-item>
        <el-form-item label="权限码" v-if="menuDialog.form.menuType !== 'M'">
          <el-input v-model="menuDialog.form.perms" placeholder="如 goods:get（Sa-Token 校验码）" />
        </el-form-item>
        <el-form-item label="排序"><el-input-number v-model="menuDialog.form.orderNum" :min="0" /></el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="menuDialog.form.status">
            <el-radio value="0">正常</el-radio>
            <el-radio value="1">停用</el-radio>
          </el-radio-group>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import type { ElTree } from 'element-plus'
import { useUserStore } from '@/store/user'
import {
  listUser, getUser, addUser, updateUser, deleteUser, resetUserPwd, changeUserStatus,
  listRole, getRole, addRole, updateRole, deleteRole, roleOptionSelect, roleMenuTreeselect,
  listMenu, getMenu, addMenu, updateMenu, deleteMenu, treeSelect
} from '@/api/system'

const userStore = useUserStore()
const activeTab = ref('user')

// ============ 通用：菜单树 ============
const menuTreeData = ref<any[]>([])
const menuTreeRef = ref<InstanceType<typeof ElTree>>()
const roleOptions = ref<any[]>([])

async function loadMenuTree() {
  const res: any = await treeSelect()
  menuTreeData.value = res?.data || res || []
}

async function loadRoleOptions() {
  const res: any = await roleOptionSelect()
  roleOptions.value = res?.data || res || []
}

// ============ 用户管理 ============
const userQuery = reactive({ userName: '', status: '', pageNum: 1, pageSize: 10 })
const userList = ref<any[]>([])
const userTotal = ref(0)
const userSelection = ref<any[]>([])
const userDialog = reactive({
  visible: false,
  mode: 'add' as 'add' | 'edit',
  form: { userId: undefined, userName: '', nickName: '', email: '', phoneNumber: '', remark: '', status: '0', roleIds: [] as number[] }
})

async function loadUsers() {
  const res: any = await listUser({ ...userQuery })
  const data = res?.data || res
  userList.value = data?.rows || data?.list || []
  userTotal.value = data?.total || 0
}

function resetUserQuery() {
  userQuery.userName = ''
  userQuery.status = ''
  userQuery.pageNum = 1
  loadUsers()
}

function openUserDialog(mode: 'add' | 'edit', row?: any) {
  userDialog.mode = mode
  if (mode === 'edit' && row) {
    getUser(row.userId).then((res: any) => {
      const data = res?.data || res
      userDialog.form = {
        userId: data.userId,
        userName: data.userName,
        nickName: data.nickName,
        email: data.email || '',
        phoneNumber: data.phoneNumber || '',
        remark: data.remark || '',
        status: data.status,
        roleIds: data.roleIds || []
      }
      userDialog.visible = true
    })
  } else {
    userDialog.form = { userId: undefined, userName: '', nickName: '', email: '', phoneNumber: '', remark: '', status: '0', roleIds: [] }
    userDialog.visible = true
  }
}

async function submitUser() {
  const payload = { user: { ...userDialog.form }, roleIds: userDialog.form.roleIds }
  if (userDialog.mode === 'add') {
    await addUser(payload)
    ElMessage.success('新增成功')
  } else {
    await updateUser(payload)
    ElMessage.success('修改成功')
  }
  userDialog.visible = false
  loadUsers()
}

async function handleStatusChange(row: any, val: string) {
  try {
    await changeUserStatus({ userId: row.userId, status: val as string })
    ElMessage.success('状态已更新')
  } catch (e) {
    row.status = val === '0' ? '1' : '0'  // 回滚
  }
}

async function handleResetPwd(row: any) {
  await ElMessageBox.prompt('请输入新密码', '重置密码', { inputValue: '123456', confirmButtonText: '确定', cancelButtonText: '取消' })
    .then(async ({ value }) => {
      await resetUserPwd({ userId: row.userId, password: value })
      ElMessage.success('密码已重置')
    })
    .catch(() => {})
}

async function handleDelUser(row: any) {
  await ElMessageBox.confirm(`确定删除用户「${row.userName}」？`, '提示', { type: 'warning' })
  await deleteUser([row.userId])
  ElMessage.success('删除成功')
  loadUsers()
}

async function batchDeleteUser() {
  const ids = userSelection.value.map((u: any) => u.userId)
  await ElMessageBox.confirm(`确定删除选中的 ${ids.length} 个用户？`, '提示', { type: 'warning' })
  await deleteUser(ids)
  ElMessage.success('删除成功')
  loadUsers()
}

// ============ 角色管理 ============
const roleQuery = reactive({ roleName: '' as string, pageNum: 1, pageSize: 10 })
const roleList = ref<any[]>([])
const roleTotal = ref(0)
const roleSelection = ref<any[]>([])
const roleDialog = reactive({
  visible: false,
  mode: 'add' as 'add' | 'edit',
  form: { roleId: undefined, roleName: '', roleKey: '', roleSort: 0, status: '0', remark: '', menuIds: [] as number[] }
})

async function loadRoles() {
  const res: any = await listRole({ ...roleQuery })
  const data = res?.data || res
  const roles = data?.rows || data?.list || []
  // 每个角色查其绑定的菜单数
  for (const role of roles) {
    const mr: any = await roleMenuTreeselect(role.roleId)
    const d = mr?.data || mr || {}
    role.menuIds = d.checkedKeys || d.menuIds || []
    role.menuCheckedCount = role.menuIds.length
  }
  roleList.value = roles
  roleTotal.value = data?.total || 0
}

function openRoleDialog(mode: 'add' | 'edit', row?: any) {
  roleDialog.mode = mode
  if (mode === 'edit' && row) {
    getRole(row.roleId).then((res: any) => {
      const data = res?.data || res
      roleDialog.form = {
        roleId: data.roleId,
        roleName: data.roleName,
        roleKey: data.roleKey,
        roleSort: data.roleSort || 0,
        status: data.status,
        remark: data.remark || '',
        menuIds: data.menuIds || []
      }
      // 等 DOM 更新完再勾选
      nextTick(() => menuTreeRef.value?.setCheckedKeys(roleDialog.form.menuIds))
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
  const halfChecked = menuTreeRef.value?.getHalfCheckedKeys() || []
  const menuIds = [...checked, ...halfChecked] as number[]
  const payload = { role: { ...roleDialog.form }, menuIds }
  if (roleDialog.mode === 'add') {
    await addRole(payload)
    ElMessage.success('新增成功')
  } else {
    await updateRole(payload)
    ElMessage.success('修改成功')
  }
  roleDialog.visible = false
  loadRoles()
}

async function handleDelRole(row: any) {
  await ElMessageBox.confirm(`确定删除角色「${row.roleName}」？`, '提示', { type: 'warning' })
  await deleteRole([row.roleId])
  ElMessage.success('删除成功')
  loadRoles()
}

async function batchDeleteRole() {
  const ids = roleSelection.value.map((r: any) => r.roleId)
  await ElMessageBox.confirm(`确定删除选中的 ${ids.length} 个角色？`, '提示', { type: 'warning' })
  await deleteRole(ids)
  ElMessage.success('删除成功')
  loadRoles()
}

// ============ 菜单（权限）管理 ============
const menuQuery = reactive({ menuName: '' })
const menuTreeList = ref<any[]>([])
const menuDialog = reactive({
  visible: false,
  mode: 'add' as 'add' | 'edit',
  form: { menuId: undefined, parentId: 0, menuName: '', menuType: 'F', path: '', perms: '', orderNum: 0, status: '0', remark: '' }
})

async function loadMenus() {
  const res: any = await listMenu({ ...menuQuery })
  const data = res?.data || res || []
  // 兼容两种返回：平铺列表 或 已嵌套的树
  const isTree = Array.isArray(data) && data.some((d: any) => d.children?.length)
  menuTreeList.value = isTree ? data : buildTree(Array.isArray(data) ? data : [])
}

function buildTree(list: any[]): any[] {
  const map = new Map<number, any>()
  const roots: any[] = []
  list.forEach(item => map.set(item.menuId, { ...item, children: [] }))
  map.forEach(item => {
    if (item.parentId && item.parentId !== 0 && map.has(item.parentId)) {
      map.get(item.parentId).children.push(item)
    } else {
      roots.push(item)
    }
  })
  return roots
}

async function openMenuDialog(mode: 'add' | 'edit', row?: any, parent?: any) {
  menuDialog.mode = mode
  if (mode === 'edit' && row) {
    const res: any = await getMenu(row.menuId)
    const data = res?.data || res
    menuDialog.form = { ...data }
    menuDialog.visible = true
  } else {
    menuDialog.form = {
      menuId: undefined,
      parentId: parent ? parent.menuId : 0,
      menuName: '',
      menuType: parent ? (parent.menuType === 'M' ? 'C' : 'F') : 'M',
      path: '',
      perms: '',
      orderNum: 0,
      status: '0',
      remark: ''
    }
    menuDialog.visible = true
  }
}

async function submitMenu() {
  if (menuDialog.mode === 'add') {
    await addMenu({ ...menuDialog.form })
    ElMessage.success('新增成功')
  } else {
    await updateMenu({ ...menuDialog.form })
    ElMessage.success('修改成功')
  }
  menuDialog.visible = false
  loadMenus()
  loadMenuTree()  // 刷新树缓存
}

async function handleDelMenu(row: any) {
  await ElMessageBox.confirm(`确定删除「${row.menuName}」？`, '提示', { type: 'warning' })
  await deleteMenu(row.menuId)
  ElMessage.success('删除成功')
  loadMenus()
  loadMenuTree()
}

// ============ 初始化 ============
onMounted(() => {
  loadUsers()
  loadMenuTree()
  loadRoleOptions()
  // 懒加载其他 tab 数据（切换 tab 时加载）
  setTimeout(() => { loadRoles(); loadMenus() }, 500)
