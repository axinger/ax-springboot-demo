package com.github.axinger.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 菜单权限表 sys_menu
 *
 * <p>权限码(perms)挂在菜单/按钮上，角色通过绑定菜单来间接获取权限码。
 * 表类型：M=目录  C=菜单（页面）  F=按钮（接口操作）
 *
 * <h3>受控接口注册示例</h3>
 * <pre>
 *   path: /goods/get    perms: goods:get    → 需要 goods:get 权限码
 *   path: /orders/add   perms: orders:add   → 需要 orders:add 权限码
 *   path: /test/test1   perms: NULL          → 仅登录即可访问
 * </pre>
 */
@Data
@TableName("sys_menu")
public class SysMenu {

    /** 菜单ID */
    @TableId(value = "menu_id", type = IdType.AUTO)
    private Long menuId;

    /** 父菜单ID */
    @TableField("parent_id")
    private Long parentId;

    /** 菜单名称 */
    @TableField("menu_name")
    private String menuName;

    /** 路由地址（如 /goods/get） */
    private String path;

    /** 组件路径（前端用） */
    private String component;

    /** 权限标识（如 goods:list、goods:report） */
    private String perms;

    /** 菜单类型（M目录 C菜单 F按钮） */
    @TableField("menu_type")
    private String menuType;

    /** 显示状态（0显示 1隐藏） */
    private String visible;

    /** 菜单状态（0正常 1停用） */
    private String status;

    /** 删除标志 */
    @TableField("del_flag")
    private String delFlag;

    /** 显示顺序 */
    @TableField("order_num")
    private Integer orderNum;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    @TableField("create_time")
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField("update_time")
    private LocalDateTime updateTime;
}
