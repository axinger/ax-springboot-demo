package com.github.axinger.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 用户-角色关联表 sys_user_role（参考 RuoYi-Vue-Plus）
 * 多对多：一个用户可以有多个角色，一个角色可以分配给多个用户
 *
 * @author axinger
 */
@Data
@TableName("sys_user_role")
public class SysUserRole {

    /** 用户ID */
    @TableId(type = IdType.INPUT)
    private Long userId;

    /** 角色ID */
    private Long roleId;
}
