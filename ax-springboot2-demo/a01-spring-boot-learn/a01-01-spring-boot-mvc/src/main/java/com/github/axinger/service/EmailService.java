package com.github.axinger.service;

import com.github.axinger.model.dto.EmailDTO;

import javax.mail.MessagingException;

/**
 * 邮件服务接口
 */
public interface EmailService {

    /**
     * 发送简单文本邮件
     *
     * @param to      收件人
     * @param subject 主题
     * @param content 内容
     */
    void sendSimpleMail(String to, String subject, String content);

    /**
     * 发送 HTML 邮件
     *
     * @param to      收件人
     * @param subject 主题
     * @param content HTML 内容
     */
    void sendHtmlMail(String to, String subject, String content);

    void sendHtmlEmail(String toEmail, String username);

    /**
     * 发送带附件的邮件
     *
     * @param to         收件人
     * @param subject    主题
     * @param content    内容
     * @param attachment 附件路径
     */
    void sendAttachmentMail(String to, String subject, String content, String attachment);

    /**
     * 通用邮件发送（支持抄送、密送、附件、HTML）
     *
     * @param emailDTO 邮件参数
     */
    void sendMail(EmailDTO emailDTO);
}
