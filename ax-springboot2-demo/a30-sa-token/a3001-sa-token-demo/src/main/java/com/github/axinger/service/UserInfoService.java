package com.github.axinger.service;

import com.github.axinger.model.entity.UserInfoEntity;

import java.util.List;

public interface UserInfoService {
    List<UserInfoEntity> getUserInfo();

    UserInfoEntity getUserInfo(String username, String password);

    List<String> getPermissionList(String userId);

    List<String> getRoleList(Object userId);
}
