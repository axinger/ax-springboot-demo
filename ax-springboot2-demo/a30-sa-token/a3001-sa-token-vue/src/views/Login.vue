<template>
  <div class="login-container">
    <el-card class="login-card" shadow="always">
      <!-- 头部 -->
      <div class="login-header">
        <div class="logo">🔐</div>
        <h2 class="title">Sa-Token RBAC 管理系统</h2>
        <p class="subtitle">基于 Sa-Token 的权限管理登录演示</p>
      </div>

      <!-- 模式切换标签 -->
      <el-tabs v-model="activeMode" class="login-tabs">
        <!-- ========== 账号密码登录 ========== -->
        <el-tab-pane label="账号密码登录" name="password">
          <el-form
            ref="formRef"
            :model="form"
            :rules="rules"
            label-position="top"
            @keyup.enter="handleLogin"
          >
            <el-form-item prop="username">
              <el-input
                v-model="form.username"
                placeholder="请输入用户名"
                :prefix-icon="User"
                size="large"
              />
            </el-form-item>
            <el-form-item prop="password">
              <el-input
                v-model="form.password"
                type="password"
                placeholder="请输入密码"
                :prefix-icon="Lock"
                size="large"
                show-password
              />
            </el-form-item>
            <el-form-item>
              <el-button
                type="primary"
                :loading="loading"
                size="large"
                style="width: 100%"
                @click="handleLogin"
              >
                登 录
              </el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- ========== 快速登录 ========== -->
        <el-tab-pane label="快速登录" name="quick">
          <p class="quick-tip">点击用户直接登录（密码统一为 123456）</p>
          <div class="quick-grid">
            <el-button
              v-for="user in quickUsers"
              :key="user.username"
              :type="user.btnType"
              plain
              class="quick-btn"
              @click="quickLogin(user.username)"
            >
              <div class="quick-user-label">{{ user.label }}</div>
              <div class="quick-user-role">{{ user.role }}</div>
            </el-button>
          </div>
        </el-tab-pane>
      </el-tabs>

      <!-- ========== 用户信息表 ========== -->
      <el-divider>
            <span class="divider-text">测试用户一览</span>
          </el-divider>

      <el-table :data="userInfos" size="small" stripe border max-height="260">
        <el-table-column prop="username" label="账号" width="80" align="center" />
        <el-table-column prop="role" label="角色标识" width="130">
          <template #default="{ row }">
            <el-tag size="small" :type="row.tagType" effect="plain">{{ row.role }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="desc" label="权限说明" min-width="180" />
      </el-table>

      <!-- 底部 -->
      <div class="login-footer">
        <span>© 2026 Sa-Token Demo · 所有账号默认密码 123456</span>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()

const activeMode = ref('password')
const loading = ref(false)
const formRef = ref<FormInstance>()

const form = reactive({ username: '', password: '123456' })

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

/** 快速登录用户列表 */
const quickUsers = [
  { username: 'jim',     label: 'jim',     role: 'SUPER_ADMIN',  btnType: 'danger'  as const },
  { username: 'admin',   label: 'admin',   role: 'ROOT',         btnType: 'danger'  as const },
  { username: 'lucy',    label: 'lucy',    role: 'GOODS_ADMIN',  btnType: 'warning' as const },
  { username: 'tom',     label: 'tom',     role: 'ORDER_ADMIN',  btnType: 'warning' as const },
  { username: 'jack',    label: 'jack',    role: 'GOODS_VIEWER', btnType: 'success' as const },
  { username: 'alice',   label: 'alice',   role: 'ORDER_VIEWER', btnType: 'success' as const },
  { username: 'bob',     label: 'bob',     role: '双 VIEWER',    btnType: 'primary' as const },
  { username: 'charlie', label: 'charlie', role: 'VIEWER+ADMIN', btnType: 'primary' as const },
  { username: 'dave',    label: 'dave',    role: 'ACCOUNT_ADMIN',btnType: 'info'    as const },
  { username: 'eric',    label: 'eric',    role: 'ACCOUNT',      btnType: ''        as const },
]

/** 用户权限说明表 */
const userInfos = [
  { username: 'jim',     role: 'SUPER_ADMIN',  desc: '超级管理员，拥有全部权限',     tagType: 'danger' },
  { username: 'admin',   role: 'ROOT',         desc: '系统内置超管，拥有全部权限',     tagType: 'danger' },
  { username: 'lucy',    role: 'GOODS_ADMIN',  desc: '商品模块：增删改查 + 订单报表查看', tagType: 'warning' },
  { username: 'tom',     role: 'ORDER_ADMIN',  desc: '订单模块：增删改查 + 商品报表查看', tagType: 'warning' },
  { username: 'jack',    role: 'GOODS_VIEWER', desc: '商品模块：仅查看（GET）',       tagType: 'success' },
  { username: 'alice',   role: 'ORDER_VIEWER', desc: '订单模块：仅查看（GET）',       tagType: 'success' },
  { username: 'bob',     role: 'GOODS_VIEWER + ORDER_VIEWER', desc: '商品 + 订单：均可查看', tagType: 'primary' },
  { username: 'charlie', role: 'GOODS_VIEWER + ORDER_ADMIN',  desc: '商品只读 + 订单全操作',   tagType: 'primary' },
  { username: 'dave',    role: 'ACCOUNT_ADMIN',desc: '账号模块：用户/角色管理',       tagType: 'info' },
  { username: 'eric',    role: 'ACCOUNT',      desc: '仅登录，无模块权限（实习生）',    tagType: '' },
]

async function handleLogin() {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      await userStore.loginByUsername({ username: form.username, password: form.password })
      await userStore.getInfo()
      ElMessage.success('登录成功，欢迎回来！')
      router.push('/')
    } catch (e: any) {
      ElMessage.error(e?.message || '登录失败，请检查用户名和密码')
    } finally {
      loading.value = false
    }
  })
}

async function quickLogin(username: string) {
  loading.value = true
  try {
    await userStore.loginByUsername({ username, password: '123456' })
    await userStore.getInfo()
    ElMessage.success(`${username}，快速登录成功！`)
    router.push('/')
  } catch (e: any) {
    ElMessage.error(e?.message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #4f46e5 0%, #7c3aed 50%, #ec4899 100%);
  padding: 20px;
  box-sizing: border-box;
}

.login-card {
  width: 520px;
  border-radius: 12px;
  padding: 8px 12px;
}

.login-header {
  text-align: center;
  margin-bottom: 8px;
}

.logo {
  font-size: 40px;
  margin-bottom: 4px;
}

.title {
  margin: 6px 0 4px;
  font-size: 22px;
  color: #303133;
}

.subtitle {
  margin: 0;
  font-size: 13px;
  color: #909399;
}

.login-tabs :deep(.el-tabs__nav-wrap::after) {
  background-color: transparent;
}

/* 快速登录按钮网格 */
.quick-tip {
  margin: 4px 0 14px;
  font-size: 13px;
  color: #909399;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
}

.quick-btn {
  height: auto !important;
  padding: 10px 8px !important;
}

.quick-user-label {
  font-size: 15px;
  font-weight: 600;
}

.quick-user-role {
  font-size: 11px;
  opacity: 0.75;
  margin-top: 2px;
}

/* 分割线文字 */
.divider-text {
  font-size: 12px;
  color: #c0c4cc;
}

/* 底部 */
.login-footer {
  text-align: center;
  margin-top: 14px;
  font-size: 12px;
  color: #c0c4cc;
}
</style>
