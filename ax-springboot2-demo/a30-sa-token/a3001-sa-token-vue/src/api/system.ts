/**
 * 系统管理 API（用户 / 角色 / 菜单）
 * 对齐 plus-ui 的 api/system 模块
 */
import request from '@/utils/request';

const get = (url: string, params?: any) => request({ url, method: 'get', params });
const post = (url: string, data?: any) => request({ url, method: 'post', data });
const put = (url: string, data?: any) => request({ url, method: 'put', data });
const del = (url: string) => request({ url, method: 'delete' });

// ======================== 用户管理 ========================
export const listUser = (params: any) => get('/system/user/list', params);
export const getUser = (userId: number) => get(`/system/user/${userId}`);
export const addUser = (data: any) => post('/system/user', data);
export const updateUser = (data: any) => put('/system/user', data);
export const deleteUser = (userIds: (number | string)[]) => del(`/system/user/${userIds.join(',')}`);
export const resetUserPwd = (data: { userId: number | string; password: string }) => put('/system/user/resetPwd', data);
export const changeUserStatus = (data: { userId: number | string; status: string }) => put('/system/user/changeStatus', data);

// ======================== 角色管理 ========================
export const listRole = (params: any) => get('/system/role/list', params);
export const getRole = (roleId: number) => get(`/system/role/${roleId}`);
export const addRole = (data: any) => post('/system/role', data);
export const updateRole = (data: any) => put('/system/role', data);
export const deleteRole = (roleIds: number[]) => del(`/system/role/${roleIds.join(',')}`);
export const roleOptionSelect = () => get('/system/role/optionselect');

// ======================== 菜单管理 ========================
export const listMenu = (params: any) => get('/system/menu/list', params);
export const getMenu = (menuId: number) => get(`/system/menu/${menuId}`);
export const addMenu = (data: any) => post('/system/menu', data);
export const updateMenu = (data: any) => put('/system/menu', data);
export const deleteMenu = (menuId: number) => del(`/system/menu/${menuId}`);
export const treeSelect = () => get('/system/menu/treeselect');
export const roleMenuTreeselect = (roleId: number) => get(`/system/menu/roleMenuTreeselect/${roleId}`);
