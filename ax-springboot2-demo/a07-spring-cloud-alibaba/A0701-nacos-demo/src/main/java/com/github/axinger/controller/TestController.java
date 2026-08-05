package com.github.axinger.controller;

import cn.hutool.extra.mail.MailUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.mail.MailProperties;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

import javax.annotation.Resource;
import java.time.LocalDateTime;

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


    @Resource
    private JavaMailSender mailSender;

//    @Value("${spring.mail.username}")
//    private String from;

    @Autowired
    private MailProperties  mailProperties;

    /**
     * 发送简单文本邮件
     */
    @GetMapping("/sendSimpleMail")
    public Object sendSimpleMail() {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailProperties.getUsername());
        message.setTo("liu_weixing@outlook.com");
        message.setSubject("测试");
        message.setText("测试内容="+ LocalDateTime.now());
        mailSender.send(message);
        return "success";
    }

//    @GetMapping("/sendSimpleMail")
//    public void sendSimpleMail() {
//        SimpleMailMessage message = new SimpleMailMessage();
////        message.setFrom(from);
//        message.setTo("94080507@qq.com");
//        message.setSubject("测试");
//        message.setText("测试内容123");
//        mailSender.send(message);
//
//        MailUtil.send(mailAccount, "收件人", "标题", "HTML内容", true);
//    }
}
