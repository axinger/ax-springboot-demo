package com.github.axinger.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.axinger.mapper.SysRoleMapper;
import com.github.axinger.mapper.SysRoleMenuMapper;
import com.github.axinger.model.entity.SysRole;
import com.github.axinger.model.entity.SysRoleMenu;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 角色管理 Service（参考 RuoYi-Vue-Plus）
 *
 * <p>角色 = 一组权限的集合，是"用户"和"权限码"之间的桥梁。
 * 本类实现角色的 CRUD 及角色-菜单关联维护。
 *
 * @author axinger
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RoleService {

    private final SysRoleMapper sysRoleMapper;
    private final SysRoleMenuMapper sysRoleMenuMapper;

    /** 不允许删除的超管角色 ID 列表 */
    private static final Set<Long> SUPER_ADMIN_ROLE_IDS = Set.of(1L, 2L);

    // ======================== 查询 ========================

    /**
     * 分页查询角色列表
     */
    public Page<SysRole> list(SysRole role, int pageNum, int pageSize) {
        Page<SysRole> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();

        // 按角色名模糊查询
        if (role != null && StringUtils.hasText(role.getRoleName())) {
            wrapper.like(SysRole::getRoleName, role.getRoleName());
        }
        if (role != null && StringUtils.hasText(role.getStatus())) {
            wrapper.eq(SysRole::getStatus, role.getStatus());
        }
        // 未逻辑删除
        wrapper.eq(SysRole::getDelFlag, "0");
        // 排序：roleSort 升序，然后 roleId 升序
        wrapper.orderByAsc(SysRole::getRoleSort).orderByAsc(SysRole::getRoleId);

        return sysRoleMapper.selectPage(page, wrapper);
    }

    /**
     * 根据 ID 查角色（包含菜单 ID 列表）
     */
    public SysRole dtoById(Long roleId) {
        SysRole role = sysRoleMapper.selectById(roleId);
        if (role == null) {
            return null;
        }
        // 加载角色关联的菜单 ID 列表
        List<Long> menuIds = sysRoleMenuMapper.selectList(
                new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, roleId)
        ).stream().map(SysRoleMenu::getMenuId).collect(Collectors.toList());
        role.setMenuIds(menuIds);
        return role;
    }

    /**
     * 返回所有角色列表（用于下拉选择）
     */
    public List<SysRole> listAll() {
        return sysRoleMapper.selectList(
                new LambdaQueryWrapper<SysRole>()
                        .eq(SysRole::getDelFlag, "0")
                        .orderByAsc(SysRole::getRoleSort)
                        .orderByAsc(SysRole::getRoleId)
        );
    }

    // ======================== 增 ========================

    /**
     * 创建角色（关联菜单/权限）
     *
     * @param role    角色信息
     * @param menuIds 关联的菜单 ID 列表（可为 null 或空）
     */
    @Transactional(rollbackFor = Exception.class)
    public void add(SysRole role, List<Long> menuIds) {
        // 校验 roleKey 唯一性
        long count = sysRoleMapper.selectCount(
                new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleKey, role.getRoleKey())
        );
        if (count > 0) {
            throw new RuntimeException("角色权限字符串已存在: " + role.getRoleKey());
        }
        // 插入角色
        role.setDelFlag("0");
        sysRoleMapper.insert(role);
        // 关联菜单
        if (menuIds != null && !menuIds.isEmpty()) {
            insertRoleMenu(role.getRoleId(), menuIds);
        }
    }

    // ======================== 改 ========================

    /**
     * 更新角色信息（不允许改超管角色，重新关联菜单）
     */
    @Transactional(rollbackFor = Exception.class)
    public void update(SysRole role, List<Long> menuIds) {
        Long roleId = role.getRoleId();
        if (roleId == null) {
            throw new RuntimeException("角色ID不能为空");
        }
        // 不允许修改超管角色
        if (SUPER_ADMIN_ROLE_IDS.contains(roleId)) {
            throw new RuntimeException("不允许修改超管角色");
        }
        // 校验 roleKey 唯一性（排除自身）
        long count = sysRoleMapper.selectCount(
                new LambdaQueryWrapper<SysRole>()
                        .eq(SysRole::getRoleKey, role.getRoleKey())
                        .ne(SysRole::getRoleId, roleId)
        );
        if (count > 0) {
            throw new RuntimeException("角色权限字符串已存在: " + role.getRoleKey());
        }
        // 更新角色
        sysRoleMapper.updateById(role);
        // 重新关联菜单：先删后插
        sysRoleMenuMapper.delete(
                new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, roleId)
        );
        if (menuIds != null && !menuIds.isEmpty()) {
            insertRoleMenu(roleId, menuIds);
        }
    }

    // ======================== 删 ========================

    /**
     * 批量删除（不允许删除超管角色）
     * 超管角色 ID: 1=SUPER_ADMIN, 2=ROOT
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteByIds(List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            throw new RuntimeException("角色ID列表不能为空");
        }
        // 检查是否包含超管角色
        List<Long> illegalIds = roleIds.stream()
                .filter(SUPER_ADMIN_ROLE_IDS::contains)
                .collect(Collectors.toList());
        if (!illegalIds.isEmpty()) {
            throw new RuntimeException("不允许删除超管角色，ID: " + illegalIds);
        }
        // 删除角色
        sysRoleMapper.deleteBatchIds(roleIds);
        // 删除角色-菜单关联
        sysRoleMenuMapper.delete(
                new LambdaQueryWrapper<SysRoleMenu>().in(SysRoleMenu::getRoleId, roleIds)
        );
    }

    // ======================== 内部方法 ========================

    /**
     * 批量插入角色-菜单关联
     */
    private void insertRoleMenu(Long roleId, List<Long> menuIds) {
        for (Long menuId : menuIds) {
            SysRoleMenu rm = new SysRoleMenu();
            rm.setRoleId(roleId);
            rm.setMenuId(menuId);
            sysRoleMenuMapper.insert(rm);
        }
    }
}
