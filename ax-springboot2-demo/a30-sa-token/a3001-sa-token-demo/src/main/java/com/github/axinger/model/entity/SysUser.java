package com.github.axinger.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户表 sys_user（参考 RuoYi-Vue-Plus）
 * 用户不直接关联权限码，只关联角色（通过 sys_user_role）
 *
 * @author axinger
 */
@Data
@TableName("sys_user")
public class SysUser {

    /** 用户ID */
    @TableId(value = "user_id", type = IdType.AUTO)
    private Long userId;

    /** 部门ID（对应原 yml 的 org.id） */
    private Long deptId;

    /** 用户账号（登录名） */
    private String userName;

    /** 用户昵称 */
    private String nickName;

    /** 用户邮箱 */
    private String email;

    /** 手机号码 */
    private String phoneNumber;

    /** 用户性别（0男 1女 2未知） */
    private String gender;

    /** 密码 */
    private String password;

    /** 账号状态（0正常 1停用） */
    private String status;

    /** 删除标志（0代表存在 2代表删除） */
    @TableLogic
    private String delFlag;

    /** 最后登录IP */
    private String loginIp;

    /** 最后登录时间 */
    private LocalDateTime loginDate;

    /** 备注 */
    private String remark;

    /** 部门名称（非表字段，查询时 join 带出） */
    @TableField(exist = false)
    private String deptName;
}
