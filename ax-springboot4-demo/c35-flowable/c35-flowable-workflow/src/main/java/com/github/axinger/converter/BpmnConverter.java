package com.github.axinger.converter;

import com.github.axinger.dto.FlowDesignJson;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringWriter;
import java.util.*;

/**
 * BPMN 转换器
 * 将前端流程设计JSON转换为Flowable可执行的BPMN 2.0 XML
 *
 * @author xing
 */
@Slf4j
@Component
public class BpmnConverter {

    private static final String BPMN_NAMESPACE = "http://www.omg.org/spec/BPMN/20100524/MODEL";
    private static final String FLOWABLE_NAMESPACE = "http://flowable.org/bpmn";

    /**
     * 将流程设计JSON转换为BPMN XML
     *
     * @param designJson 流程设计JSON
     * @return BPMN 2.0 XML字符串
     */
    public String convertToJson(FlowDesignJson designJson) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.newDocument();

            // 创建根元素
            Element definitions = doc.createElementNS(BPMN_NAMESPACE, "bpmn:definitions");
            definitions.setAttribute("xmlns:bpmn", BPMN_NAMESPACE);
            definitions.setAttribute("xmlns:flowable", FLOWABLE_NAMESPACE);
            definitions.setAttribute("xmlns:xsi", "http://www.w3.org/2001/XMLSchema-instance");
            definitions.setAttribute("targetNamespace", "http://flowable.org/test");
            doc.appendChild(definitions);

            // 创建流程元素
            Element process = doc.createElement("bpmn:process");
            process.setAttribute("id", designJson.getProcessKey());
            process.setAttribute("name", designJson.getProcessName());
            process.setAttribute("isExecutable", "true");

            if (designJson.getDescription() != null) {
                process.setAttribute("documentation", designJson.getDescription());
            }

            definitions.appendChild(process);

            // 处理节点
            if (designJson.getNodes() != null) {
                for (FlowDesignJson.FlowNode node : designJson.getNodes()) {
                    Element element = createNodeElement(doc, node);
                    if (element != null) {
                        process.appendChild(element);
                    }
                }
            }

            // 处理连线
            if (designJson.getEdges() != null) {
                for (FlowDesignJson.FlowEdge edge : designJson.getEdges()) {
                    Element sequenceFlow = createSequenceFlowElement(doc, edge, designJson);
                    if (sequenceFlow != null) {
                        process.appendChild(sequenceFlow);
                    }
                }
            }

            // 转换为字符串
            TransformerFactory transformerFactory = TransformerFactory.newInstance();
            Transformer transformer = transformerFactory.newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");

            StringWriter writer = new StringWriter();
            transformer.transform(new DOMSource(doc), new StreamResult(writer));

