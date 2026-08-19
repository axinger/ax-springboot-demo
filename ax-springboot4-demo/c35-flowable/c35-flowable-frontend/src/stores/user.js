import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export const useUserStore = defineStore('user', () => {
  // 状态
  const userId = ref(localStorage.getItem('userId') || 'admin')
  const userName = ref(localStorage.getItem('userName') || '系统管理员')
  const token = ref(localStorage.getItem('token') || '')
  const roles = ref(JSON.parse(localStorage.getItem('roles') || '[]'))

  // 计算属性
  const isLoggedIn = computed(() => !!token.value)

  // 方法
  const setUserInfo = (info) => {
    userId.value = info.userId
    userName.value = info.userName
    token.value = info.token
    roles.value = info.roles || []

    localStorage.setItem('userId', info.userId)
    localStorage.setItem('userName', info.userName)
    localStorage.setItem('token', info.token)
    localStorage.setItem('roles', JSON.stringify(info.roles || []))
  }

  const logout = () => {
    userId.value = ''
    userName.value = ''
    token.value = ''
    roles.value = []

    localStorage.removeItem('userId')
    localStorage.removeItem('userName')
    localStorage.removeItem('token')
    localStorage.removeItem('roles')
  }

  return {
    userId,
    userName,
    token,
    roles,
    isLoggedIn,
    setUserInfo,
    logout,
  }
})
