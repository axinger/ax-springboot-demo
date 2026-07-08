package com.github.axinger.controller.system;

import com.axing.common.response.dto.Result;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.github.axinger.model.dto.SysUserDTO;
import com.github.axinger.model.entity.SysUser;
import com.github.axinger.service.impl.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 用户管理接口（前缀 /system/user） */
@RestController
@RequestMapping("/system/user")
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class SysUserController {

    private final UserService userService;

    /**
     * 分页查询用户列表
     * GET /system/user/list?pageNum=1&pageSize=10&userName=xxx&status=0
     */
    @GetMapping("/list")
    public Result<IPage<Map<String, Object>>> list(
            @RequestParam Integer pageNum,
            @RequestParam Integer pageSize,
            @RequestParam(required = false) String userName,
            @RequestParam(required = false) String status) {

        SysUser user = new SysUser();
        user.setUserName(userName);
        user.setStatus(status);

        IPage<Map<String, Object>> page = userService.list(user, pageNum, pageSize);
        return Result.success(page);
    }

    /**
     * 根据用户 ID 查询详情（包含角色 ID 列表）
     * GET /system/user/{userId}
     */
    @GetMapping("/{userId}")
    public Result<Map<String, Object>> getById(@PathVariable Long userId) {
        Map<String, Object> user = userService.getById(userId);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        return Result.success(user);
    }

    /**
     * 新增用户
     * POST /system/user
     * body: {user: SysUser, roleIds: [1,2]}
     */
    @PostMapping
    public Result<?> add(@RequestBody SysUserDTO dto) {
        if (dto == null || dto.getUser() == null) {
            return Result.fail("用户信息不能为空");
        }
        try {
            userService.add(dto.getUser(), dto.getRoleIds());
            return Result.success();
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 修改用户（不改密码）
     * PUT /system/user
     * body: {user: SysUser, roleIds: [1,2]}
     */
    @PutMapping
    public Result<?> update(@RequestBody SysUserDTO dto) {
        if (dto == null || dto.getUser() == null || dto.getUser().getUserId() == null) {
            return Result.fail("用户信息或用户ID不能为空");
        }
        try {
            userService.update(dto.getUser(), dto.getRoleIds());
            return Result.success();
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 批量删除用户
     * DELETE /system/user/2,3,4
     */
    @DeleteMapping("/{userIds}")
    public Result<?> deleteByIds(@PathVariable String userIds) {
        List<Long> idList = Arrays.stream(userIds.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(Long::parseLong)
                .collect(Collectors.toList());
        try {
            userService.deleteByIds(idList);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 重置密码
     * PUT /system/user/resetPwd
     * body: {userId, password}
     */
    @PutMapping("/resetPwd")
    public Result<?> resetPassword(@RequestBody Map<String, Object> body) {
        Long userId = body.get("userId") == null ? null : Long.valueOf(body.get("userId").toString());
        String password = body.get("password") == null ? null : body.get("password").toString();
        try {
            userService.resetPassword(userId, password);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 修改状态（0正常/1停用）
     * PUT /system/user/changeStatus
     * body: {userId, status}
     */
    @PutMapping("/changeStatus")
    public Result<?> changeStatus(@RequestBody Map<String, Object> body) {
        Long userId = body.get("userId") == null ? null : Long.valueOf(body.get("userId").toString());
        String status = body.get("status") == null ? null : body.get("status").toString();
        try {
            userService.changeStatus(userId, status);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }
}
