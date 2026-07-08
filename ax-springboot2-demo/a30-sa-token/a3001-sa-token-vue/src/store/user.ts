/**
 * 用户 Store（对齐 plus-ui 的 store/modules/user.ts 行为规范）
 *
 * plus-ui 流程：
 *   1. loginByUsername → 拿到 accessToken → 保存到 localStorage
 *   2. getInfo → 拿到 roles + permissions → 存到 store
 *   3. logOut → 调接口 + 清 localStorage
 */
import { defineStore } from 'pinia';
import { login, logout, getUserInfo } from '@/api/login';
import type { LoginData } from '@/api/types';
import router from '@/router';

const TOKEN_KEY = 'Authorization';

interface State {
  token: string;
  roles: string[];
  permissions: string[];
}

export const useUserStore = defineStore('user', {
  state: (): State => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    roles: [],
    permissions: []
  }),

  getters: {
    isLogin: (state) => !!state.token,
    isSuperAdmin: (state) =>
      state.roles.includes('SUPER_ADMIN') || state.roles.includes('ROOT')
  },

  actions: {
    /** 登录（step 1：获取 token） */
    async loginByUsername(data: LoginData) {
      const res: any = await login(data);
      // plus-ui 返回 { data: { accessToken, refreshToken } }
      const token = res?.data?.accessToken || res?.accessToken || '';
      this.token = `Bearer ${token}`;
      localStorage.setItem(TOKEN_KEY, this.token);
    },

    /** 获取用户信息（step 2：获取角色和权限码） */
    async getInfo() {
      const res: any = await getUserInfo();
      const data = res?.data || res;
      this.roles = data?.roles || [];
      this.permissions = data?.permissions || [];
    },

    /** 注销 */
    async logOut() {
      try {
        await logout();
      } catch (e) { /* ignore */ }
      this.token = '';
      this.roles = [];
      this.permissions = [];
      localStorage.removeItem(TOKEN_KEY);
      router.push('/login');
    },

    /** 登出（前端直接清除，不调接口） */
    fedLogOut() {
      this.token = '';
      this.roles = [];
      this.permissions = [];
      localStorage.removeItem(TOKEN_KEY);
      router.push('/login');
    },

    /** 工具：是否有某角色（超管直接 true） */
    hasRole(role: string | string[]): boolean {
      if (this.isSuperAdmin) return true;
      const roles = Array.isArray(role) ? role : [role];
      return roles.some(r => this.roles.includes(r));
    },

    /** 工具：是否有某权限码（超管直接 true） */
    hasPermission(perm: string | string[]): boolean {
      if (this.isSuperAdmin) return true;
      const perms = Array.isArray(perm) ? perm : [perm];
      return perms.some(p => this.permissions.includes(p));
    }
  }
});
