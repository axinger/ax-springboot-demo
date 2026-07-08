package com.github.axinger.controller.system;

import com.axing.common.response.dto.Result;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.axinger.model.entity.SysRole;
import com.github.axinger.service.impl.RoleService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 角色管理接口（参考 RuoYi-Vue-Plus /system/role）
 *
 * <p>覆盖 plus-ui 对后端角色的 CRUD 约定：
 * <ul>
 *   <li>GET  /system/role/list            → 分页列表</li>
 *   <li>GET  /system/role/{roleId}        → 详情（含 menuIds）</li>
 *   <li>POST /system/role                 → 新增 {role, menuIds}</li>
 *   <li>PUT  /system/role                 → 修改 {role, menuIds}</li>
 *   <li>DELETE /system/role/{roleIds}     → 批量删除（逗号分隔，如 3,4）</li>
 *   <li>GET  /system/role/optionselect    → 下拉列表</li>
 * </ul>
 */
@Slf4j
@RestController
@RequestMapping("/system/role")
@RequiredArgsConstructor
public class SysRoleController {

    private final RoleService roleService;

    /**
     * 分页查询角色列表
     *
     * @param pageNum  页码（默认 1）
     * @param pageSize 每页条数（默认 10）
     * @param roleName 角色名称模糊查询（可选）
     */
    @GetMapping("/list")
    public Result<Page<SysRole>> list(
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
            @RequestParam(value = "roleName", required = false) String roleName) {

        SysRole role = null;
        if (roleName != null && !roleName.isEmpty()) {
            role = new SysRole();
            role.setRoleName(roleName);
        }
        Page<SysRole> page = roleService.list(role, pageNum, pageSize);
        return Result.success(page);
    }

    /**
     * 根据 ID 查询角色（含关联的菜单 ID 列表）
     */
    @GetMapping("/{roleId}")
    public Result<SysRole> getById(@PathVariable("roleId") Long roleId) {
        SysRole role = roleService.dtoById(roleId);
        if (role == null) {
            return Result.fail("角色不存在");
        }
        return Result.success(role);
    }

    /**
     * 新增角色
     * body: { "role": { SysRole 字段 }, "menuIds": [101, 102, ...] }
     */
    @PostMapping
    public Result<?> add(@RequestBody RoleMenuBody body) {
        roleService.add(body.getRole(), body.getMenuIds());
        return Result.success();
    }

    /**
     * 修改角色（不允许改超管角色，重新关联菜单）
     * body: { "role": { roleId + 其他字段 }, "menuIds": [...] }
     */
    @PutMapping
    public Result<?> update(@RequestBody RoleMenuBody body) {
        roleService.update(body.getRole(), body.getMenuIds());
        return Result.success();
    }

    /**
     * 批量删除（不允许删除超管角色 1=SUPER_ADMIN, 2=ROOT）
     * 路径示例：DELETE /system/role/3,4
     */
    @DeleteMapping("/{roleIds}")
    public Result<?> deleteByIds(@PathVariable("roleIds") List<Long> roleIds) {
        roleService.deleteByIds(roleIds);
        return Result.success();
    }

    /**
     * 返回所有角色列表（用于用户表单选择角色下拉）
     */
    @GetMapping("/optionselect")
    public Result<List<SysRole>> optionselect() {
        return Result.success(roleService.listAll());
    }

    // ======================== 内部请求体 ========================

    /**
     * 角色+菜单 ID 入参（POST / PUT 共用）
     */
    @Data
    public static class RoleMenuBody {
        private SysRole role;
        private List<Long> menuIds;
    }
}
