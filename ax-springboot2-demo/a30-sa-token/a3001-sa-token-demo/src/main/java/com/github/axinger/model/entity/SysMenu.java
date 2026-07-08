package com.github.axinger.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 菜单权限表 sys_menu（参考 RuoYi-Vue-Plus）
 * 权限码(perms)挂在菜单/按钮上，角色通过绑定菜单来间接获取权限码
 * 表类型：M=目录  C=菜单（页面）  F=按钮（接口操作）
 *
 * @author axinger
 */
@Data
@TableName("sys_menu")
public class SysMenu {

    /** 菜单ID */
    @TableId(value = "menu_id", type = IdType.AUTO)
    private Long menuId;

    /** 父菜单ID */
    private Long parentId;

    /** 菜单名称 */
    private String menuName;

    /** 路由地址（如 /goods/get） */
    private String path;

    /** 组件路径（前端用，本项目可空） */
    private String component;

    /** 权限标识（如 goods:list、goods:report） */
    private String perms;

    /** 菜单类型（M目录 C菜单 F按钮） */
    private String menuType;

    /** 显示状态（0显示 1隐藏） */
    private String visible;

    /** 菜单状态（0正常 1停用） */
    private String status;

    /** 删除标志 */
    @TableLogic
    private String delFlag;

    /** 备注 */
    private String remark;

    /** 显示顺序 */
    private Integer orderNum;

    /** 子菜单列表（非数据库字段，用于构建树） */
    @TableField(exist = false)
    private List<SysMenu> children = new ArrayList<>();
}
