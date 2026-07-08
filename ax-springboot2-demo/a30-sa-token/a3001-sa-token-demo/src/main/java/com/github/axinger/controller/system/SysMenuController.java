package com.github.axinger.controller.system;

import com.axing.common.response.dto.Result;
import com.github.axinger.model.entity.SysMenu;
import com.github.axinger.service.impl.MenuService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 菜单管理 Controller（参考 RuoYi-Vue-Plus）
 * 菜单类型：M=目录 C=菜单(页面) F=按钮(接口操作)
 *
 * @author axinger
 */
@RestController
@RequestMapping("/system/menu")
@RequiredArgsConstructor
public class SysMenuController {

    private final MenuService menuService;

    /**
     * 菜单列表接口
     * 前端需要递归成树
     *
     * @param menuName 菜单名称（模糊查询）
     * @param visible  显示状态（0显示 1隐藏）
     * @param status   菜单状态（0正常 1停用）
     * @return 菜单树（平铺 + 递归成树）
     */
    @GetMapping("/list")
    public Result<List<SysMenu>> list(SysMenu query) {
        return menuService.list(query);
    }

    /**
     * 根据菜单 ID 获取详细信息
     *
     * @param menuId 菜单 ID
     * @return 菜单详情
     */
    @GetMapping("/{menuId}")
    public Result<SysMenu> getInfo(@PathVariable("menuId") Long menuId) {
        return menuService.getById(menuId);
    }

    /**
     * 新增菜单（目录/菜单/按钮）
     *
     * @param menu 菜单信息
     * @return 结果
     */
    @PostMapping
    public Result<?> add(@RequestBody SysMenu menu) {
        return menuService.add(menu);
    }

    /**
     * 修改菜单
     *
     * @param menu 菜单信息
     * @return 结果
     */
    @PutMapping
    public Result<?> update(@RequestBody SysMenu menu) {
        return menuService.update(menu);
    }

    /**
     * 删除菜单
     * 约束：有子菜单不允许删除，已被角色引用不允许删除
     *
     * @param menuId 菜单 ID
     * @return 结果
     */
    @DeleteMapping("/{menuId}")
    public Result<?> delete(@PathVariable("menuId") Long menuId) {
        return menuService.deleteById(menuId);
    }

    /**
     * 获取菜单下拉树列表（用于角色分配菜单界面的 el-tree）
     *
     * @return 菜单树
     */
    @GetMapping("/treeselect")
    public Result<List<SysMenu>> treeSelect() {
        return menuService.treeSelect();
    }

    /**
     * 加载对应角色菜单列表树（用于编辑角色时回显勾选）
     * 返回结构：
     * {
     *   "menus": [菜单树],
     *   "checkedKeys": [已分配菜单ID列表]
     * }
     *
     * @param roleId 角色 ID
     * @return 菜单树 + 已分配菜单 ID
     */
    @GetMapping("/roleMenuTreeselect/{roleId}")
    public Result<Map<String, Object>> roleMenuTreeselect(@PathVariable("roleId") Long roleId) {
        return menuService.roleMenuTreeselect(roleId);
    }
}
