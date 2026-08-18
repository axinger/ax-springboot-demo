package com.github.axinger.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.axinger.entity.SysRole;
import com.github.axinger.entity.SysUser;
import com.github.axinger.entity.SysUserRole;
import com.github.axinger.mapper.SysRoleMapper;
import com.github.axinger.mapper.SysUserMapper;
import com.github.axinger.mapper.SysUserRoleMapper;
import com.github.axinger.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 用户服务实现类
 *
 * <p>查询用户时自动加载角色及角色下的菜单权限，
 * 确保 {@link SysUser#getAuthorities()} 能返回完整的权限信息。
 */
@Service
@RequiredArgsConstructor
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements SysUserService {

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final PasswordEncoder passwordEncoder;

    /**
     * 根据用户名查询用户（含角色及角色下的菜单权限）
     *
     * <p>查询链路：
     * <pre>
     *   user_name → SysUser
     *   → sys_user_role → SysRole（角色列表）
     *   → sys_role_menu → SysMenu（每个角色的菜单/权限码）
     * </pre>
     */
    @Override
    public SysUser findByUsername(String username) {
        SysUser user = sysUserMapper.selectByUsername(username);
        if (user != null) {
            List<SysRole> roles = sysUserMapper.selectRolesByUserId(user.getUserId());
            // 为每个角色加载关联的菜单（权限码）
            if (roles != null) {
                for (SysRole role : roles) {
                    role.setMenus(sysRoleMapper.selectMenusByRoleId(role.getRoleId()));
                }
            }
            user.setRoles(roles);
        }
        return user;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createUser(SysUser user) {
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setStatus("0");
        return save(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean assignRoles(Long userId, List<Long> roleIds) {
        // 先删除原有角色关联
        sysUserRoleMapper.delete(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId)
        );
        // 添加新角色关联
        for (Long roleId : roleIds) {
            SysUserRole userRole = new SysUserRole();
            userRole.setUserId(userId);
            userRole.setRoleId(roleId);
            sysUserRoleMapper.insert(userRole);
        }
        return true;
    }
}
