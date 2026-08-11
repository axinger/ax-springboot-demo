package com.github.axinger.service;

import com.github.axinger.entity.SysUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.stream.Collectors;

/**
 * 自定义用户详情服务（UserDetailsService）
 *
 * <p>Spring Security 认证的核心接口，负责根据用户名加载用户信息。
 * 从数据库加载用户及其角色和权限码，替代了 Spring Security 默认的内存用户存储。
 *
 * <h3>认证流程中的位置</h3>
 * <pre>
 * 用户提交用户名密码
 *     → DaoAuthenticationProvider 调用 loadUserByUsername()
 *     → 从数据库查询用户 + 角色 + 菜单权限
 *     → 返回 UserDetails（包含角色编码和权限码）
 *     → PasswordEncoder 比对密码
 *     → 认证成功，创建 SecurityContext
 * </pre>
 *
 * <h3>权限构成</h3>
 * 返回的 UserDetails 包含两类权限：
 * <ul>
 *   <li><b>角色编码</b>（role_key）：如 SUPER_ADMIN、GOODS_ADMIN</li>
 *   <li><b>权限码</b>（perms）：如 goods:get、orders:report</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final SysUserService sysUserService;

    /**
     * 根据用户名加载用户详情
     *
     * <p>Spring Security 在表单登录认证过程中调用此方法。
     * 返回的 UserDetails 包含密码（用于比对）和权限列表（用于授权判断）。
     *
     * @param username 用户名
     * @return 用户详情
     * @throws UsernameNotFoundException 用户不存在时抛出
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = sysUserService.findByUsername(username);
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在: " + username);
        }
        // 包装为 Spring Security 内置的 User 对象（已在反序列化白名单中）
        // 避免 Spring Security 6 反序列化 SysUser 时抛出 IllegalArgumentException
        return User.builder()
                .username(user.getUsername())
                .password(user.getPassword())
                .authorities(user.getAuthorities() != null
                        ? user.getAuthorities().stream()
                            .map(a -> new SimpleGrantedAuthority(a.getAuthority()))
                            .collect(Collectors.toList())
                        : java.util.List.of())
                .disabled(!user.isEnabled())
                .build();
    }
}
