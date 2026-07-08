import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/store/user'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/Home.vue'),
    meta: { title: 'RBAC 验证首页' }
  },
  {
    path: '/admin',
    name: 'Admin',
    component: () => import('@/views/Admin.vue'),
    meta: {
      title: '系统管理',
      requiresAdmin: true  // 仅管理员（超管 + ACCOUNT_ADMIN）可访问
    }
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach(async (to, _from, next) => {
  const userStore = useUserStore()

  if (to.meta.public) {
    next()
  } else if (!userStore.isLogin) {
    next('/login')
  } else if (to.meta.requiresAdmin) {
    // 有 token 但 roles 为空（页面刷新后）→ 先拉一次用户信息
    if (userStore.roles.length === 0) {
      try {
        await userStore.getInfo()
      } catch {
        next('/login'); return
      }
    }
    const isAdmin = userStore.isSuperAdmin || userStore.hasRole('ACCOUNT_ADMIN')
    if (isAdmin) {
      next()
    } else {
      next('/')  // 非管理员跳回首页
    }
  } else {
    next()
  }
})

export default router
