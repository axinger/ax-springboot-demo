package com.github.axinger.service.impl;

import com.github.axinger.model.entity.UserInfoEntity;
import com.github.axinger.model.properties.AuthConfigProperties;
import com.github.axinger.service.UserInfoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserInfoServiceImpl implements UserInfoService {

    private final AuthConfigProperties authConfigProperties;

    @Override
    public List<UserInfoEntity> getUserInfo() {
        return authConfigProperties.getUserList();
    }

    @Override
    public UserInfoEntity getUserInfo(String username, String password) {
        List<UserInfoEntity> list = getUserInfo();
        return list.stream()
                .filter(u -> username.equals(u.getUsername()))
                .findFirst()
                .filter(u -> password.equals(u.getPassword()))
                .orElseThrow(() -> new RuntimeException("用户名或密码错误"));
    }


    @Override
    public List<String> getPermissionList(String userId) {
        List<UserInfoEntity> list = getUserInfo();
        return list.stream()
                .filter(u -> userId.equals(u.getUserId()))
                .findFirst()
                .map(UserInfoEntity::getPermission)
                .orElse(new ArrayList<>());
    }

    /**
     * 返回一个账号所拥有的角色标识集合 (权限与角色可分开校验)
     */
    @Override
    public List<String> getRoleList(Object userId) {
        List<UserInfoEntity> list = getUserInfo();
        return list.stream()
                .filter(u -> userId.equals(u.getUserId()))
                .findFirst()
                .map(UserInfoEntity::getRole)
                .orElse(new ArrayList<>());
    }
}
