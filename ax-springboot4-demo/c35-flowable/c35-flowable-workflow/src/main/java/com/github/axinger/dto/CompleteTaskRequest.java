package com.github.axinger.dto;

import lombok.Data;

import java.util.List;

/**
 * 完成任务请求
 *
 * @author xing
 */
@Data
public class CompleteTaskRequest {

    /**
     * 是否同意
     */
    private Boolean approved;

    /**
     * 审批意见
     */
    private String comment;

    /**
     * 流程变量（可选）
     */
    private Boolean amount;

    /**
     * 转办目标用户ID
     */
    private String transferTargetId;

    /**
     * 加签用户ID
     */
    private String signUserId;

    /**
     * 抄送用户ID列表
     */
    private List<String> ccUserIds;

    /**
     * 额外流程变量
     */
    private java.util.Map<String, Object> variables;
}
