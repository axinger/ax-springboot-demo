package com.github.axinger.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.List;

/**
 * 角色表 sys_role（参考 RuoYi-Vue-Plus）
 * 角色 = 一组权限的集合，是"用户"和"权限码"之间的桥梁
 *
 * @author axinger
 */
@Data
@TableName("sys_role")
public class SysRole {

    /** 角色ID */
    @TableId(value = "role_id", type = IdType.AUTO)
    private Long roleId;

    /** 角色名称（如 商品管理员） */
    private String roleName;

    /** 角色权限字符串（如 GOODS_ADMIN、SUPER_ADMIN） */
    private String roleKey;

    /** 显示顺序 */
    private Integer roleSort;

    /** 数据范围（1全部 2自定义 3本部门 4本部门及以下 5仅本人） */
    private String dataScope;

    /** 角色状态（0正常 1停用） */
    private String status;

    /** 删除标志（0存在 2删除） */
    @TableLogic
    private String delFlag;

    /** 备注 */
    private String remark;

    /** 角色关联的菜单 ID 列表（非数据库字段，查询时按需填充） */
    @TableField(exist = false)
    private List<Long> menuIds;
}
