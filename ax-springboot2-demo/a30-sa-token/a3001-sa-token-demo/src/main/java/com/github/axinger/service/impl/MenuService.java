package com.github.axinger.service.impl;

import com.axing.common.response.dto.Result;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.github.axinger.mapper.SysMenuMapper;
import com.github.axinger.mapper.SysRoleMenuMapper;
import com.github.axinger.model.entity.SysMenu;
import com.github.axinger.model.entity.SysRoleMenu;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 菜单管理 Service（参考 RuoYi-Vue-Plus）
 * 支持菜单/目录/按钮三级结构，菜单树，角色菜单分配
 *
 * @author axinger
 */
@Service
@RequiredArgsConstructor
public class MenuService {

    private final SysMenuMapper menuMapper;
    private final SysRoleMenuMapper roleMenuMapper;

    /**
     * 查询菜单列表（按 orderNum 排序，层级树结构返回）
     *
     * @param query 查询条件
     * @return 菜单树
     */
    public Result<List<SysMenu>> list(SysMenu query) {
        LambdaQueryWrapper<SysMenu> wrapper = new LambdaQueryWrapper<>();
        // 只查询未删除的（@TableLogic 已自动拼接，这里显式加上更保险）
        wrapper.eq(SysMenu::getDelFlag, "0");
        if (query != null) {
            if (StringUtils.hasText(query.getMenuName())) {
                wrapper.like(SysMenu::getMenuName, query.getMenuName());
            }
            if (StringUtils.hasText(query.getVisible())) {
                wrapper.eq(SysMenu::getVisible, query.getVisible());
            }
            if (StringUtils.hasText(query.getStatus())) {
                wrapper.eq(SysMenu::getStatus, query.getStatus());
            }
        }
        wrapper.orderByAsc(SysMenu::getParentId)
                .orderByAsc(SysMenu::getOrderNum);

        List<SysMenu> allMenus = menuMapper.selectList(wrapper);
        if (allMenus == null || allMenus.isEmpty()) {
            return Result.success(new ArrayList<>());
        }

        // 构建树
        List<SysMenu> tree = buildTree(allMenus, 0L);
        return Result.success(tree);
    }

    /**
     * 根据 ID 查询单个菜单
     *
     * @param menuId 菜单 ID
     * @return 菜单详情
     */
    public Result<SysMenu> getById(Long menuId) {
        if (menuId == null) {
            return Result.fail("菜单ID不能为空");
        }
        SysMenu menu = menuMapper.selectById(menuId);
        if (menu == null) {
            return Result.fail("菜单不存在");
        }
        return Result.success(menu);
    }

    /**
     * 新增菜单
     *
     * @param menu 菜单信息
     * @return 结果
     */
    public Result<?> add(SysMenu menu) {
        if (menu == null) {
            return Result.fail("菜单信息不能为空");
        }
        // 默认值
        if (menu.getParentId() == null) {
            menu.setParentId(0L);
        }
        if (menu.getOrderNum() == null) {
            menu.setOrderNum(0);
        }
        if (menu.getVisible() == null) {
            menu.setVisible("0");
        }
        if (menu.getStatus() == null) {
            menu.setStatus("0");
        }
        if (menu.getDelFlag() == null) {
            menu.setDelFlag("0");
        }
        // 校验父节点
        validateParent(menu, false);
        // 校验同父节点下菜单名称唯一
        validateMenuNameUnique(menu, false);

        int rows = menuMapper.insert(menu);
        return rows > 0 ? Result.success() : Result.fail("新增菜单失败");
    }

