package com.github.axinger.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 角色-菜单关联表 sys_role_menu（参考 RuoYi-Vue-Plus）
 * 多对多：一个角色可以绑定多个菜单（权限码），一个菜单可以被多个角色拥有
 *
 * @author axinger
 */
@Data
@TableName("sys_role_menu")
public class SysRoleMenu {

    /** 角色ID */
    @TableId(type = IdType.INPUT)
    private Long roleId;

    /** 菜单ID */
    private Long menuId;
}
