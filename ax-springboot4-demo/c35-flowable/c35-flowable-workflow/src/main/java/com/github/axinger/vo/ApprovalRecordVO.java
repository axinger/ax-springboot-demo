package com.github.axinger.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 审批记录视图对象
 *
 * @author xing
 */
@Data
public class ApprovalRecordVO {

    /**
     * 记录ID
     */
    private Long id;

    /**
     * 流程实例ID
     */
    private String processInstanceId;

    /**
     * 任务ID
     */
    private String taskId;

    /**
     * 任务节点名称
     */
    private String taskName;

    /**
     * 审批人ID
     */
    private String approverId;

    /**
     * 审批人姓名
     */
    private String approverName;

    /**
     * 审批动作：APPROVE-同意, REJECT-拒绝, TRANSFER-转办, ADD_SIGN-加签, CC-抄送
     */
    private String action;

    /**
     * 审批动作描述
     */
    private String actionDesc;

    /**
     * 审批意见
     */
    private String comment;

    /**
     * 转办目标人姓名
     */
    private String transferTargetName;

    /**
     * 加签人姓名
     */
    private String signUserName;

    /**
     * 审批时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime approvalTime;

    /**
     * 节点状态：CURRENT-当前, HISTORIC-历史
     */
    private String nodeStatus;
}