    /**
     * 修改菜单
     *
     * @param menu 菜单信息
     * @return 结果
     */
    public Result<?> update(SysMenu menu) {
        if (menu == null || menu.getMenuId() == null) {
            return Result.fail("菜单ID不能为空");
        }
        SysMenu old = menuMapper.selectById(menu.getMenuId());
        if (old == null) {
            return Result.fail("菜单不存在");
        }
        // 不允许将父节点设为自己
        if (Objects.equals(menu.getParentId(), menu.getMenuId())) {
            return Result.fail("父级菜单不能选择自己");
        }
        // 不允许将父节点设为当前节点的子节点
        if (menu.getParentId() != null && isChild(menu.getParentId(), menu.getMenuId())) {
            return Result.fail("不允许将父节点设为自己的子菜单");
        }
        // 校验同父节点下菜单名称唯一
        validateMenuNameUnique(menu, true);

        // 不允许通过更新改变 del_flag，使用 UpdateWrapper 显式设置更新字段
        LambdaUpdateWrapper<SysMenu> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(SysMenu::getMenuId, menu.getMenuId());
        updateWrapper.set(SysMenu::getParentId, menu.getParentId());
        updateWrapper.set(SysMenu::getMenuName, menu.getMenuName());
        updateWrapper.set(SysMenu::getPath, menu.getPath());
        updateWrapper.set(SysMenu::getComponent, menu.getComponent());
        updateWrapper.set(SysMenu::getPerms, menu.getPerms());
        updateWrapper.set(SysMenu::getMenuType, menu.getMenuType());
        updateWrapper.set(SysMenu::getVisible, menu.getVisible());
        updateWrapper.set(SysMenu::getStatus, menu.getStatus());
        updateWrapper.set(SysMenu::getRemark, menu.getRemark());
        updateWrapper.set(SysMenu::getOrderNum, menu.getOrderNum());

        int rows = menuMapper.update(null, updateWrapper);
        return rows > 0 ? Result.success() : Result.fail("修改菜单失败");
    }

    /**
     * 删除菜单
     * 规则：有子菜单不允许删除，已被角色引用不允许删除
     *
     * @param menuId 菜单 ID
     * @return 结果
     */
    public Result<?> deleteById(Long menuId) {
        if (menuId == null) {
            return Result.fail("菜单ID不能为空");
        }
        SysMenu menu = menuMapper.selectById(menuId);
        if (menu == null) {
            return Result.fail("菜单不存在");
        }
        // 检查是否存在子菜单
        LambdaQueryWrapper<SysMenu> childWrapper = new LambdaQueryWrapper<>();
        childWrapper.eq(SysMenu::getParentId, menuId)
                .eq(SysMenu::getDelFlag, "0");
        Long childCount = menuMapper.selectCount(childWrapper);
        if (childCount != null && childCount > 0) {
            return Result.fail("存在子菜单，不允许删除");
        }
        // 检查是否被角色引用
        LambdaQueryWrapper<SysRoleMenu> roleMenuWrapper = new LambdaQueryWrapper<>();
        roleMenuWrapper.eq(SysRoleMenu::getMenuId, menuId);
        Long roleMenuCount = roleMenuMapper.selectCount(roleMenuWrapper);
        if (roleMenuCount != null && roleMenuCount > 0) {
            return Result.fail("菜单已被角色引用，不允许删除");
        }
        int rows = menuMapper.deleteById(menuId);
        return rows > 0 ? Result.success() : Result.fail("删除菜单失败");
    }

    /**
     * 获取菜单下拉树 list（用于角色分配菜单界面的 el-tree）
     * 返回树形结构，前端可以直接绑定 el-tree
     *
     * @return 菜单树
     */
    public Result<List<SysMenu>> treeSelect() {
        LambdaQueryWrapper<SysMenu> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysMenu::getDelFlag, "0")
                .eq(SysMenu::getStatus, "0");
        wrapper.orderByAsc(SysMenu::getParentId)
                .orderByAsc(SysMenu::getOrderNum);

