package com.github.axinger.model.dto;

import com.github.axinger.model.entity.SysUser;
import lombok.Data;

import java.util.List;

/**
 * 用户管理请求 DTO
 */
@Data
public class SysUserDTO {

    /** 用户信息 */
    private SysUser user;

    /** 关联角色 ID 列表 */
    private List<Long> roleIds;
}
