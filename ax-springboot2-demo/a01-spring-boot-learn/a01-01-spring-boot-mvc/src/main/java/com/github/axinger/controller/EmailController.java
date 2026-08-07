package com.github.axinger.controller;

import com.axing.common.response.dto.Result;
import com.github.axinger.model.dto.EmailDTO;
import com.github.axinger.service.EmailService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.constraints.NotBlank;
import java.util.ArrayList;

@Slf4j
@RestController
@RequestMapping("/email")
@RequiredArgsConstructor
@Validated
@Tag(name = "EmailController", description = "邮件发送接口")
public class EmailController {

    private final EmailService emailService;

    /**
     * 发送简单文本邮件
     * GET /email/simple?to=xxx&subject=xxx&content=xxx
     */
    @GetMapping("/simple")
    @Operation(summary = "发送简单文本邮件")
    public Result<String> sendSimpleMail(
            @NotBlank(message = "收件人不能为空") @RequestParam String to,
            @NotBlank(message = "主题不能为空") @RequestParam String subject,
            @NotBlank(message = "内容不能为空") @RequestParam String content) {
        log.info("发送简单文本邮件 -> to={}, subject={}", to, subject);
        emailService.sendSimpleMail(to, subject, content);
        return Result.success("简单文本邮件发送成功");
    }

    /**
     * 发送 HTML 邮件
     * GET /email/html?to=xxx&subject=xxx&content=xxx
     */
    @GetMapping("/html")
    @Operation(summary = "发送 HTML 邮件")
    public Result<String> sendHtmlMail(
            @NotBlank(message = "收件人不能为空") @RequestParam String to,
            @NotBlank(message = "主题不能为空") @RequestParam String subject,
            @NotBlank(message = "内容不能为空") @RequestParam String content) {
        log.info("发送 HTML 邮件 -> to={}, subject={}", to, subject);
        emailService.sendHtmlMail(to, subject, content);
        return Result.success("HTML 邮件发送成功");
    }

    @GetMapping("/html2")
    @Operation(summary = "发送 HTML 邮件")
    public Result<String> sendHtmlMail2(
            @NotBlank(message = "收件人不能为空") @RequestParam String to,
            @NotBlank(message = "主题不能为空") @RequestParam String username) {
        emailService.sendHtmlEmail(to, username);
        return Result.success("HTML 邮件发送成功");
    }

    /**
     * 发送带附件的邮件（JSON 请求体）
     * POST /email/attachment
     */
    @PostMapping("/attachment")
    @Operation(summary = "发送带附件的邮件（JSON）")
    public Result<String> sendAttachmentMail(@Validated @RequestBody EmailDTO emailDTO) {
        log.info("发送附件邮件 -> to={}, subject={}", emailDTO.getTo(), emailDTO.getSubject());
        emailService.sendMail(emailDTO);
        return Result.success("附件邮件发送成功");
    }

    /**
     * 通用邮件发送（支持抄送、密送、HTML、附件）
     * POST /email/send  (multipart/form-data)
     */
    @PostMapping("/send")
    @Operation(summary = "通用邮件发送（multipart/form-data，支持附件）")
    public Result<String> sendMail(
            @RequestParam("to") String to,
            @RequestParam(value = "cc", required = false) String cc,
            @RequestParam(value = "bcc", required = false) String bcc,
            @RequestParam("subject") String subject,
            @RequestParam("content") String content,
            @RequestParam(value = "html", required = false, defaultValue = "false") Boolean html,
            @RequestParam(value = "files", required = false) MultipartFile[] files) {

        EmailDTO emailDTO = EmailDTO.builder()
                .to(to)
                .cc(cc)
                .bcc(bcc)
                .subject(subject)
                .content(content)
                .html(html)
                .attachments(new ArrayList<>())
                .build();

        if (files != null && files.length > 0) {
            emailDTO.getAttachments().addAll(java.util.Arrays.asList(files));
        }

        log.info("通用邮件发送 -> to={}, subject={}, html={}", to, subject, html);
        emailService.sendMail(emailDTO);
        return Result.success("邮件发送成功");
    }
}
