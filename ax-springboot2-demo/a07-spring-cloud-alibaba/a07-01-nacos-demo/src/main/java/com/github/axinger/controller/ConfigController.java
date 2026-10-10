package com.github.axinger.controller;

import com.axing.common.json.util.JsonUtil;
import com.github.axinger.model.bean.*;
import com.github.axinger.model.properties.DocInfoProperties;
import com.github.axinger.model.properties.FilterProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.TreeMap;

@Slf4j
@RestController
@RequestMapping("/config")
@RefreshScope // 支持nacos的动态刷新功能
public class ConfigController {

    @Value("${axinger.doc.title:#{null}}")
    private String title;

    @Autowired
    private DocInfoProperties docInfoProperties;

    @Autowired
    private FilterProperties filterProperties;

    @Autowired
    private SysUser1 sysUser1;

    @Autowired
    private SysUser2 sysUser2;

    @Autowired
    private SysUser3 sysUser3;

    @Autowired
    private SysUser4 sysUser4;
    @Autowired
    private SysUser5 sysUser5;
    @Autowired
    private SysUser6 sysUser6;

    @Autowired
    private Environment environment;

    @GetMapping("/1")
    public Object test1() {
        Map<String, Object> map = new TreeMap<>();
        map.put("doc", docInfoProperties);
        return map;
    }

    @GetMapping("/2")
    public Object getInfo() {
        Map<String, Object> map = new TreeMap<>();
        map.put("title", title);
        map.put("person", filterProperties);
        map.put("doc", docInfoProperties);
        // class 不要单独使用 @Configuration  ,不然无整体返回给webmvc,但是可以正常取值,但可以属性一个个获取, 统一使用 EnableConfigurationProperties
//        map.put("user", user);

        /*
        @Slf4j
            @Data
            @Component
            @RefreshScope
            @NoArgsConstructor
            @AllArgsConstructor
            @ConfigurationProperties(prefix = "axinger.user")
            @Order(11)
            public class SysUser
            这样方式,不行
         */
        try {
            map.put("sysUser1", JsonUtil.DEFAULT.toJsonStr(sysUser1)); ///不行
        } catch (Exception e) {
            log.error("sysUser error: 这样方式,不行");
            map.put("sysUser1", "sysUser error: JsonUtil.DEFAULT.toJsonStr(sysUser) 不行"); //不可以
        }

        try {
            System.out.println("user = " + sysUser1.getName()); /// 可以
            System.out.println("sysUser.toString = " + sysUser1); /// 可以
        } catch (Exception e) {
            log.error("sysUser.toString 不可以");
        }

        try {
            map.put("sysUser2", JsonUtil.DEFAULT.toJsonStr(sysUser2)); //不可以
        } catch (Exception e) {
            log.error("sysUser2 error: JsonUtil.DEFAULT.toJsonStr(sysUser2) 不行");
            map.put("sysUser2", "sysUser2 error: JsonUtil.DEFAULT.toJsonStr(sysUser2) 不行"); //不可以
        }

        try {
            map.put("sysUser3", sysUser3); /// 可以
        } catch (Exception e) {
            log.error("sysUser3 error: 不可以");
        }


        try {
            map.put("sysUser4", sysUser4); /// 可以
        } catch (Exception e) {
            log.error("sysUser4 error: {}", e.getMessage());
        }

        try {
            map.put("sysUser5", sysUser5); /// 可以
        } catch (Exception e) {
            log.error("sysUser5 error: 不可以");
        }

        try {
            map.put("sysUser6", sysUser6); /// 可以
        } catch (Exception e) {
            log.error("sysUser6 error: 不可以");
        }
        try {
            String username = environment.getProperty("axinger.user.name", String.class);
            map.put("Environment方式:axinger.user.name", username);
        } catch (Exception e) {
            log.error("Environment方式 error: {}", e.getMessage());
        }

        System.out.println("user = " + sysUser1);
        System.out.println("sysUser2 = " + sysUser2);
        System.out.println("sysUser3 = " + sysUser3);
        return map;
    }

    @GetMapping("/5")
    public Object test5() {
        Map<String, Object> map = new TreeMap<>();

        try {
            map.put("sysUser5", sysUser5); /// 可以
        } catch (Exception e) {
            log.error("sysUser5 error: 不可以");
        }
        return map;
    }
}
