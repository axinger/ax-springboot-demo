package com.github.axinger.service;

import com.github.axinger.dto.ComplaintDTO;
import lombok.extern.slf4j.Slf4j;
import org.flowable.cmmn.api.*;
import org.flowable.cmmn.api.history.HistoricCaseInstanceQuery;
import org.flowable.cmmn.api.repository.CaseDefinition;
import org.flowable.cmmn.api.repository.CaseDefinitionQuery;
import org.flowable.cmmn.api.runtime.CaseInstance;
import org.flowable.cmmn.api.runtime.CaseInstanceQuery;
import org.flowable.cmmn.api.runtime.PlanItemInstance;
import org.flowable.cmmn.api.runtime.PlanItemInstanceQuery;
import org.flowable.task.api.Task;
import org.flowable.task.api.TaskQuery;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 客户投诉案例服务
 *
 * 演示 CMMN 案例管理的核心操作:
 * 1. 创建案例实例
 * 2. 查询案例状态
 * 3. 查询计划项实例 (PlanItemInstance)
 * 4. 完成任务
 * 5. 手动触发任务
 */
@Service
@Transactional
@Slf4j
public class ComplaintCaseService {

    @Autowired
    private CmmnRuntimeService cmmnRuntimeService;

    @Autowired
    private CmmnTaskService cmmnTaskService;

    @Autowired
    private CmmnRepositoryService cmmnRepositoryService;

    @Autowired
    private CmmnHistoryService cmmnHistoryService;

    /**
     * 创建客户投诉案例
     */
    public CaseInstance createComplaintCase(ComplaintDTO dto) {
        // 准备案例变量
        Map<String, Object> variables = new HashMap<>();
        variables.put("customerName", dto.getCustomerName());
        variables.put("complaintDetails", dto.getComplaintDetails());
        variables.put("severity", dto.getSeverity());
        variables.put("initiator", dto.getInitiator());

        log.info("创建客户投诉案例 - 客户: {}, 严重程度: {}", dto.getCustomerName(), dto.getSeverity());

        // 创建案例实例
        CaseInstance caseInstance = cmmnRuntimeService
                .createCaseInstanceBuilder()
                .caseDefinitionKey("customerComplaintCase")
                .businessKey("COMPLAINT-" + System.currentTimeMillis())
                .variables(variables)
                .start();

        log.info("案例已创建 - caseInstanceId: {}, caseDefinitionId: {}",
                caseInstance.getId(), caseInstance.getCaseDefinitionId());

        return caseInstance;
    }

