package com.github.axinger.identity;

import java.util.List;

/**
 * 公司用户服务接口
 * 用于对接公司现有的用户/角色/部门系统
 * Flowable 不存储用户数据，通过此接口实时查询公司用户系统
 *
 * @author xing
 */
public interface CompanyUserService {

    /**
     * 根据用户ID查询该用户所属的角色/组
     *
     * @param userId 用户ID
     * @return 角色/组ID列表
     */
    List<String> findGroupIdsByUserId(String userId);

    /**
     * 根据角色/组ID查询该组下的所有用户
     *
     * @param groupId 角色/组ID
     * @return 用户ID列表
     */
    List<String> findUserIdsByGroupId(String groupId);

    /**
     * 根据部门ID查询部门负责人
     *
     * @param deptId 部门ID
     * @return 部门负责人用户ID
     */
    String findDepartmentLeader(String deptId);

    /**
     * 根据用户ID查询直接上级
     *
     * @param userId 用户ID
     * @return 直接上级用户ID
     */
    String findDirectSupervisor(String userId);

    /**
     * 验证用户是否存在
     *
     * @param userId 用户ID
     * @return 是否存在
     */
    boolean userExists(String userId);

    /**
     * 根据用户ID获取用户姓名
     *
     * @param userId 用户ID
     * @return 用户姓名
     */
    String getUserName(String userId);

    /**
     * 根据用户ID获取用户部门ID
     *
     * @param userId 用户ID
     * @return 部门ID
     */
    String getUserDepartmentId(String userId);
}
