package com.axing.msg.service.impl;

import com.axing.msg.bean.MsgProperties;
import com.axing.msg.service.MsgService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * MsgService 默认实现类
 * 保持纯净，不依赖 Spring 注解，由 MsgAutoConfiguration 负责注册为 Bean
 */
@Slf4j
@RequiredArgsConstructor
public class MsgServiceImpl implements MsgService {

    private final MsgProperties msgProperties;

    @Override
    public String sendSms(String phone, String content) {
        // 演示用，实际会调用短信平台 API
        log.info("发送短信 -> 手机号:{}, 内容:{}, 签名:{}, API地址:{}",
                phone, content, msgProperties.getSignName(), msgProperties.getApiUrl());
        return String.format("短信已发送至 %s (签名: %s)", phone, msgProperties.getSignName());
    }

}
