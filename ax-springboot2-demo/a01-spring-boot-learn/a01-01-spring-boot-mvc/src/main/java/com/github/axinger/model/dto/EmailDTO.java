package com.github.axinger.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import java.util.List;

/**
 * 邮件发送 DTO
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Schema(description = "邮件发送请求参数")
public class EmailDTO {

    @NotBlank(message = "收件人不能为空")
    @Schema(description = "收件人邮箱，多个用逗号分隔", example = "recipient@qq.com")
    private String to;

    @Schema(description = "抄送人邮箱，多个用逗号分隔", example = "cc@qq.com")
    private String cc;

    @Schema(description = "密送人邮箱，多个用逗号分隔", example = "bcc@qq.com")
    private String bcc;

    @NotBlank(message = "邮件主题不能为空")
    @Schema(description = "邮件主题", example = "测试邮件")
    private String subject;

    @NotBlank(message = "邮件内容不能为空")
    @Schema(description = "邮件正文内容", example = "这是一封测试邮件")
    private String content;

    @Schema(description = "是否为 HTML 格式", example = "false")
    private Boolean html = false;

    @Schema(description = "附件列表")
    private List<MultipartFile> attachments;
}
