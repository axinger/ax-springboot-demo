package com.github.axinger.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 任务视图对象
 *
 * @author xing
 */
@Data
public class TaskVO {

    /**
     * 任务ID
     */
    private String id;

    /**
     * 任务名称
     */
    private String name;

    /**
     * 任务描述
     */
    private String description;

    /**
     * 任务优先级
     */
    private Integer priority;

    /**
     * 任务负责人
     */
    private String assignee;

    /**
     * 负责人姓名
     */
    private String assigneeName;

    /**
     * 流程实例ID
     */
    private String processInstanceId;

    /**
     * 流程定义ID
     */
    private String processDefinitionId;

    /**
     * 流程定义名称
     */
    private String processDefinitionName;

    /**
     * 流程定义KEY
     */
    private String processDefinitionKey;

    /**
     * 业务主键
     */
    private String businessKey;

    /**
     * 业务标题
     */
    private String businessTitle;

    /**
     * 任务节点KEY
     */
    private String taskDefinitionKey;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    /**
     * 签收时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime claimTime;

    /**
     * 到期时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime dueDate;

    /**
     * 流程发起人
     */
    private String initiator;

    /**
     * 发起人姓名
     */
    private String initiatorName;

    /**
     * 流程变量
     */
    private Map<String, Object> variables;
}
