package com.github.axinger.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.github.axinger.entity.SysUser;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户 Mapper 接口
 *
 * <p>提供用户查询及关联角色查询（含角色下的菜单权限）。
 */
public interface SysUserMapper extends BaseMapper<SysUser> {

    /**
     * 根据用户名查询用户
     *
     * @param username 用户名（user_name）
     * @return 用户对象，不存在返回 null
     */
    @Select("SELECT * FROM sys_user WHERE user_name = #{username} AND del_flag = '0'")
    SysUser selectByUsername(@Param("username") String username);

    /**
     * 查询用户的角色列表
     *
     * @param userId 用户ID
     * @return 角色列表
     */
    @Select("SELECT r.* FROM sys_role r " +
            "INNER JOIN sys_user_role ur ON r.role_id = ur.role_id " +
            "WHERE ur.user_id = #{userId} AND r.del_flag = '0' AND r.status = '0'")
    List<com.github.axinger.entity.SysRole> selectRolesByUserId(@Param("userId") Long userId);
}
