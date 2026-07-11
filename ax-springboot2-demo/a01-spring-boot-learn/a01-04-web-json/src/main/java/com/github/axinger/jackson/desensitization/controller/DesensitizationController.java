package com.github.axinger.jackson.desensitization.controller;

import com.github.axinger.jackson.desensitization.DesensitizedUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/desensitization")
public class DesensitizationController {

    @GetMapping("/test")
    public DesensitizedUser getUser() {
        DesensitizedUser user = new DesensitizedUser();
        user.setUsername("张无忌");
        user.setIdcard("214578859632145123");
        user.setPhone("18545678956");
        user.setAddress("武当山");
        return user;
    }
}
