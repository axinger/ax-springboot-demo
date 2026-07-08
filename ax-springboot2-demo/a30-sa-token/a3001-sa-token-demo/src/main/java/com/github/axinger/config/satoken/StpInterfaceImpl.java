package com.github.axinger.config.satoken;

import cn.dev33.satoken.stp.StpInterface;
import cn.hutool.core.convert.Convert;
import com.github.axinger.service.impl.UserDetailsServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Sa-Token 自定义权限加载接口（从 MySQL 读取用户角色和权限码）
 *
 * <p>查询链路：
 * <pre>
 *   loginId → SysUser → SysUserRole → SysRole (role_key)
 *                               → SysRoleMenu → SysMenu (perms)
 * </pre>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StpInterfaceImpl implements StpInterface {

    private final UserDetailsServiceImpl userDetailsService;

    /**
     * 返回账号所拥有的角色标识集合（如 [GOODS_ADMIN, ORDER_VIEWER]）
     */
    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        return userDetailsService.getRoleKeys(Convert.toLong(loginId));
    }

    /**
     * 返回账号所拥有的权限码集合（如 [goods:list, goods:report]）
     */
    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        return userDetailsService.getPermissions(Convert.toLong(loginId));
    }
}
