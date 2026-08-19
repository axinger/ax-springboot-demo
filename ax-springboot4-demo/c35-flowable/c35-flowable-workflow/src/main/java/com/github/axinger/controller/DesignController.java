package com.github.axinger.controller;

import com.axing.common.response.dto.Result;
import com.github.axinger.dto.FlowDesignJson;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 流程设计控制器
 * 提供流程设计相关的辅助接口
 *
 * @author xing
 */
@Slf4j
@RestController
@RequestMapping("/api/workflow/design")
@Tag(name = "流程设计", description = "流程设计辅助接口")
public class DesignController {

    /**
     * 获取示例流程设计JSON
     */
    @GetMapping("/sample")
    @Operation(summary = "获取示例流程设计JSON")
    public Result<FlowDesignJson> getSampleDesign() {
        FlowDesignJson design = new FlowDesignJson();
        design.setProcessKey("expense_approval");
        design.setProcessName("费用报销审批");
        design.setDescription("费用报销审批流程，根据金额大小走不同审批路径");
        design.setCategory("finance");

        // 节点
        List<FlowDesignJson.FlowNode> nodes = new ArrayList<>();

        // 开始节点
        FlowDesignJson.FlowNode startNode = new FlowDesignJson.FlowNode();
        startNode.setId("startEvent");
        startNode.setType("start");
        startNode.setLabel("开始");
        nodes.add(startNode);

        // 部门经理审批
        FlowDesignJson.FlowNode managerNode = new FlowDesignJson.FlowNode();
        managerNode.setId("managerApproval");
        managerNode.setType("approval");
        managerNode.setLabel("部门经理审批");
        FlowDesignJson.NodeProperties managerProps = new FlowDesignJson.NodeProperties();
        managerProps.setAssigneeType("initiator_supervisor");
        managerProps.setApprovalType("or");
        managerNode.setProperties(managerProps);
        nodes.add(managerNode);

        // 条件判断
        FlowDesignJson.FlowNode conditionNode = new FlowDesignJson.FlowNode();
        conditionNode.setId("amountGateway");
        conditionNode.setType("condition");
        conditionNode.setLabel("金额判断");
        nodes.add(conditionNode);

        // 财务审批（金额>=5000）
        FlowDesignJson.FlowNode financeNode = new FlowDesignJson.FlowNode();
        financeNode.setId("financeApproval");
        financeNode.setType("approval");
        financeNode.setLabel("财务审批");
        FlowDesignJson.NodeProperties financeProps = new FlowDesignJson.NodeProperties();
        financeProps.setAssigneeType("role");
        financeProps.setAssigneeValue("ROLE_finance");
        financeProps.setApprovalType("or");
        financeNode.setProperties(financeProps);
        nodes.add(financeNode);

        // 总经理审批（金额>=50000）
        FlowDesignJson.FlowNode ceoNode = new FlowDesignJson.FlowNode();
        ceoNode.setId("ceoApproval");
        ceoNode.setType("approval");
        ceoNode.setLabel("总经理审批");
        FlowDesignJson.NodeProperties ceoProps = new FlowDesignJson.NodeProperties();
        ceoProps.setAssigneeType("role");
        ceoProps.setAssigneeValue("ROLE_ceo");
        ceoProps.setApprovalType("or");
        ceoNode.setProperties(ceoProps);
        nodes.add(ceoNode);

        // 结束节点
        FlowDesignJson.FlowNode endNode = new FlowDesignJson.FlowNode();
        endNode.setId("endEvent");
        endNode.setType("end");
        endNode.setLabel("结束");
        nodes.add(endNode);

        design.setNodes(nodes);

        // 连线
        List<FlowDesignJson.FlowEdge> edges = new ArrayList<>();

        edges.add(createEdge("flow1", "startEvent", "managerApproval", null));
        edges.add(createEdge("flow2", "managerApproval", "amountGateway", null));
        edges.add(createEdge("flow3", "amountGateway", "financeApproval", "${amount >= 5000 && amount < 50000}"));
        edges.add(createEdge("flow4", "amountGateway", "ceoApproval", "${amount >= 50000}"));
        edges.add(createEdge("flow5", "amountGateway", "endEvent", "${amount < 5000}"));
        edges.add(createEdge("flow6", "financeApproval", "endEvent", null));
        edges.add(createEdge("flow7", "ceoApproval", "endEvent", null));

        design.setEdges(edges);

        return Result.ok(design);
    }