        List<SysMenu> allMenus = menuMapper.selectList(wrapper);
        if (allMenus == null || allMenus.isEmpty()) {
            return Result.success(new ArrayList<>());
        }
        List<SysMenu> tree = buildTree(allMenus, 0L);
        return Result.success(tree);
    }

    /**
     * 加载对应角色菜单列表树（用于编辑角色时回显勾选）
     * 返回通用结构：
     * {
     *   "menus": [菜单树],
     *   "checkedKeys": [当前角色已分配的菜单 ID 列表]
     * }
     *
     * @param roleId 角色 ID
     * @return 菜单树 + 已勾选菜单 ID 列表
     */
    public Result<Map<String, Object>> roleMenuTreeselect(Long roleId) {
        if (roleId == null) {
            return Result.fail("角色ID不能为空");
        }
        // 1. 获取访问菜单树
        Result<List<SysMenu>> treeResult = treeSelect();
        List<SysMenu> menus = treeResult != null ? treeResult.getData() : new ArrayList<>();

        // 2. 获取当前角色已分配的菜单 ID
        LambdaQueryWrapper<SysRoleMenu> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysRoleMenu::getRoleId, roleId);
        List<SysRoleMenu> roleMenus = roleMenuMapper.selectList(wrapper);
        List<Long> checkedKeys = (roleMenus == null) ? new ArrayList<>() :
                roleMenus.stream().map(SysRoleMenu::getMenuId).collect(Collectors.toList());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("menus", menus);
        result.put("checkedKeys", checkedKeys);
        return Result.success(result);
    }

    // ==================== 私有工具方法 ====================

    /**
     * 构建菜单树（递归）
     *
     * @param menus    全部菜单
     * @param parentId 父 ID
     * @return 树形菜单
     */
    private List<SysMenu> buildTree(List<SysMenu> menus, Long parentId) {
        List<SysMenu> result = new ArrayList<>();
        for (SysMenu menu : menus) {
            if (Objects.equals(menu.getParentId(), parentId)) {
                // 递归设置 children
                menu.setChildren(buildTree(menus, menu.getMenuId()));
                result.add(menu);
            }
        }
        return result;
    }

    /**
     * 判断 targetId 是否属于 menuId 的子节点
     *
     * @param targetId 待检测的父菜单 ID
     * @param menuId   当前菜单 ID
     * @return true-是子节点
     */
    private boolean isChild(Long targetId, Long menuId) {
        if (targetId == null || menuId == null) {
            return false;
        }
        // 查询当前菜单的子菜单列表，递归判断
        LambdaQueryWrapper<SysMenu> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysMenu::getParentId, menuId)
                .eq(SysMenu::getDelFlag, "0");
        List<SysMenu> children = menuMapper.selectList(wrapper);
        if (children == null || children.isEmpty()) {
            return false;
        }
        for (SysMenu child : children) {
            if (Objects.equals(child.getMenuId(), targetId)) {
                return true;
            }
            if (isChild(targetId, child.getMenuId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 校验父节点的合法性
     *
     * @param menu    菜单
     * @param isUpdate 是否更新操作
     */
    private void validateParent(SysMenu menu, boolean isUpdate) {
        Long parentId = menu.getParentId();
        if (parentId == null || parentId == 0L) {
            return;
        }
        SysMenu parent = menuMapper.selectById(parentId);
        if (parent == null) {
            throw new IllegalArgumentException("父级菜单不存在");
        }
        // 目录和菜单的 parent_id 指向自己不允许（新增时 idx 不存在，不校验自己）
        if (isUpdate && Objects.equals(parentId, menu.getMenuId())) {
            throw new IllegalArgumentException("父级菜单不能选择自己");
        }
        // 按钮类型不能包含子节点，所以如果当前菜单试图以按钮为父节点，跳过；放开为目录/菜单均可
        // 业务约定：目录(M)下可挂菜单(C)/按钮(F)，菜单(C)下可挂按钮(F)
        String parentType = parent.getMenuType();
        String menuType = menu.getMenuType();
        if ("F".equals(parentType)) {
            throw new IllegalArgumentException("按钮下不允许挂子菜单");
        }
        if ("F".equals(menuType) && "M".equals(parentType)) {
            // 目录下的按钮放到其首个菜单下更容易管理，更严格可放宽
            // 按 RuoYi-Vue-Plus 的做法，目录下有菜单(C)才能放按钮(F)
            // 但常见项目允许目录(M)下直接放按钮(F)，这里不做强制
        }
    }

    /**
     * 校验同父节点下菜单名称唯一
     *
     * @param menu    菜单
     * @param isUpdate 是否更新
     */
    private void validateMenuNameUnique(SysMenu menu, boolean isUpdate) {
        if (!StringUtils.hasText(menu.getMenuName())) {
            return;
        }
        LambdaQueryWrapper<SysMenu> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysMenu::getParentId, menu.getParentId())
                .eq(SysMenu::getMenuName, menu.getMenuName())
                .eq(SysMenu::getDelFlag, "0");
        if (isUpdate && menu.getMenuId() != null) {
            wrapper.ne(SysMenu::getMenuId, menu.getMenuId());
        }
        Long count = menuMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new IllegalArgumentException("同级下菜单名称已存在");
        }
    }
}
