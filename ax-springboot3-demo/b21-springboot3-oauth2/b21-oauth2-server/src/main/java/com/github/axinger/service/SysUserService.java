package com.github.axinger.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.github.axinger.entity.SysUser;

import java.util.List;

/**
 * 用户服务接口
 *
 * <p>提供用户查询（含角色及权限码）功能。
 */
public interface SysUserService extends IService<SysUser> {

    /**
     * 根据用户名查询用户（含角色及角色下的菜单权限）
     *
     * @param username 用户名
     * @return 用户对象，roles 中包含 menus
     */
    SysUser findByUsername(String username);

    /**
     * 创建新用户
     */
    boolean createUser(SysUser user);

    /**
     * 为用户分配角色
     */
    boolean assignRoles(Long userId, List<Long> roleIds);
}
