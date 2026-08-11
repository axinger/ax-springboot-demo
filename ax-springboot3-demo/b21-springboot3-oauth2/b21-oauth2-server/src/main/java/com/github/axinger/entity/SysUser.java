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
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户实体类 — 同时作为 Spring Security 的 UserDetails
 *
 * <p>本类实现 {@link org.springframework.security.core.userdetails.UserDetails} 接口，
 * 因此可以直接被 Spring Security 用于认证和授权。
 *
 * <h3>RBAC 权限模型（与 a3001-sa-token-demo 统一）</h3>
 * <pre>
 * 用户 (SysUser)
 *   ↓ 多对多 (sys_user_role)
 * 角色 (SysRole) — 如 SUPER_ADMIN, GOODS_ADMIN
 *   ↓ 多对多 (sys_role_menu)
 * 菜单/权限 (SysMenu) — perms 字段存储权限码如 goods:get, orders:report
 *
 * 用户最终权限 = 所有角色绑定的菜单的 perms 合集 + 角色编码本身
 * </pre>
 *
 * <h3>权限加载逻辑</h3>
 * {@link #getAuthorities()} 返回两类 GrantedAuthority：
 * <ul>
 *   <li><b>角色编码</b>（role_key）：如 SUPER_ADMIN、GOODS_ADMIN，用于 hasRole/hasAnyRole 判断</li>
 *   <li><b>权限码</b>（perms）：如 goods:get、orders:report，用于 hasAuthority/hasAnyAuthority 判断</li>
 * </ul>
 */
@Data
@TableName("sys_user")
public class SysUser implements UserDetails {

    /** 用户ID */
    @TableId(value = "user_id", type = IdType.AUTO)
    private Long userId;

    /** 部门ID */
    private Long deptId;

    /** 用户账号（登录名） */
    @TableField("user_name")
    private String userName;

    /** 用户昵称 */
    @TableField("nick_name")
    private String nickName;

    /** 邮箱 */
    private String email;

    /** 手机号码 */
    @TableField("phone_number")
    private String phoneNumber;

    /** 性别（0男 1女 2未知） */
    private String gender;

    /** 密码（BCrypt加密） */
    private String password;

    /** 账号状态（0正常 1停用） */
    private String status;

    /** 删除标志（0存在 2删除） */
    @TableField("del_flag")
    private String delFlag;

    /** 最后登录IP */
    @TableField("login_ip")
    private String loginIp;

    /** 最后登录时间 */
    private LocalDateTime loginDate;

    /** 备注 */
    private String remark;

    /** 角色列表（非数据库字段，查询时按需填充） */
    @TableField(exist = false)
    private List<SysRole> roles;

    /**
     * 获取用户权限列表
     *
     * <p>将角色编码（role_key）和权限码（perms）统一作为 GrantedAuthority 返回。
     * 角色编码用于角色级校验（hasRole），权限码用于细粒度接口级校验（hasAuthority）。
     *
     * @return 角色编码 + 权限码的合集
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        List<GrantedAuthority> authorities = new ArrayList<>();

        if (roles != null && !roles.isEmpty()) {
            // 1. 角色编码作为 GrantedAuthority（如 SUPER_ADMIN, GOODS_ADMIN）
            authorities.addAll(roles.stream()
                    .filter(r -> r.getRoleKey() != null)
                    .map(r -> new SimpleGrantedAuthority(r.getRoleKey()))
                    .collect(Collectors.toList()));

            // 2. 权限码（perms）作为 GrantedAuthority（如 goods:get, orders:report）
            authorities.addAll(roles.stream()
                    .filter(r -> r.getMenus() != null)
                    .flatMap(r -> r.getMenus().stream())
                    .filter(m -> m.getPerms() != null && !m.getPerms().isEmpty())
                    .map(m -> new SimpleGrantedAuthority(m.getPerms()))
                    .distinct()
                    .collect(Collectors.toList()));
        }

        return authorities;
    }

    /**
     * 用户名（Spring Security 身份标识）
     * <p>使用 user_name 字段作为登录名
     */
    @Override
    public String getUsername() {
        return userName;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    /**
     * 账户是否启用
     * <p>status = '0' 表示正常，'1' 表示停用
     */
    @Override
    public boolean isEnabled() {
        return "0".equals(status);
    }
}
