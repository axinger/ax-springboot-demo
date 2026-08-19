package com.github.axinger.entity;

import com.axing.common.mybatis.entity.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.SuperBuilder;

/**
 * 流程定义扩展实体
 * 存储流程定义的扩展信息
 *
 * @author xing
 */
@Data
@EqualsAndHashCode(callSuper = true)
@SuperBuilder
@TableName("wf_process_definition")
public class ProcessDefinitionEntity extends BaseEntity {

    /**
     * Flowable 流程定义ID
     */
    private String processDefinitionId;

    /**
     * 流程定义KEY
     */
    private String processDefinitionKey;

    /**
     * 流程定义名称
     */
    private String name;

    /**
     * 流程版本
     */
    private Integer version;

    /**
     * 流程描述
     */
    private String description;

    /**
     * 流程分类
     */
    private String category;

    /**
     * 流程设计JSON数据
     */
    private String designJson;

    /**
     * BPMN XML内容
     */
    private String bpmnXml;

    /**
     * 是否激活
     */
    private Integer active;

    /**
     * 部署ID
     */
    private String deploymentId;
}
