package com.github.axinger.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 流程定义视图对象
 *
 * @author xing
 */
@Data
public class ProcessDefinitionVO {

    /**
     * 流程定义ID
     */
    private String id;

    /**
     * 流程定义KEY
     */
    private String key;

    /**
     * 流程名称
     */
    private String name;

    /**
     * 流程描述
     */
    private String description;

    /**
     * 流程版本
     */
    private Integer version;

    /**
     * 流程分类
     */
    private String category;

    /**
     * 部署ID
     */
    private String deploymentId;

    /**
     * 是否激活
     */
    private Integer active;

    /**
     * 部署时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime deploymentTime;

    /**
     * 是否可启动
     */
    private Boolean startable;
}
