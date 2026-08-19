package com.github.axinger.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 流程实例视图对象
 *
 * @author xing
 */
@Data
public class ProcessInstanceVO {

    /**
     * 流程实例ID
     */
    private String id;

    /**
     * 流程定义KEY
     */
    private String processDefinitionKey;

    /**
     * 流程定义名称
     */
    private String processDefinitionName;

    /**
     * 流程版本
     */
    private Integer processDefinitionVersion;

    /**
     * 业务主键
     */
    private String businessKey;

    /**
     * 业务标题
     */
    private String businessTitle;

    /**
     * 发起人ID
     */
    private String initiatorId;

    /**
     * 发起人姓名
     */
    private String initiatorName;

    /**
     * 流程状态：RUNNING-运行中, COMPLETED-已完成, REJECTED-已拒绝
     */
    private String status;

    /**
     * 开始时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;

    /**
     * 当前节点名称
     */
    private String currentNodeName;

    /**
     * 流程变量
     */
    private String formData;
}
