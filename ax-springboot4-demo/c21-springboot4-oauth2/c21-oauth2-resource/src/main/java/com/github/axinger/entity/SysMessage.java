package com.github.axinger.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 消息实体类 — 资源服务器托管的受保护资源
 *
 * <p>消息是本项目中的核心业务资源，受 OAuth2 保护。
 * 访问消息 API（{@code /api/messages}）需要携带包含 {@code message.read} 或 {@code message.write} scope 的 JWT 令牌。
 */
@Data
@TableName("sys_message")
public class SysMessage {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("title")
    private String title;

    @TableField("content")
    private String content;

    @TableField("message_type")
    private String messageType;

    @TableField("status")
    private String status;

    @TableField("author_id")
    private Long authorId;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;

    @TableField("deleted")
    private Integer deleted;
}
