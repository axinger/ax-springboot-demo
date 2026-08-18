package com.github.axinger.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.github.axinger.entity.SysRole;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 角色 Mapper 接口
 *
 * <p>提供角色查询及关联菜单查询。
 */
public interface SysRoleMapper extends BaseMapper<SysRole> {

    /**
     * 查询角色关联的菜单列表
     *
     * @param roleId 角色ID
     * @return 菜单列表
     */
    @Select("SELECT m.* FROM sys_menu m " +
            "INNER JOIN sys_role_menu rm ON m.menu_id = rm.menu_id " +
            "WHERE rm.role_id = #{roleId} AND m.del_flag = '0' AND m.status = '0'")
    List<com.github.axinger.entity.SysMenu> selectMenusByRoleId(@Param("roleId") Long roleId);
}
