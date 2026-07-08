/**
 * Axios 请求封装（对齐 plus-ui / RuoYi-Vue-Plus 的 utils/request.ts）
 *
 * 核心规范：
 *   - Base URL: /api → vite proxy 转发到 http://localhost:13001
 *   - Token: Authorization: Bearer <token>（与 Sa-Token token-prefix: Bearer 配合）
 *   - 成功: code === 200 → resolve(data)
 *   - 401: 跳转 /login
 *   - 其他 code: 弹错误提示 + reject
 */
import axios, { type InternalAxiosRequestConfig, type AxiosResponse } from 'axios';
import { ElMessage, ElMessageBox } from 'element-plus';

const TOKEN_KEY = 'Authorization';
const BASE_URL = '/api';
const SUCCESS_CODE = 200;
const UNAUTHORIZED = 401;

const service = axios.create({
  baseURL: BASE_URL,
  timeout: 10000
});

// ======================== 请求拦截器 ========================
service.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    const token = localStorage.getItem(TOKEN_KEY);
    if (token) {
      // plus-ui 规范: Bearer <token>；后端 Sa-Token 配置 token-prefix: Bearer
      config.headers.Authorization = token.startsWith('Bearer ') ? token : `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// ======================== 响应拦截器 ========================
service.interceptors.response.use(
  (response: AxiosResponse) => {
    const { data } = response;

    // 二进制直接返回
    if (response.config.responseType === 'blob' || response.config.responseType === 'arraybuffer') {
      return data;
    }

    // plus-ui 标准响应：{ code, msg, data }
    if (data && data.code !== undefined) {
      if (data.code === SUCCESS_CODE) {
        return data;
      }
      if (data.code === UNAUTHORIZED) {
        // 未登录 / Token 过期 → 跳转登录页
        ElMessageBox.confirm('登录状态已过期，是否重新登录？', '提示', {
          confirmButtonText: '重新登录',
          cancelButtonText: '取消',
          type: 'warning'
        })
          .then(() => {
            localStorage.removeItem(TOKEN_KEY);
            window.location.href = '/login';
          })
          .catch(() => {});
        return Promise.reject(new Error(data.msg || '登录已过期'));
      }
      // 其他错误
      ElMessage.error(data.msg || '请求失败');
      return Promise.reject(new Error(data.msg || 'Error'));
    }

    // 没有 code 字段（如 Sa-Token 辅助接口直接返回 data）
    return data;
  },
  (error) => {
    const status = error.response?.status;
    if (status === 401) {
      ElMessageBox.confirm('登录状态已过期', '提示', { type: 'warning' })
        .then(() => window.location.href = '/login')
        .catch(() => {});
    } else if (status === 403) {
      ElMessage.error('无权限访问（403 Forbidden）');
    } else {
      ElMessage.error(error.message || '网络异常');
    }
    return Promise.reject(error);
  }
);

export default service;

// ======================== 便捷方法 ========================
export const get = (url: string, params?: any) => service({ url, method: 'get', params });
export const post = (url: string, data?: any) => service({ url, method: 'post', data });
