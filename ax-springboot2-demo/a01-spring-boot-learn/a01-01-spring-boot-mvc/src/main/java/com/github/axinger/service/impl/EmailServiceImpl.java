package com.github.axinger.service.impl;

import com.github.axinger.model.dto.EmailDTO;
import com.github.axinger.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring5.SpringTemplateEngine;

import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;
import java.io.File;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String from;

    @Override
    public void sendSimpleMail(String to, String subject, String content) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(content);
        mailSender.send(message);
        log.info("简单文本邮件发送成功 -> to={}, subject={}", to, subject);
    }

    @Override
    public void sendHtmlMail(String to, String subject, String content) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(content, true);
            mailSender.send(mimeMessage);
            log.info("HTML 邮件发送成功 -> to={}, subject={}", to, subject);
        } catch (MessagingException e) {
            log.error("HTML 邮件发送失败 -> to={}, subject={}", to, subject, e);
            throw new RuntimeException("HTML 邮件发送失败: " + e.getMessage(), e);
        }
    }

    @Autowired
    private SpringTemplateEngine templateEngine; // Thymeleaf 模板引擎

    @SneakyThrows
    @Override
    public void sendHtmlEmail(String toEmail, String username) {
        // 1. 准备动态数据 (Context)
        Context context = new Context();
        context.setVariable("title", "欢迎加入我们！");
        context.setVariable("username", username);
        context.setVariable("content", "您的账号已成功注册。请点击下方按钮完成邮箱验证。");
        context.setVariable("buttonText", "立即验证");
        context.setVariable("buttonLink", "https://yourdomain.com/verify?token=abc123");
        context.setVariable("footerText", "© 2024 你的公司名称. 如非本人操作请忽略。");

        // 2. 渲染 HTML 模板
        // "email-template" 对应 templates 目录下的 email-template.html
        String htmlContent = templateEngine.process("email-template", context);

        // 3. 构建并发送邮件
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setFrom(from);
        helper.setTo(toEmail);
        helper.setSubject("【系统通知】欢迎加入我们！");
        helper.setText(htmlContent, true); // 第二个参数设为 true，表示发送 HTML 格式

        mailSender.send(message);
    }

    @Override
    public void sendAttachmentMail(String to, String subject, String content, String attachment) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(content, false);

            if (StringUtils.hasText(attachment)) {
                FileSystemResource file = new FileSystemResource(new File(attachment));
                String fileName = attachment.substring(attachment.lastIndexOf(File.separator) + 1);
                helper.addAttachment(fileName, file);
            }

            mailSender.send(mimeMessage);
            log.info("附件邮件发送成功 -> to={}, subject={}", to, subject);
        } catch (MessagingException e) {
            log.error("附件邮件发送失败 -> to={}, subject={}", to, subject, e);
            throw new RuntimeException("附件邮件发送失败: " + e.getMessage(), e);
        }
    }

    @Override
    public void sendMail(EmailDTO emailDTO) {
        boolean hasAttachment = !CollectionUtils.isEmpty(emailDTO.getAttachments());
        boolean isHtml = Boolean.TRUE.equals(emailDTO.getHtml());

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            // 有附件时用 multipart 模式
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(emailDTO.getTo().split(","));

            if (StringUtils.hasText(emailDTO.getCc())) {
                helper.setCc(emailDTO.getCc().split(","));
            }
            if (StringUtils.hasText(emailDTO.getBcc())) {
                helper.setBcc(emailDTO.getBcc().split(","));
            }

            helper.setSubject(emailDTO.getSubject());
            helper.setText(emailDTO.getContent(), isHtml);

            // 处理附件
            if (hasAttachment) {
                for (MultipartFile file : emailDTO.getAttachments()) {
                    if (file != null && !file.isEmpty()) {
                        helper.addAttachment(
                                Objects.requireNonNull(file.getOriginalFilename()),
                                file
                        );
                    }
                }
            }

            mailSender.send(mimeMessage);
            log.info("通用邮件发送成功 -> to={}, subject={}, html={}, attachment={}",
                    emailDTO.getTo(), emailDTO.getSubject(), isHtml, hasAttachment);
        } catch (MessagingException e) {
            log.error("通用邮件发送失败 -> to={}, subject={}", emailDTO.getTo(), emailDTO.getSubject(), e);
            throw new RuntimeException("邮件发送失败: " + e.getMessage(), e);
        }
    }
}
