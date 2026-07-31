package com.github.axinger.controller;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.config.SaTokenConfig;
import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import com.axing.common.response.dto.Result;
import com.github.axinger.config.LoginIdHolder;
import com.github.axinger.model.dto.AuthModel;
import com.github.axinger.model.entity.SysUser;
import com.github.axinger.service.impl.UserDetailsServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 认证接口（兼容 RuoYi-Vue-Plus / plus-ui 报文格式）
 *
 * <p>plus-ui 期望的接口规范：
 * <ul>
 *   <li>登录：POST /auth/login {username, password, clientId, grantType} → {code:200, data:{accessToken, refreshToken}}</li>
 *   <li>用户信息：GET /system/user/getInfo → {code:200, data:{roles:[], permissions:[]}}</li>
 *   <li>注销：POST /auth/logout → {code:200}</li>
 *   <li>Token 格式：Authorization: Bearer &lt;accessToken&gt;</li>
 * </ul>
 */
@RestController
@RequiredArgsConstructor
public class AuthController {

    private final UserDetailsServiceImpl userDetailsService;

    // ======================== /auth/* ========================

    /**
     * 登录（兼容 plus-ui OAuth2 password 模式）
     */
    @PostMapping("/auth/login")
    public Result<?> doLogin(@RequestBody AuthModel.LoginDTO dto) {
        // 1. 校验用户名密码
        SysUser user = userDetailsService.loadUserByUsername(dto.getUsername(), dto.getPassword());

        // 2. Sa-Token 登录（登录后自动通过 StpInterfaceImpl 从 DB 加载角色和权限码）
        SaLoginParameter loginModel = new SaLoginParameter();
        Map<String, Object> extraData = new HashMap<>();
        extraData.put("userName", user.getUserName());
        extraData.put("nickName", user.getNickName());
        extraData.put("deptId", user.getDeptId());
        extraData.put("deptName", user.getDeptName());
        loginModel.setExtraData(extraData);
        loginModel.setTimeout(60 * 60 * 24);
//        String id = user.getDeptId() + "_" + user.getUserId();
        Object id =  user.getUserId();
//        LoginIdHolder.set(id);
        StpUtil.login(id, loginModel);

//        SaManager.getSaTokenDao();



//        SaTokenConfig.getConfig().setTokenPrefix("Bearer");

        String tokenPrefix = SaManager.getConfig().getTokenPrefix();

        // 3. 返回 plus-ui 期望的 OAuth2 格式
        SaTokenInfo tokenInfo = StpUtil.getTokenInfo();
        Map<String, String> data = new HashMap<>();
//        data.put("accessToken", tokenPrefix + " " + tokenInfo.ge);
        data.put("refreshToken", tokenPrefix + " " + tokenInfo.getTokenValue());  // JWT 无状态，暂用同一个
        return Result.success(data);
    }

    @PostMapping("/refresh-token")
    public Result<?> refreshToken() {
        // 获取当前用户的ID，用于刷新token时标识用户
        Object userId = StpUtil.getLoginId();
        if (userId == null) {
            return Result.fail("未登录");
        }
        // 刷新token并重新登录（可选）
        StpUtil.checkLogin(); // 检查是否已登录，如果未登录则会抛出异常
        StpUtil.login(userId); // 重置登录状态，重新生成token（可选）
        return Result.success("刷新token成功");
    }

    /**
     * 注销（plus-ui 用 POST）
     */
    @PostMapping("/auth/logout")
    public Result<?> logout() {
        StpUtil.logout();
        return Result.success();
    }

    // ======================== /system/user/* ========================

    /**
     * 获取当前用户信息（plus-ui 标准接口 /system/user/getInfo）
     * 返回 roles 和 permissions 用于前端按钮级权限控制
     */
    @GetMapping("/system/user/getInfo")
    public Result<Map<String, Object>> getInfo() {
        Map<String, Object> data = new HashMap<>();
        data.put("roles", StpUtil.getRoleList());
        data.put("permissions", StpUtil.getPermissionList());
        // plus-ui 还会解析 user 基本信息
        Map<String, Object> user = new HashMap<>();
        user.put("userId", StpUtil.getLoginIdAsLong());
        data.put("user", user);
        return Result.success(data);
    }

    // ======================== 辅助测试接口 ========================

    @GetMapping("/auth/isLogin")
    public Result<?> isLogin() {
        return Result.success(StpUtil.isLogin());
    }

    @GetMapping("/auth/tokenInfo")
    public Result<SaTokenInfo> tokenInfo() {
        return Result.success(StpUtil.getTokenInfo());
    }

    @GetMapping("/auth/rolesAndPermissions")
    public Result<Map<String, Object>> rolesAndPermissions() {
        Map<String, Object> data = new HashMap<>();
        data.put("roles", StpUtil.getRoleList());
        data.put("permissions", StpUtil.getPermissionList());
        return Result.success(data);
    }
}
