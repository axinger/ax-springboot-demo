package com.github.axinger.service;

import com.github.axinger.dto.ExpenseApplyDTO;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.repository.ProcessDefinition;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.Task;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 报销审批业务服务（使用 DMN 决策）
 */
@Service
@Transactional
@Slf4j
public class ExpenseDmnService {

    @Autowired
    private RuntimeService runtimeService;

    @Autowired
    private TaskService taskService;

    @Autowired
    private RepositoryService repositoryService;

    @Autowired
    private HistoryService historyService;

    /**
     * 启动报销审批流程
     *
     * 流程启动后，BPMN 中的 businessRuleTask 会自动调用 DMN 决策表
     */
    public ProcessInstance startExpenseProcess(ExpenseApplyDTO dto) {
        Map<String, Object> variables = new HashMap<>();
        variables.put("applicant", dto.getApplicant());
        variables.put("amount", dto.getAmount());
        variables.put("title", dto.getTitle());
        variables.put("description", dto.getDescription());
        variables.put("deptLevel", dto.getDeptLevel());
        variables.put("expenseType", dto.getExpenseType());

        log.info("启动报销审批流程(DMN) - 申请人: {}, 金额: {}, 部门: {}, 类型: {}",
                dto.getApplicant(), dto.getAmount(), dto.getDeptLevel(), dto.getExpenseType());

        ProcessInstance instance = runtimeService
                .createProcessInstanceBuilder()
                .processDefinitionKey("expenseDmnProcess")
                .businessKey("EXPENSE-" + System.currentTimeMillis())
                .variables(variables)
                .start();

        log.info("流程已启动 - instanceId: {}, definitionId: {}",
                instance.getId(), instance.getProcessDefinitionId());

        return instance;
    }

    /**
     * 查询用户待办任务
     */
    public List<Map<String, Object>> getTodoTasks(String userId) {
        List<Task> tasks = taskService.createTaskQuery()
                .taskAssignee(userId)
                .orderByTaskCreateTime()
                .desc()
                .list();

        return tasks.stream().map(task -> {
            Map<String, Object> map = new HashMap<>();
            map.put("taskId", task.getId());
            map.put("taskName", task.getName());
            map.put("processInstanceId", task.getProcessInstanceId());
            map.put("assignee", task.getAssignee());
            map.put("createTime", task.getCreateTime());

            // 获取流程变量
            Map<String, Object> processVariables = runtimeService.getVariables(task.getProcessInstanceId());
            map.put("amount", processVariables.get("amount"));
            map.put("title", processVariables.get("title"));
            map.put("expenseType", processVariables.get("expenseType"));
            map.put("deptLevel", processVariables.get("deptLevel"));

            // 获取 DMN 决策结果
            Object dmnResult = processVariables.get("dmnResult");
            if (dmnResult instanceof Map) {
                map.put("approvalRoute", ((Map<?, ?>) dmnResult).get("approvalRoute"));
                map.put("riskLevel", ((Map<?, ?>) dmnResult).get("riskLevel"));
                map.put("routeDesc", ((Map<?, ?>) dmnResult).get("routeDesc"));
            }

            return map;
        }).collect(Collectors.toList());
    }

    /**
     * 完成任务
     */
    public void completeTask(String taskId, String userId, String comment) {
        Map<String, Object> variables = new HashMap<>();
        variables.put("comment", comment);
        variables.put("approver", userId);

        taskService.complete(taskId, variables);
        log.info("任务已完成 - taskId: {}, userId: {}, comment: {}", taskId, userId, comment);
    }

    /**
     * 查询流程定义
     */
    public List<ProcessDefinition> getProcessDefinitions() {
        return repositoryService.createProcessDefinitionQuery()
                .latestVersion()
                .list();
    }

    /**
     * 查询历史流程
     */
    public List<HistoricProcessInstance> getHistoricProcesses() {
        return historyService.createHistoricProcessInstanceQuery()
                .orderByProcessInstanceStartTime()
                .desc()
                .list();
    }
}
