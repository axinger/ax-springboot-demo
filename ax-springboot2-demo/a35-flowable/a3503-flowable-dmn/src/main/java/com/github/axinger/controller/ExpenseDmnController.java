package com.github.axinger.controller;

import com.github.axinger.dto.ExpenseApplyDTO;
import com.github.axinger.service.DmnDecisionService;
import com.github.axinger.service.ExpenseDmnService;
import lombok.extern.slf4j.Slf4j;
import org.flowable.dmn.api.DmnDecision;
import org.flowable.dmn.api.DmnDeployment;
import org.flowable.engine.repository.ProcessDefinition;
import org.flowable.engine.runtime.ProcessInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 报销审批 DMN 决策 REST API
 *
 * 提供:
 * 1. DMN 决策表测试（不启动流程，直接调用决策表）
 * 2. 报销审批流程管理（启动、查询、审批）
 */
@RestController
@RequestMapping("/api/expense-dmn")
@Slf4j
public class ExpenseDmnController {

    @Autowired
    private DmnDecisionService dmnDecisionService;

    @Autowired
    private ExpenseDmnService expenseDmnService;

    /**
     * 直接测试 DMN 决策表（不启动流程）
     *
     * POST /api/expense-dmn/evaluate
     * {
     *   "amount": 800,
     *   "deptLevel": "普通",
     *   "expenseType": "日常"
     * }
     */
    @PostMapping("/evaluate")
    public Map<String, Object> evaluateDecision(@RequestBody Map<String, Object> params) {
        BigDecimal amount = new BigDecimal(params.get("amount").toString());
        String deptLevel = (String) params.get("deptLevel");
        String expenseType = (String) params.get("expenseType");

        Map<String, Object> result = dmnDecisionService.evaluateExpenseApprovalRoute(
                amount, deptLevel, expenseType);

        // 添加输入参数到返回结果，方便对比
        Map<String, Object> response = new HashMap<>();
        response.put("input", params);
        response.put("output", result);
        return response;
    }

    /**
     * 启动报销审批流程（BPMN + DMN）
     *
     * POST /api/expense-dmn/start
     * {
     *   "applicant": "e001",
     *   "amount": 3000,
     *   "title": "出差报销",
     *   "description": "北京出差3天",
     *   "deptLevel": "普通",
     *   "expenseType": "差旅"
     * }
     */
    @PostMapping("/start")
    public Map<String, Object> startProcess(@RequestBody ExpenseApplyDTO dto) {
        ProcessInstance instance = expenseDmnService.startExpenseProcess(dto);

        Map<String, Object> result = new HashMap<>();
        result.put("processInstanceId", instance.getId());
        result.put("processDefinitionId", instance.getProcessDefinitionId());
        result.put("businessKey", instance.getBusinessKey());
        result.put("message", "流程已启动，DMN决策将在部门领导审核后自动执行");
        return result;
    }

    /**
     * 查询用户待办任务
     *
     * GET /api/expense-dmn/tasks?userId=e001
     */
    @GetMapping("/tasks")
    public List<Map<String, Object>> getTodoTasks(@RequestParam String userId) {
        return expenseDmnService.getTodoTasks(userId);
    }

    /**
     * 完成任务
     *
     * POST /api/expense-dmn/complete
     * {
     *   "taskId": "xxx",
     *   "userId": "e002",
     *   "comment": "同意"
     * }
     */
    @PostMapping("/complete")
    public Map<String, Object> completeTask(@RequestBody Map<String, Object> params) {
        String taskId = (String) params.get("taskId");
        String userId = (String) params.get("userId");
        String comment = (String) params.get("comment");

        expenseDmnService.completeTask(taskId, userId, comment);

        Map<String, Object> result = new HashMap<>();
        result.put("message", "任务已完成");
        result.put("taskId", taskId);
        return result;
    }

    /**
     * 查询已部署的 DMN 决策表
     *
     * GET /api/expense-dmn/decisions
     */
    @GetMapping("/decisions")
    public List<Map<String, Object>> listDecisionTables() {
        List<DmnDecision> tables = dmnDecisionService.listDecisionTables();
        return tables.stream().map(table -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", table.getId());
            map.put("key", table.getKey());
            map.put("name", table.getName());
            map.put("version", table.getVersion());
            map.put("deploymentId", table.getDeploymentId());
            return map;
        }).collect(java.util.stream.Collectors.toList());
    }

    /**
     * 查询 DMN 部署历史
     *
     * GET /api/expense-dmn/deployments
     */
    @GetMapping("/deployments")
    public List<Map<String, Object>> listDeployments() {
        List<DmnDeployment> deployments = dmnDecisionService.listDeployments();
        return deployments.stream().map(dep -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", dep.getId());
            map.put("name", dep.getName());
            map.put("deploymentTime", dep.getDeploymentTime());
            return map;
        }).collect(java.util.stream.Collectors.toList());
    }

    /**
     * 查询 BPMN 流程定义
     *
     * GET /api/expense-dmn/process-definitions
     */
    @GetMapping("/process-definitions")
    public List<Map<String, Object>> listProcessDefinitions() {
        List<ProcessDefinition> definitions = expenseDmnService.getProcessDefinitions();
        return definitions.stream().map(def -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", def.getId());
            map.put("key", def.getKey());
            map.put("name", def.getName());
            map.put("version", def.getVersion());
            map.put("deploymentId", def.getDeploymentId());
            return map;
        }).collect(java.util.stream.Collectors.toList());
    }
}