            return writer.toString();

        } catch (Exception e) {
            log.error("转换BPMN XML失败", e);
            throw new RuntimeException("转换BPMN XML失败: " + e.getMessage(), e);
        }
    }

    /**
     * 创建节点元素
     */
    private Element createNodeElement(Document doc, FlowDesignJson.FlowNode node) {
        return switch (node.getType()) {
            case "start" -> createStartEvent(doc, node);
            case "end" -> createEndEvent(doc, node);
            case "approval" -> createUserTask(doc, node);
            case "condition" -> createExclusiveGateway(doc, node);
            case "cc" -> createServiceTask(doc, node);
            default -> {
                log.warn("未知节点类型: {}", node.getType());
                yield null;
            }
        };
    }

    /**
     * 创建开始事件
     */
    private Element createStartEvent(Document doc, FlowDesignJson.FlowNode node) {
        Element startEvent = doc.createElement("bpmn:startEvent");
        startEvent.setAttribute("id", node.getId());
        startEvent.setAttribute("name", node.getLabel() != null ? node.getLabel() : "开始");
        return startEvent;
    }

    /**
     * 创建结束事件
     */
    private Element createEndEvent(Document doc, FlowDesignJson.FlowNode node) {
        Element endEvent = doc.createElement("bpmn:endEvent");
        endEvent.setAttribute("id", node.getId());
        endEvent.setAttribute("name", node.getLabel() != null ? node.getLabel() : "结束");
        return endEvent;
    }

    /**
     * 创建用户任务（审批节点）
     */
    private Element createUserTask(Document doc, FlowDesignJson.FlowNode node) {
        Element userTask = doc.createElement("bpmn:userTask");
        userTask.setAttribute("id", node.getId());
        userTask.setAttribute("name", node.getLabel() != null ? node.getLabel() : "审批");

        // 设置审批人
        if (node.getProperties() != null) {
            FlowDesignJson.NodeProperties props = node.getProperties();

            // 根据审批人类型设置
            String assigneeType = props.getAssigneeType();
            Object assigneeValue = props.getAssigneeValue();

            if ("user".equals(assigneeType) && assigneeValue != null) {
                // 指定用户
                userTask.setAttribute("flowable:assignee", assigneeValue.toString());
            } else if ("role".equals(assigneeType) && assigneeValue != null) {
                // 角色（candidateGroups）
                userTask.setAttribute("flowable:candidateGroups", assigneeValue.toString());
            } else if ("department".equals(assigneeType) && assigneeValue != null) {
                // 部门
                userTask.setAttribute("flowable:candidateGroups", "DEPT_" + assigneeValue);
            } else if ("initiator_supervisor".equals(assigneeType)) {
                // 发起人上级 - 使用任务监听器动态设置
                addTaskListener(userTask, doc, "create",
                        "com.github.axinger.listener.AssigneeAutoSetListener");
            } else if ("custom".equals(assigneeType) && assigneeValue != null) {
                // 自定义审批人（从流程变量获取）
                userTask.setAttribute("flowable:assignee", "${" + assigneeValue + "}");
            }

            // 设置审批类型（会签/或签）
            String approvalType = props.getApprovalType();
            if ("and".equals(approvalType)) {
                // 会签（所有审批人都同意）
                addMultiInstanceCharacteristics(userTask, doc, false, "${approverList}", "approver");
            } else if ("or".equals(approvalType)) {
                // 或签（一人同意即可）
                addMultiInstanceCharacteristics(userTask, doc, false, "${approverList}", "approver");
                addCompletionCondition(userTask, doc, "${nrOfCompletedInstances/nrOfInstances >= 1}");
            } else if ("sequential".equals(approvalType)) {
                // 依次审批
                addMultiInstanceCharacteristics(userTask, doc, true, "${approverList}", "approver");
            }
        }

        return userTask;
    }

    /**
     * 创建排他网关（条件分支）
     */
    private Element createExclusiveGateway(Document doc, FlowDesignJson.FlowNode node) {
        Element gateway = doc.createElement("bpmn:exclusiveGateway");
        gateway.setAttribute("id", node.getId());
        gateway.setAttribute("name", node.getLabel() != null ? node.getLabel() : "条件判断");
        return gateway;
    }

    /**
     * 创建服务任务（抄送）
     */
    private Element createServiceTask(Document doc, FlowDesignJson.FlowNode node) {
        Element serviceTask = doc.createElement("bpmn:serviceTask");
        serviceTask.setAttribute("id", node.getId());
        serviceTask.setAttribute("name", node.getLabel() != null ? node.getLabel() : "抄送");
        serviceTask.setAttribute("flowable:class", "com.github.axinger.listener.CcNotificationListener");
        return serviceTask;
    }

    /**
     * 创建顺序流（连线）
     */
    private Element createSequenceFlowElement(Document doc, FlowDesignJson.FlowEdge edge,
                                               FlowDesignJson designJson) {
        Element sequenceFlow = doc.createElement("bpmn:sequenceFlow");
        sequenceFlow.setAttribute("id", edge.getId());
        sequenceFlow.setAttribute("sourceRef", edge.getSourceNodeId());
        sequenceFlow.setAttribute("targetRef", edge.getTargetNodeId());

        if (edge.getLabel() != null) {
            sequenceFlow.setAttribute("name", edge.getLabel());
        }

        // 添加条件表达式
        if (edge.getConditionExpression() != null) {
            Element conditionExpression = doc.createElement("bpmn:conditionExpression");
            conditionExpression.setAttribute("xsi:type", "bpmn:tFormalExpression");
            conditionExpression.setTextContent(edge.getConditionExpression());
            sequenceFlow.appendChild(conditionExpression);
        }

        return sequenceFlow;
    }

    /**
     * 添加任务监听器
     */
    private void addTaskListener(Element userTask, Document doc, String event, String listenerClass) {
        Element extensionElements = getOrCreateExtensionElements(userTask, doc);
        Element taskListener = doc.createElement("flowable:taskListener");
        taskListener.setAttribute("event", event);
        taskListener.setAttribute("class", listenerClass);
        extensionElements.appendChild(taskListener);
    }

    /**
     * 添加多实例特性（会签/或签）
     */
    private void addMultiInstanceCharacteristics(Element userTask, Document doc,
                                                   boolean isSequential, String collection,
                                                   String elementVariable) {
        Element extensionElements = getOrCreateExtensionElements(userTask, doc);
        Element multiInstance = doc.createElement("bpmn:multiInstanceLoopCharacteristics");
        multiInstance.setAttribute("isSequential", String.valueOf(isSequential));
        multiInstance.setAttribute("flowable:collection", collection);
        multiInstance.setAttribute("flowable:elementVariable", elementVariable);
        extensionElements.appendChild(multiInstance);
    }

    /**
     * 添加完成条件（或签用）
     */
    private void addCompletionCondition(Element userTask, Document doc, String condition) {
        Element extensionElements = getOrCreateExtensionElements(userTask, doc);
        // 查找多实例元素
        Element multiInstance = null;
        for (int i = 0; i < extensionElements.getChildNodes().getLength(); i++) {
            if (extensionElements.getChildNodes().item(i) instanceof Element elem
                    && "multiInstanceLoopCharacteristics".equals(elem.getLocalName())) {
                multiInstance = elem;
                break;
            }
        }
        if (multiInstance != null) {
            Element completionCondition = doc.createElement("bpmn:completionCondition");
            completionCondition.setTextContent(condition);
            multiInstance.appendChild(completionCondition);
        }
    }

    /**
     * 获取或创建扩展元素
     */
    private Element getOrCreateExtensionElements(Element parent, Document doc) {
        for (int i = 0; i < parent.getChildNodes().getLength(); i++) {
            if (parent.getChildNodes().item(i) instanceof Element elem
                    && "extensionElements".equals(elem.getLocalName())) {
                return elem;
            }
        }
        Element extensionElements = doc.createElement("bpmn:extensionElements");
        parent.appendChild(extensionElements);
        return extensionElements;
    }
}
