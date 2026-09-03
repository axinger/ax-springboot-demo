package com.github.axinger.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户服务 - 用于演示 Arthas trace 调用链追踪
 */
@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    /**
     * 模拟用户数据
     */
    private static final Map<Long, String> USER_DB = new HashMap<>();

    static {
        USER_DB.put(1L, "Alice");
        USER_DB.put(2L, "Bob");
        USER_DB.put(3L, "Charlie");
    }

    /**
     * 根据 ID 查询用户，模拟数据库耗时
     */
    public String getUserById(Long id) {
        // 模拟数据库查询耗时，便于 Arthas watch/trace 观察
        try {
            Thread.sleep(50);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return USER_DB.get(id);
    }

    /**
     * 批量查询用户
     */
    public Map<Long, Object> getUsers(java.util.List<Long> ids) {
        Map<Long, Object> result = new HashMap<>();
        for (Long id : ids) {
            String name = getUserById(id);
            if (name != null) {
                result.put(id, name);
            }
        }
        log.info("查询到 {} 个用户", result.size());
        return result;
    }
}
