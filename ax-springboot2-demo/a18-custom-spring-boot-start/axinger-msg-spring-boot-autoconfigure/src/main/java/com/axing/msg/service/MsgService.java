package com.axing.msg.service;

/**
 * 消息发送服务接口
 * 保持纯净，不依赖 Spring 注解
 */
public interface MsgService {

    /**
     * 发送短信
     *
     * @param phone   手机号
     * @param content 短信内容
     * @return 发送结果
     */
    String sendSms(String phone, String content);

}