    /**
     * 查询案例实例列表
     */
    public List<Map<String, Object>> listCaseInstances(boolean onlyActive) {
        CaseInstanceQuery query = cmmnRuntimeService.createCaseInstanceQuery();
        if (!onlyActive) {
            query = query; // 默认查询活跃的
        }

        List<CaseInstance> instances = query.orderByStartTime().desc().list();

        return instances.stream().map(instance -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", instance.getId());
            map.put("caseDefinitionId", instance.getCaseDefinitionId());
            map.put("businessKey", instance.getBusinessKey());
            map.put("startTime", instance.getStartTime());
            map.put("state", instance.getState());

            // 获取案例变量
            Map<String, Object> caseVariables = cmmnRuntimeService.getVariables(instance.getId());
            map.put("customerName", caseVariables.get("customerName"));
            map.put("severity", caseVariables.get("severity"));

            return map;
        }).collect(Collectors.toList());
    }

    /**
     * 查询案例的计划项实例 (展示 CMMN 的动态特性)
     *
     * PlanItemInstance 是 CMMN 的核心概念，代表案例中每个计划项的运行状态
     */
    public List<Map<String, Object>> listPlanItemInstances(String caseInstanceId) {
        PlanItemInstanceQuery query = cmmnRuntimeService.createPlanItemInstanceQuery()
                .caseInstanceId(caseInstanceId)
                .orderByName()
                .asc();

        List<PlanItemInstance> planItems = query.list();

        return planItems.stream().map(item -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", item.getId());
            map.put("name", item.getName());
            map.put("planItemDefinitionId", item.getPlanItemDefinitionId());
            map.put("state", item.getState()); // Available, Active, Completed, Terminated
            map.put("type", item.getPlanItemDefinitionType()); // HumanTask, Stage, Milestone, etc.
            map.put("startTime", item.getStartTime());
            map.put("createTime", item.getCreateTime());
            map.put("completedTime", item.getCompletedTime());
            return map;
        }).collect(Collectors.toList());
    }

    /**
     * 查询案例的里程碑完成情况
     */
    public List<Map<String, Object>> listMilestones(String caseInstanceId) {
        PlanItemInstanceQuery query = cmmnRuntimeService.createPlanItemInstanceQuery()
                .caseInstanceId(caseInstanceId)
                .planItemDefinitionType("milestone")
                .orderByName()
                .asc();

        List<PlanItemInstance> milestones = query.list();

        return milestones.stream().map(item -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", item.getId());
            map.put("name", item.getName());
            map.put("state", item.getState());
            map.put("reached", "Completed".equals(item.getState()));
            map.put("startTime", item.getStartTime());
            return map;
        }).collect(Collectors.toList());
    }

    /**
     * 查询用户待办任务
     */
    public List<Map<String, Object>> getTodoTasks(String userId) {
        TaskQuery query = cmmnTaskService.createTaskQuery()
                .taskAssignee(userId)
                .orderByTaskCreateTime()
                .desc();

        List<Task> tasks = query.list();

        return tasks.stream().map(task -> {
            Map<String, Object> map = new HashMap<>();
            map.put("taskId", task.getId());
            map.put("taskName", task.getName());
            map.put("caseInstanceId", task.getScopeId());
            map.put("assignee", task.getAssignee());
            map.put("createTime", task.getCreateTime());
            map.put("description", task.getDescription());

            // 获取案例变量
            Map<String, Object> caseVariables = cmmnRuntimeService.getVariables(task.getScopeId());
            map.put("customerName", caseVariables.get("customerName"));
            map.put("severity", caseVariables.get("severity"));

            return map;
        }).collect(Collectors.toList());
    }

    /**
     * 完成任务
     */
    public void completeTask(String taskId, Map<String, Object> variables) {
        cmmnTaskService.complete(taskId, variables);
        log.info("任务已完成 - taskId: {}, variables: {}", taskId, variables);
    }

    /**
     * 手动触发计划项 (CMMN 特性: 人工决定何时执行)
     *
     * 这是 CMMN 与 BPMN 的关键区别:
     * - BPMN: 流程自动流转
     * - CMMN: 可以手动触发可用任务
     */
    public void triggerPlanItem(String planItemInstanceId) {
        cmmnRuntimeService.triggerPlanItemInstance(planItemInstanceId);
        log.info("计划项已触发 - planItemInstanceId: {}", planItemInstanceId);
    }

    /**
     * 启用计划项 (从 Available 变为 Active)
     */
    public void enablePlanItem(String planItemInstanceId) {
        cmmnRuntimeService.startPlanItemInstance(planItemInstanceId);
        log.info("计划项已启用 - planItemInstanceId: {}", planItemInstanceId);
    }

    /**
     * 终止计划项
     */
    public void terminatePlanItem(String planItemInstanceId) {
        cmmnRuntimeService.terminatePlanItemInstance(planItemInstanceId);
        log.info("计划项已终止 - planItemInstanceId: {}", planItemInstanceId);
    }

    /**
     * 终止案例
     */
    public void terminateCase(String caseInstanceId) {
        cmmnRuntimeService.terminateCaseInstance(caseInstanceId);
        log.info("案例已终止 - caseInstanceId: {}", caseInstanceId);
    }

    /**
     * 查询案例定义
     */
    public List<Map<String, Object>> listCaseDefinitions() {
        CaseDefinitionQuery query = cmmnRepositoryService.createCaseDefinitionQuery()
                .latestVersion()
                .orderByCaseDefinitionName()
                .asc();

        List<CaseDefinition> definitions = query.list();

        return definitions.stream().map(def -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", def.getId());
            map.put("key", def.getKey());
            map.put("name", def.getName());
            map.put("version", def.getVersion());
            map.put("deploymentId", def.getDeploymentId());
            return map;
        }).collect(Collectors.toList());
    }

    /**
     * 查询历史案例
     */
    public List<Map<String, Object>> listHistoricCases() {
        HistoricCaseInstanceQuery query = cmmnHistoryService.createHistoricCaseInstanceQuery()
                .orderByEndTime()
                .desc();

        List<org.flowable.cmmn.api.history.HistoricCaseInstance> cases = query.list();

        return cases.stream().map(c -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", c.getId());
            map.put("caseDefinitionId", c.getCaseDefinitionId());
            map.put("businessKey", c.getBusinessKey());
            map.put("startTime", c.getStartTime());
            map.put("endTime", c.getEndTime());
            map.put("state", c.getState());
            return map;
        }).collect(Collectors.toList());
    }
}
