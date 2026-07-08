package com.github.axinger.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.axinger.mapper.SysMenuMapper;
import com.github.axinger.mapper.SysRoleMapper;
import com.github.axinger.mapper.SysRoleMenuMapper;
import com.github.axinger.mapper.SysUserMapper;
import com.github.axinger.mapper.SysUserRoleMapper;
import com.github.axinger.model.entity.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户权限加载服务（从 MySQL 读取）
 *
 * <p>核心查询链路（完全遵循 RuoYi RBAC 三级模型）：
 * <pre>
 *   用户 ──sys_user_role──→ 角色 ──sys_role_menu──→ 菜单  ──perms──→ 权限码
 * </pre>
 *
 * <p>一个用户最终拥有的权限码 = 它所有角色绑定的菜单的 perms 合集
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl {

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysMenuMapper sysMenuMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysRoleMenuMapper sysRoleMenuMapper;

    /**
     * 通过用户名+密码校验登录（返回用户信息，密码错/用户不存在返回 null）
     */
    public SysUser loadUserByUsername(String username, String password) {
        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUserName, username)
        );
        if (user == null) {
            throw new RuntimeException("用户不存在: " + username);
        }
        if (!password.equals(user.getPassword())) {
            throw new RuntimeException("密码错误");
        }
        if ("1".equals(user.getStatus())) {
            throw new RuntimeException("账号已停用");
        }
        return user;
    }

    /**
     * 加载用户拥有的角色标识集合（如 [GOODS_ADMIN, ORDER_VIEWER]）
     * 链路：user → sys_user_role → sys_role → role_key
     */
    public List<String> getRoleKeys(Long userId) {
        List<Long> roleIds = sysUserRoleMapper.selectList(
                        new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId)
                ).stream()
                .map(SysUserRole::getRoleId)
                .collect(Collectors.toList());

        if (roleIds.isEmpty()) {
            return Collections.emptyList();
        }

        return sysRoleMapper.selectBatchIds(roleIds).stream()
                .map(SysRole::getRoleKey)
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 加载用户拥有的权限码集合（如 [goods:list, goods:report, orders:report]）
     * 链路：user → sys_user_role → sys_role → sys_role_menu → sys_menu → perms
     */
    public List<String> getPermissions(Long userId) {
        // 1. 用户 → 角色 ID 列表
        List<Long> roleIds = sysUserRoleMapper.selectList(
                        new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId)
                ).stream()
                .map(SysUserRole::getRoleId)
                .collect(Collectors.toList());

        if (roleIds.isEmpty()) {
            return Collections.emptyList();
        }

        // 2. 角色 → 菜单 ID 列表
        List<Long> menuIds = sysRoleMenuMapper.selectList(
                        new LambdaQueryWrapper<SysRoleMenu>().in(SysRoleMenu::getRoleId, roleIds)
                ).stream()
                .map(SysRoleMenu::getMenuId)
                .distinct()
                .collect(Collectors.toList());

        if (menuIds.isEmpty()) {
            return Collections.emptyList();
        }

        // 3. 菜单 → perms 权限码（过滤空值）
        return sysMenuMapper.selectBatchIds(menuIds).stream()
                .map(SysMenu::getPerms)
                .filter(p -> p != null && !p.isEmpty())
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 判断用户是否为超管（拥有任一超管角色）
     */
    public boolean isSuperAdmin(Long userId, List<String> superAdminRoleKeys) {
        List<String> roleKeys = getRoleKeys(userId);
        return roleKeys.stream().anyMatch(superAdminRoleKeys::contains);
    }
}
