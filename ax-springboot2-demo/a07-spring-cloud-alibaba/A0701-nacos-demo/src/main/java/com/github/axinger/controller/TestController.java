package com.github.axinger.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/test")
public class TestController {

    @GetMapping("/1")
    public Object order1() {
        return "/test/1";
    }

    @GetMapping("/2")
    public Object order2() {
        return "/test/2";
    }

    @GetMapping("/3")
    public Object order3() {
        return "/test/3";
    }
}
