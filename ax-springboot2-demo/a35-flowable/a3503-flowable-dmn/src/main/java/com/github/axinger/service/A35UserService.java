package com.github.axinger.service;

import org.springframework.stereotype.Service;

/**
 * 用户服务 - 简化版
 *
 * 实际项目中应从数据库查询用户信息
 * 这里使用模拟数据演示
 */
@Service
public class A35UserService {

    /**
     * 根据职位查找用户
     */
    public String getUserByPosition(String position) {
        switch (position) {
            case "财务":
                return "caiwu01";
            case "副总经理":
                return "fuzong01";
            case "总经理":
                return "wangwu";
            default:
                return "admin";
        }
    }
}
