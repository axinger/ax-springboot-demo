package com.github.axinger.service.impl;

import com.axing.common.response.dto.Result;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.axinger.mapper.SysUserMapper;
import com.github.axinger.mapper.SysUserRoleMapper;
import com.github.axinger.model.dto.SysUserDTO;
import com.github.axinger.model.entity.SysUser;
import com.github.axinger.model.entity.SysUserRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 用户管理 Service（CRUD）
 */
@Slf4j
@Service
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class UserService {

    private static final String DEFAULT_PASSWORD = "123456";
    private static final Long SUPER_ADMIN_ID = 1L;

    private final SysUserMapper sysUserMapper;
    private final SysUserRoleMapper sysUserRoleMapper;

    /**
     * 分页查询用户列表
     *
     * @param user     查询条件（支持 userName、status 等）
     * @param pageNum  页码
     * @param pageSize 每页大小
     * @return 分页数据（包含 roles 信息）
     */
    public IPage<Map<String, Object>> list(SysUser user, Integer pageNum, Integer pageSize) {
        Page<SysUser> page = new Page<>(pageNum == null ? 1 : pageNum, pageSize == null ? 10 : pageSize);

        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (user != null) {
            if (StringUtils.hasText(user.getUserName())) {
                wrapper.like(SysUser::getUserName, user.getUserName());
            }
            if (StringUtils.hasText(user.getStatus())) {
                wrapper.eq(SysUser::getStatus, user.getStatus());
            }
            if (user.getDeptId() != null) {
                wrapper.eq(SysUser::getDeptId, user.getDeptId());
            }
        }
        wrapper.orderByAsc(SysUser::getUserId);

        IPage<SysUser> userPage = sysUserMapper.selectPage(page, wrapper);

        // 转换为 Map 列表，附带角色 ID 列表
        List<Map<String, Object>> records = userPage.getRecords().stream().map(u -> {
            Map<String, Object> map = new HashMap<>();
            map.put("userId", u.getUserId());
            map.put("userName", u.getUserName());
            map.put("nickName", u.getNickName());
            map.put("deptId", u.getDeptId());
            map.put("email", u.getEmail());
            map.put("phoneNumber", u.getPhoneNumber());
            map.put("gender", u.getGender());
            map.put("status", u.getStatus());
            map.put("remark", u.getRemark());
            map.put("loginIp", u.getLoginIp());
            map.put("loginDate", u.getLoginDate());

            List<Long> roles = getRoleIds(u.getUserId());
            map.put("roles", roles);
            return map;
        }).collect(Collectors.toList());

        Page<Map<String, Object>> resultPage = new Page<>(userPage.getCurrent(), userPage.getSize(), userPage.getTotal());
        resultPage.setRecords(records);
        return resultPage;
    }

    /**
     * 根据 ID 查询用户详情（含角色 ID 列表）
     */
    public Map<String, Object> getById(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            return null;
        }
        Map<String, Object> map = new HashMap<>();
        map.put("userId", user.getUserId());
        map.put("userName", user.getUserName());
        map.put("nickName", user.getNickName());
        map.put("deptId", user.getDeptId());
        map.put("email", user.getEmail());
        map.put("phoneNumber", user.getPhoneNumber());
        map.put("gender", user.getGender());
        map.put("status", user.getStatus());
        map.put("remark", user.getRemark());
        map.put("loginIp", user.getLoginIp());
        map.put("loginDate", user.getLoginDate());

        map.put("roles", getRoleIds(userId));
        return map;
    }

    /**
     * 新增用户
     */
    @Transactional(rollbackFor = Exception.class)
    public void add(SysUser user, List<Long> roleIds) {
        // 校验用户名唯一
        Long count = sysUserMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUserName, user.getUserName())
        );
        if (count != null && count > 0) {
            throw new RuntimeException("用户名 [" + user.getUserName() + "] 已存在");
        }
        // 默认状态
        if (!StringUtils.hasText(user.getStatus())) {
            user.setStatus("0");
        }
        // 默认密码
        user.setPassword(DEFAULT_PASSWORD);

        sysUserMapper.insert(user);

        // 关联角色
        if (roleIds != null && !roleIds.isEmpty()) {
            batchInsertUserRoles(user.getUserId(), roleIds);
        }
    }

    /**
     * 更新用户（不改密码）
     */
    @Transactional(rollbackFor = Exception.class)
    public void update(SysUser user, List<Long> roleIds) {
        if (user.getUserId() == null) {
            throw new RuntimeException("用户ID不能为空");
        }
        // 校验用户名唯一（排除自身）
        Long count = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUserName, user.getUserName())
                .ne(SysUser::getUserId, user.getUserId())
        );
        if (count != null && count > 0) {
            throw new RuntimeException("用户名 [" + user.getUserName() + "] 已存在");
        }

        // 不修改密码
        user.setPassword(null);
        sysUserMapper.updateById(user);

        // 重新关联角色：先删后插
        sysUserRoleMapper.delete(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, user.getUserId())
        );
        if (roleIds != null && !roleIds.isEmpty()) {
            batchInsertUserRoles(user.getUserId(), roleIds);
        }
    }

    /**
     * 批量删除用户（不允许删除超管 userId=1）
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteByIds(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            throw new RuntimeException("待删除用户ID列表不能为空");
        }
        if (userIds.contains(SUPER_ADMIN_ID)) {
            throw new RuntimeException("系统超管理员（userId=1）不允许删除");
        }
        sysUserMapper.deleteBatchIds(userIds);
        // 清理关联表
        sysUserRoleMapper.delete(
                new LambdaQueryWrapper<SysUserRole>().in(SysUserRole::getUserId, userIds)
        );
    }

    /**
     * 重置密码
     */
    public void resetPassword(Long userId, String newPassword) {
        if (userId == null) {
            throw new RuntimeException("用户ID不能为空");
        }
        if (!StringUtils.hasText(newPassword)) {
            throw new RuntimeException("新密码不能为空");
        }
        SysUser user = new SysUser();
        user.setUserId(userId);
        user.setPassword(newPassword);
        sysUserMapper.updateById(user);
    }

    /**
     * 修改用户状态（0正常/1停用）
     */
    public void changeStatus(Long userId, String status) {
        if (userId == null) {
            throw new RuntimeException("用户ID不能为空");
        }
        if (!StringUtils.hasText(status)) {
            throw new RuntimeException("状态值不能为空");
        }
        if (!"0".equals(status) && !"1".equals(status)) {
            throw new RuntimeException("状态值无效，仅支持 0（正常）或 1（停用）");
        }
        SysUser user = new SysUser();
        user.setUserId(userId);
        user.setStatus(status);
        sysUserMapper.updateById(user);
    }

    /**
     * 根据用户ID查询角色ID列表
     */
    public List<Long> getRoleIds(Long userId) {
        return sysUserRoleMapper.selectList(
                        new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId)
                ).stream()
                .map(SysUserRole::getRoleId)
                .collect(Collectors.toList());
    }

    /**
     * 批量插入用户-角色关联
     */
    private void batchInsertUserRoles(Long userId, List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        for (Long roleId : roleIds) {
            SysUserRole ur = new SysUserRole();
            ur.setUserId(userId);
            ur.setRoleId(roleId);
            sysUserRoleMapper.insert(ur);
        }
    }
}
