package com.github.axinger.entity;

import com.axing.common.mybatis.entity.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

/**
 * 审批记录实体
 * 存储每个审批节点的操作记录
 *
 * @author xing
 */
@Data
@EqualsAndHashCode(callSuper = true)
@SuperBuilder
@TableName("wf_approval_record")
public class ApprovalRecordEntity extends BaseEntity {

    /**
     * 流程实例ID
     */
    private String processInstanceId;

    /**
     * 任务ID
     */
    private String taskId;

    /**
     * 任务节点KEY
     */
    private String taskDefinitionKey;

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
     * 审批意见
     */
    private String comment;

    /**
     * 转办目标人ID
     */
    private String transferTargetId;

    /**
     * 加签人ID
     */
    private String signUserId;

    /**
     * 抄送人ID列表JSON
     */
    private String ccUserIds;

    /**
     * 审批时间
     */
    private LocalDateTime approvalTime;

    /**
     * 流程变量快照JSON
     */
    private String variablesSnapshot;
}
