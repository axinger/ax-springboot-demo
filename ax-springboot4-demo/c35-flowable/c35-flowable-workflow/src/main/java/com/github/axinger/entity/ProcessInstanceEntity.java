package com.github.axinger.entity;

import com.axing.common.mybatis.entity.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.SuperBuilder;

/**
 * 流程实例业务实体
 * 存储流程实例关联的业务数据
 *
 * @author xing
 */
@Data
@EqualsAndHashCode(callSuper = true)
@SuperBuilder
@TableName("wf_process_instance")
public class ProcessInstanceEntity extends BaseEntity {

    /**
     * Flowable 流程实例ID
     */
    private String processInstanceId;

    /**
     * 流程定义KEY
     */
    private String processDefinitionKey;

    /**
     * 流程定义名称
     */
    private String processDefinitionName;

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
     * 流程状态：RUNNING-运行中, COMPLETED-已完成, REJECTED-已拒绝, CANCELED-已取消
     */
    private String status;

    /**
     * 流程变量JSON
     */
    private String formData;

    /**
     * 当前节点名称
     */
    private String currentNodeName;

    /**
     * 当前节点ID
     */
    private String currentNodeId;
}
