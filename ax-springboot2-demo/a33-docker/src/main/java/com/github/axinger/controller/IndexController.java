package com.github.axinger.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping
public class IndexController {

    @Value("${spring.application.name:unknown}")
    private String appName;

    @Value("${spring.application.version:unknown}")
    private String appVersion;

    @Value("${spring.profiles.active:unknown}")
    private String profile;

    @GetMapping
    public Map<String, Object> index() {
        Map<String, Object> info = new HashMap<>();
        info.put("app", appName);
        info.put("version", appVersion);
        info.put("profile", profile);
        info.put("status", "running");
        return info;
    }
}