    /**
     * 获取请假流程示例
     */
    @GetMapping("/sample/leave")
    @Operation(summary = "获取请假流程示例")
    public Result<FlowDesignJson> getLeaveSampleDesign() {
        FlowDesignJson design = new FlowDesignJson();
        design.setProcessKey("leave_approval");
        design.setProcessName("请假审批");
        design.setDescription("请假审批流程");
        design.setCategory("hr");

        List<FlowDesignJson.FlowNode> nodes = new ArrayList<>();
        nodes.add(createNode("startEvent", "start", "开始"));
        nodes.add(createApprovalNode("managerApproval", "直接上级审批", "initiator_supervisor", "or"));
        nodes.add(createApprovalNode("hrApproval", "HR备案", "role", "or", "ROLE_hr"));
        nodes.add(createNode("endEvent", "end", "结束"));
        design.setNodes(nodes);

        List<FlowDesignJson.FlowEdge> edges = new ArrayList<>();
        edges.add(createEdge("flow1", "startEvent", "managerApproval", null));
        edges.add(createEdge("flow2", "managerApproval", "hrApproval", null));
        edges.add(createEdge("flow3", "hrApproval", "endEvent", null));
        design.setEdges(edges);

        return Result.ok(design);
    }

    /**
     * 获取会签流程示例
     */
    @GetMapping("/sample/countersign")
    @Operation(summary = "获取会签流程示例")
    public Result<FlowDesignJson> getCountersignSampleDesign() {
        FlowDesignJson design = new FlowDesignJson();
        design.setProcessKey("countersign_approval");
        design.setProcessName("项目立项会签");
        design.setDescription("需要多部门会签的审批流程");
        design.setCategory("project");

        List<FlowDesignJson.FlowNode> nodes = new ArrayList<>();
        nodes.add(createNode("startEvent", "start", "开始"));

        FlowDesignJson.FlowNode countersignNode = new FlowDesignJson.FlowNode();
        countersignNode.setId("countersignTask");
        countersignNode.setType("approval");
        countersignNode.setLabel("多部门会签");
        FlowDesignJson.NodeProperties countersignProps = new FlowDesignJson.NodeProperties();
        countersignProps.setAssigneeType("custom");
        countersignProps.setAssigneeValue("approverList");
        countersignProps.setApprovalType("and");
        countersignNode.setProperties(countersignProps);
        nodes.add(countersignNode);

        nodes.add(createNode("endEvent", "end", "结束"));
        design.setNodes(nodes);

        List<FlowDesignJson.FlowEdge> edges = new ArrayList<>();
        edges.add(createEdge("flow1", "startEvent", "countersignTask", null));
        edges.add(createEdge("flow2", "countersignTask", "endEvent", null));
        design.setEdges(edges);

        return Result.ok(design);
    }

    private FlowDesignJson.FlowNode createNode(String id, String type, String label) {
        FlowDesignJson.FlowNode node = new FlowDesignJson.FlowNode();
        node.setId(id);
        node.setType(type);
        node.setLabel(label);
        return node;
    }

    private FlowDesignJson.FlowNode createApprovalNode(String id, String label,
                                                         String assigneeType, String approvalType) {
        return createApprovalNode(id, label, assigneeType, approvalType, null);
    }

    private FlowDesignJson.FlowNode createApprovalNode(String id, String label,
                                                         String assigneeType, String approvalType,
                                                         String assigneeValue) {
        FlowDesignJson.FlowNode node = new FlowDesignJson.FlowNode();
        node.setId(id);
        node.setType("approval");
        node.setLabel(label);
        FlowDesignJson.NodeProperties props = new FlowDesignJson.NodeProperties();
        props.setAssigneeType(assigneeType);
        props.setApprovalType(approvalType);
        if (assigneeValue != null) {
            props.setAssigneeValue(assigneeValue);
        }
        node.setProperties(props);
        return node;
    }

    private FlowDesignJson.FlowEdge createEdge(String id, String source, String target, String condition) {
        FlowDesignJson.FlowEdge edge = new FlowDesignJson.FlowEdge();
        edge.setId(id);
        edge.setSourceNodeId(source);
        edge.setTargetNodeId(target);
        edge.setConditionExpression(condition);
        return edge;
    }
}
