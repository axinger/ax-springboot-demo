package com.github.axinger.service;

import org.springframework.stereotype.Service;

/**
 * 组织服务 - 简化版
 *
 * 实际项目中应从数据库查询用户组织关系
 * 这里使用模拟数据演示
 */
@Service
public class OrgService {

    /**
     * 获取部门领导
     */
    public String getDeptLeader(String employeeId) {
        // 模拟数据：技术部经理是 lisi，市场部总监是 zhaoliu
        return "lisi";
    }

    /**
     * 获取公司领导（CEO）
     */
    public String getCompanyLeader() {
        return "wangwu";
    }

    /**
     * 获取直属领导
     */
    public String getDirectLeader(String employeeId) {
        return "lisi";
    }
}
