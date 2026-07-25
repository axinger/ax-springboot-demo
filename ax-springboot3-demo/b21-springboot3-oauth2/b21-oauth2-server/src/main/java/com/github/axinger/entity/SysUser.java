package com.github.axinger.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户实体类 — 同时作为 Spring Security 的 UserDetails
 *
 * <p>本类实现 {@link org.springframework.security.core.userdetails.UserDetails} 接口，
 * 因此可以直接被 Spring Security 用于认证和授权。这是 Spring Security 推荐的"领域对象适配"模式。
 *
 * <h3>UserDetails 接口要求实现的方法</h3>
 * <ul>
 *   <li>{@link #getAuthorities()} — 返回用户拥有的权限/角色集合</li>
 *   <li>{@link #getPassword()} — 返回加密后的密码（用于认证比对）</li>
 *   <li>{@link #getUsername()} — 返回用户名（用于身份标识）</li>
 *   <li>{@link #isAccountNonExpired()} — 账户是否未过期</li>
 *   <li>{@link #isAccountNonLocked()} — 账户是否未锁定</li>
 *   <li>{@link #isCredentialsNonExpired()} — 凭证是否未过期</li>
 *   <li>{@link #isEnabled()} — 账户是否启用</li>
 * </ul>
 *
 * <h3>RBAC 权限模型</h3>
 * <pre>
 * 用户 (SysUser)
 *   ↓ 多对多 (sys_user_role)
 * 角色 (SysRole) — 如 ROLE_ADMIN, ROLE_USER
 *   ↓ 多对多 (sys_role_permission)
 * 权限 (SysPermission) — 如 message:read, message:write
 *
 * 注意：Spring Security 内部使用 GrantedAuthority 表示权限，
 * 角色通常以 "ROLE_" 前缀存储，在 hasRole() 方法中自动补全前缀。
 * </pre>
 */
@Data
@TableName("sys_user")
public class SysUser implements UserDetails {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("username")
    private String username;

    @TableField("password")
    private String password;

    @TableField("email")
    private String email;

    @TableField("phone")
    private String phone;

    @TableField("real_name")
    private String realName;

    @TableField("avatar")
    private String avatar;

    @TableField("enabled")
    private Integer enabled;

    @TableField("account_non_expired")
    private Integer accountNonExpired;

    @TableField("account_non_locked")
    private Integer accountNonLocked;

    @TableField("credentials_non_expired")
    private Integer credentialsNonExpired;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;

    @TableField("deleted")
    private Integer deleted;

    /**
     * 用户角色列表，非数据库字段
     */
    @TableField(exist = false)
    private List<SysRole> roles;

    /**
     * 获取用户权限列表
     * 将角色编码转换为 Spring Security 的 GrantedAuthority
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        if (roles == null || roles.isEmpty()) {
            return List.of();
        }
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority(role.getRoleCode()))
                .collect(Collectors.toList());
    }

    @Override
    public boolean isAccountNonExpired() {
        return accountNonExpired != null && accountNonExpired == 1;
    }

    @Override
    public boolean isAccountNonLocked() {
        return accountNonLocked != null && accountNonLocked == 1;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return credentialsNonExpired != null && credentialsNonExpired == 1;
    }

    @Override
    public boolean isEnabled() {
        return enabled != null && enabled == 1;
    }
}
