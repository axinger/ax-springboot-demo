/**
 * 登录 API（完全对齐 plus-ui 的 api/login.ts 报文格式）
 *
 * plus-ui 期望：
 *   POST /auth/login {username, password, clientId, grantType: 'password'}
 *   → { code: 200, data: { accessToken, refreshToken, expires } }
 *
 * plus-ui PlusAuthorization clientId
 */
import request from '@/utils/request';
import type { LoginData, LoginResult } from './types';

const CLIENT_ID = 'sa-token-demo'; // 与 plus-ui 中的 clientId 对应

/** 登录 */
export function login(data: LoginData): Promise<LoginResult> {
  const params = {
    ...data,
    clientId: data.clientId || CLIENT_ID,
    grantType: data.grantType || 'password'
  };
  return request({
    url: '/auth/login',
    headers: {
      isToken: false,         // 不需要 Token（登录前没有 Token）
      isEncrypt: false,       // 不加密（简化）
      repeatSubmit: false     // 允许重复提交
    },
    method: 'post',
    data: params
  });
}

/** 注销 */
export function logout(): Promise<any> {
  return request({
    url: '/auth/logout',
    method: 'post'
  });
}

/** 获取用户信息（plus-ui GET /system/user/getInfo） */
export function getUserInfo(): Promise<any> {
  return request({
    url: '/system/user/getInfo',
    method: 'get'
  });
}
