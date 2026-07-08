/**
 * 登录/用户信息类型（对齐 plus-ui 的 api/types）
 */

/** 登录请求体 */
export interface LoginData {
  username: string;
  password: string;
  clientId?: string;
  grantType?: string;
}

/** 登录响应 */
export interface LoginResult {
  code: number;
  msg?: string;
  data: {
    accessToken: string;
    refreshToken?: string;
    expires?: number;
  };
}

/** 用户信息响应 */
export interface UserInfo {
  code: number;
  msg?: string;
  data: {
    roles: string[];
    permissions: string[];
    user?: {
      userId?: number | string;
      userName?: string;
      nickName?: string;
    };
  };
}
