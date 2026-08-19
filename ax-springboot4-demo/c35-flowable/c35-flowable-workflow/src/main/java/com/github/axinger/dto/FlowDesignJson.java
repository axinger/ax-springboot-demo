package com.github.axinger.dto;

import lombok.Data;

import java.util.List;

/**
 * 流程设计JSON
 * 前端流程设计器输出的数据结构
 *
 * @author xing
 */
@Data
public class FlowDesignJson {

    /**
     * 流程KEY
     */
    private String processKey;

    /**
     * 流程名称
     */
    private String processName;

    /**
     * 流程描述
     */
    private String description;

    /**
     * 流程分类
     */
    private String category;

    /**
     * 节点列表
     */
    private List<FlowNode> nodes;

    /**
     * 连线列表
     */
    private List<FlowEdge> edges;

    /**
     * 流程节点
     */
    @Data
    public static class FlowNode {
        /**
         * 节点ID
         */
        private String id;

        /**
         * 节点类型：start-开始, approval-审批, condition-条件, cc-抄送, end-结束
         */
        private String type;

        /**
         * 节点名称
         */
        private String label;

        /**
         * 节点属性
         */
        private NodeProperties properties;
    }

    /**
     * 节点属性
     */
    @Data
    public static class NodeProperties {
        /**
         * 审批人类型：role-角色, user-用户, department-部门, initiator_supervisor-发起人上级, custom-自定义
         */
        private String assigneeType;

        /**
         * 审批人值（角色ID/用户ID/部门ID）
         */
        private Object assigneeValue;

        /**
         * 审批类型：or-或签, and-会签, sequential-依次审批
         */
        private String approvalType;

        /**
         * 表单权限
         */
        private java.util.Map<String, String> formPermissions;
    }

    /**
     * 流程连线
     */
    @Data
    public static class FlowEdge {
        /**
         * 连线ID
         */
        private String id;

        /**
         * 源节点ID
         */
        private String sourceNodeId;

        /**
         * 目标节点ID
         */
        private String targetNodeId;

        /**
         * 连线名称（条件表达式显示名）
         */
        private String label;

        /**
         * 条件表达式
         */
        private String conditionExpression;
    }
}
