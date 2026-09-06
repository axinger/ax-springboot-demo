package com.github.axinger.controller;

import com.github.axinger.dto.ComplaintDTO;
import com.github.axinger.service.ComplaintCaseService;
import lombok.extern.slf4j.Slf4j;
import org.flowable.cmmn.api.runtime.CaseInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 客户投诉案例 REST API
 *
 * 演示 CMMN 案例管理的核心操作
 */
@RestController
@RequestMapping("/api/complaint-cmmn")
@Slf4j
public class ComplaintCaseController {

    @Autowired
    private ComplaintCaseService complaintCaseService;

    /**
     * 创建客户投诉案例
     *
     * POST /api/complaint-cmmn/create
     * {
     *   "customerName": "张三",
     *   "complaintDetails": "产品质量问题",
     *   "severity": "严重",
     *   "initiator": "e001"
     * }
     */
    @PostMapping("/create")
    public Map<String, Object> createCase(@RequestBody ComplaintDTO dto) {
        CaseInstance caseInstance = complaintCaseService.createComplaintCase(dto);

        Map<String, Object> result = new HashMap<>();
        result.put("caseInstanceId", caseInstance.getId());
        result.put("caseDefinitionId", caseInstance.getCaseDefinitionId());
        result.put("businessKey", caseInstance.getBusinessKey());
        result.put("message", "投诉案例已创建，系统将根据严重程度自动规划处理流程");
        return result;
    }

    /**
     * 查询案例列表
     *
     * GET /api/complaint-cmmn/cases
     */
    @GetMapping("/cases")
    public List<Map<String, Object>> listCases() {
        return complaintCaseService.listCaseInstances(true);
    }

    /**
     * 查询案例的计划项实例 (展示 CMMN 动态特性)
     *
     * GET /api/complaint-cmmn/plan-items?caseInstanceId=xxx
     */
    @GetMapping("/plan-items")
    public List<Map<String, Object>> listPlanItems(@RequestParam String caseInstanceId) {
        return complaintCaseService.listPlanItemInstances(caseInstanceId);
    }

    /**
     * 查询案例的里程碑完成情况
     *
     * GET /api/complaint-cmmn/milestones?caseInstanceId=xxx
     */
    @GetMapping("/milestones")
    public List<Map<String, Object>> listMilestones(@RequestParam String caseInstanceId) {
        return complaintCaseService.listMilestones(caseInstanceId);
    }

    /**
     * 查询用户待办任务
     *
     * GET /api/complaint-cmmn/tasks?userId=customerServiceManager
     */
    @GetMapping("/tasks")
    public List<Map<String, Object>> getTodoTasks(@RequestParam String userId) {
        return complaintCaseService.getTodoTasks(userId);
    }

    /**
     * 完成任务
     *
     * POST /api/complaint-cmmn/complete-task
     * {
     *   "taskId": "xxx",
     *   "variables": {"assignedAgent": "agent01"}
     * }
     */
    @PostMapping("/complete-task")
    public Map<String, Object> completeTask(@RequestBody Map<String, Object> params) {
        String taskId = (String) params.get("taskId");
        @SuppressWarnings("unchecked")
        Map<String, Object> variables = (Map<String, Object>) params.get("variables");
        if (variables == null) {
            variables = new HashMap<>();
        }

        complaintCaseService.completeTask(taskId, variables);

        Map<String, Object> result = new HashMap<>();
        result.put("message", "任务已完成");
        result.put("taskId", taskId);
        return result;
    }

    /**
     * 手动触发计划项 (CMMN 特性)
     *
     * POST /api/complaint-cmmn/trigger-plan-item
     * {
     *   "planItemInstanceId": "xxx"
     * }
     */
    @PostMapping("/trigger-plan-item")
    public Map<String, Object> triggerPlanItem(@RequestBody Map<String, Object> params) {
        String planItemInstanceId = (String) params.get("planItemInstanceId");

        complaintCaseService.triggerPlanItem(planItemInstanceId);

        Map<String, Object> result = new HashMap<>();
        result.put("message", "计划项已手动触发");
        result.put("planItemInstanceId", planItemInstanceId);
        return result;
    }

    /**
     * 启用计划项
     *
     * POST /api/complaint-cmmn/enable-plan-item
     * {
     *   "planItemInstanceId": "xxx"
     * }
     */
    @PostMapping("/enable-plan-item")
    public Map<String, Object> enablePlanItem(@RequestBody Map<String, Object> params) {
        String planItemInstanceId = (String) params.get("planItemInstanceId");

        complaintCaseService.enablePlanItem(planItemInstanceId);

        Map<String, Object> result = new HashMap<>();
        result.put("message", "计划项已启用");
        result.put("planItemInstanceId", planItemInstanceId);
        return result;
    }

    /**
     * 终止案例
     *
     * POST /api/complaint-cmmn/terminate
     * {
     *   "caseInstanceId": "xxx"
     * }
     */
    @PostMapping("/terminate")
    public Map<String, Object> terminateCase(@RequestBody Map<String, Object> params) {
        String caseInstanceId = (String) params.get("caseInstanceId");

        complaintCaseService.terminateCase(caseInstanceId);

        Map<String, Object> result = new HashMap<>();
        result.put("message", "案例已终止");
        result.put("caseInstanceId", caseInstanceId);
        return result;
    }

    /**
     * 查询案例定义
     *
     * GET /api/complaint-cmmn/case-definitions
     */
    @GetMapping("/case-definitions")
    public List<Map<String, Object>> listCaseDefinitions() {
        return complaintCaseService.listCaseDefinitions();
    }

    /**
     * 查询历史案例
     *
     * GET /api/complaint-cmmn/historic-cases
     */
    @GetMapping("/historic-cases")
    public List<Map<String, Object>> listHistoricCases() {
        return complaintCaseService.listHistoricCases();
    }
}
