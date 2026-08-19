package com.github.axinger.identity;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * 公司用户服务默认实现
 * 提供模拟数据，实际使用时应替换为真实的公司用户系统对接
 *
 * @author xing
 */
@Slf4j
@Component
public class CompanyUserServiceDefaultImpl implements CompanyUserService {

    // 模拟用户-角色关系
    private static final Map<String, List<String>> USER_ROLES = new HashMap<>();
    // 模拟角色-用户关系
    private static final Map<String, List<String>> ROLE_USERS = new HashMap<>();
    // 模拟用户-部门关系
    private static final Map<String, String> USER_DEPTS = new HashMap<>();
    // 模拟部门负责人
    private static final Map<String, String> DEPT_LEADERS = new HashMap<>();
    // 模拟用户-姓名关系
    private static final Map<String, String> USER_NAMES = new HashMap<>();
    // 模拟用户-直接上级关系
    private static final Map<String, String> USER_SUPERVISORS = new HashMap<>();

    static {
        // 初始化模拟数据
        // 管理员
        USER_ROLES.put("admin", Arrays.asList("ROLE_admin", "ROLE_manager"));
        USER_NAMES.put("admin", "系统管理员");
        USER_DEPTS.put("admin", "DEPT_admin");

        // 张三 - 普通员工
        USER_ROLES.put("zhangsan", Arrays.asList("ROLE_staff", "DEPT_hr"));
        USER_NAMES.put("zhangsan", "张三");
        USER_DEPTS.put("zhangsan", "DEPT_hr");
        USER_SUPERVISORS.put("zhangsan", "lisi");

        // 李四 - HR经理
        USER_ROLES.put("lisi", Arrays.asList("ROLE_manager", "DEPT_hr"));
        USER_NAMES.put("lisi", "李四");
        USER_DEPTS.put("lisi", "DEPT_hr");
        USER_SUPERVISORS.put("lisi", "wangwu");

        // 王五 - 总监
        USER_ROLES.put("wangwu", Arrays.asList("ROLE_director", "DEPT_hr"));
        USER_NAMES.put("wangwu", "王五");
        USER_DEPTS.put("wangwu", "DEPT_hr");
        USER_SUPERVISORS.put("wangwu", "zhaoliu");

        // 赵六 - CEO
        USER_ROLES.put("zhaoliu", Arrays.asList("ROLE_ceo", "DEPT_management"));
        USER_NAMES.put("zhaoliu", "赵六");
        USER_DEPTS.put("zhaoliu", "DEPT_management");

        // 角色-用户映射
        ROLE_USERS.put("ROLE_admin", Arrays.asList("admin"));
        ROLE_USERS.put("ROLE_manager", Arrays.asList("admin", "lisi"));
        ROLE_USERS.put("ROLE_director", Arrays.asList("wangwu"));
        ROLE_USERS.put("ROLE_ceo", Arrays.asList("zhaoliu"));
        ROLE_USERS.put("ROLE_staff", Arrays.asList("zhangsan"));
        ROLE_USERS.put("DEPT_hr", Arrays.asList("zhangsan", "lisi", "wangwu"));
        ROLE_USERS.put("DEPT_management", Arrays.asList("zhaoliu"));

        // 部门负责人
        DEPT_LEADERS.put("DEPT_hr", "lisi");
        DEPT_LEADERS.put("DEPT_management", "zhaoliu");
        DEPT_LEADERS.put("DEPT_admin", "admin");
    }

    @Override
    public List<String> findGroupIdsByUserId(String userId) {
        log.debug("查询用户[{}]的角色/组", userId);
        return USER_ROLES.getOrDefault(userId, Collections.emptyList());
    }

    @Override
    public List<String> findUserIdsByGroupId(String groupId) {
        log.debug("查询组[{}]下的用户", groupId);
        return ROLE_USERS.getOrDefault(groupId, Collections.emptyList());
    }

    @Override
    public String findDepartmentLeader(String deptId) {
        log.debug("查询部门[{}]负责人", deptId);
        return DEPT_LEADERS.get(deptId);
    }

    @Override
    public String findDirectSupervisor(String userId) {
        log.debug("查询用户[{}]的直接上级", userId);
        return USER_SUPERVISORS.get(userId);
    }

    @Override
    public boolean userExists(String userId) {
        return USER_NAMES.containsKey(userId);
    }

    @Override
    public String getUserName(String userId) {
        return USER_NAMES.getOrDefault(userId, userId);
    }

    @Override
    public String getUserDepartmentId(String userId) {
        return USER_DEPTS.get(userId);
    }
}
