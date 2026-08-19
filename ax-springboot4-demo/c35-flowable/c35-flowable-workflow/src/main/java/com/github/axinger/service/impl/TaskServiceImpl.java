package com.github.axinger.service.impl;

import com.alibaba.fastjson2.JSON;
import com.axing.common.response.dto.PageResult;
import com.axing.common.response.dto.Result;
import com.axing.common.response.exception.ServiceException;
import com.github.axinger.dto.CompleteTaskRequest;
import com.github.axinger.entity.ApprovalRecordEntity;
import com.github.axinger.entity.ProcessInstanceEntity;
import com.github.axinger.identity.CompanyUserService;
import com.github.axinger.mapper.ApprovalRecordMapper;
import com.github.axinger.mapper.ProcessInstanceMapper;
import com.github.axinger.service.TaskService;
import com.github.axinger.util.SecurityUtils;
import com.github.axinger.vo.ApprovalRecordVO;
import com.github.axinger.vo.TaskVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricTaskInstance;
import org.flowable.task.api.Task;
import org.flowable.task.api.TaskQuery;
import org.flowable.task.api.history.HistoricTaskInstanceQuery;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 任务管理服务实现
 *
 * @author xing
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private final TaskService flowableTaskService;
    private final RuntimeService runtimeService;
    private final HistoryService historyService;
    private final RepositoryService repositoryService;
    private final ApprovalRecordMapper approvalRecordMapper;
    private final ProcessInstanceMapper processInstanceMapper;
    private final CompanyUserService companyUserService;

    @Override
    public Result<PageResult<TaskVO>> getTodoTasks(String userId, int page, int size) {
        TaskQuery query = flowableTaskService.createTaskQuery()
                .taskCandidateOrAssigned(userId)
                .orderByTaskCreateTime()
                .desc();

        long total = query.count();
        int offset = (page - 1) * size;
        List<Task> tasks = query.listPage(offset, size);

        List<TaskVO> voList = tasks.stream()
                .map(task -> convertToVO(task, userId))
                .collect(Collectors.toList());

        PageResult<TaskVO> pageResult = new PageResult<>();
        pageResult.setData(voList);
        pageResult.setCode(200);
        pageResult.setSuccess(true);

        return Result.ok(pageResult);
    }

    @Override
    public Result<PageResult<TaskVO>> getDoneTasks(String userId, int page, int size) {
        HistoricTaskInstanceQuery query = historyService.createHistoricTaskInstanceQuery()
                .taskAssignee(userId)
                .finished()
                .orderByHistoricTaskInstanceEndTime()
                .desc();

        long total = query.count();
        int offset = (page - 1) * size;
        List<HistoricTaskInstance> tasks = query.listPage(offset, size);

        List<TaskVO> voList = tasks.stream()
                .map(this::convertHistoricToVO)
                .collect(Collectors.toList());

        PageResult<TaskVO> pageResult = new PageResult<>();
        pageResult.setData(voList);
        pageResult.setCode(200);
        pageResult.setSuccess(true);

        return Result.ok(pageResult);
    }

    @Override
    public Result<PageResult<TaskVO>> getMyStartedTasks(String userId, int page, int size) {
        // 查询我发起的流程的当前待办任务
        var processQuery = runtimeService.createProcessInstanceQuery()
                .startedBy(userId)
                .orderByProcessInstanceStartTime()
                .desc();

        long total = processQuery.count();
        int offset = (page - 1) * size;
        List<org.flowable.engine.runtime.ProcessInstance> instances = processQuery.listPage(offset, size);

        List<TaskVO> voList = new ArrayList<>();
        for (var instance : instances) {
            List<Task> tasks = flowableTaskService.createTaskQuery()
                    .processInstanceId(instance.getId())
                    .active()
                    .list();
            tasks.forEach(task -> voList.add(convertToVO(task, userId)));
        }

        PageResult<TaskVO> pageResult = new PageResult<>();
        pageResult.setData(voList);
        pageResult.setCode(200);
        pageResult.setSuccess(true);

        return Result.ok(pageResult);
    }

    @Override
    public Result<TaskVO> getTaskDetail(String taskId) {
        Task task = flowableTaskService.createTaskQuery()
                .taskId(taskId)
                .singleResult();

        if (task == null) {
            throw new ServiceException("任务不存在: " + taskId);
        }

        String currentUserId = SecurityUtils.getCurrentUserId();
        return Result.ok(convertToVO(task, currentUserId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> completeTask(String taskId, CompleteTaskRequest request) {
        String currentUserId = SecurityUtils.getCurrentUserId();

        // 查询任务
        Task task = flowableTaskService.createTaskQuery()
                .taskId(taskId)
                .singleResult();

        if (task == null) {
            throw new ServiceException("任务不存在: " + taskId);
        }

        // 权限校验
        if (task.getAssignee() == null || !task.getAssignee().equals(currentUserId)) {
            throw new ServiceException("无权处理该任务，您不是当前审批人");
        }

        // 处理转办
        if (request.getTransferTargetId() != null) {
            return transferTask(taskId, request.getTransferTargetId(), request.getComment());
        }

        // 处理加签
        if (request.getSignUserId() != null) {
            return addSignTask(taskId, request.getSignUserId(), request.getComment());
        }

        // 构建流程变量
        Map<String, Object> variables = new HashMap<>();
        if (request.getApproved() != null) {
            variables.put("approved", request.getApproved());
        }
        if (request.getVariables() != null) {
            variables.putAll(request.getVariables());
        }

        // 添加审批意见
        String action = Boolean.TRUE.equals(request.getApproved()) ? "APPROVE" : "REJECT";

        // 完成任务
        flowableTaskService.complete(taskId, variables);

        // 保存审批记录
        saveApprovalRecord(task, action, request.getComment(), currentUserId);

        log.info("任务已处理: taskId={}, action={}, userId={}", taskId, action, currentUserId);

        return Result.ok();
    }

    @Override
    public Result<Void> approveTask(String taskId, String comment) {
        CompleteTaskRequest request = new CompleteTaskRequest();
        request.setApproved(true);
        request.setComment(comment);
        return completeTask(taskId, request);
    }

    @Override
    public Result<Void> rejectTask(String taskId, String comment) {
        CompleteTaskRequest request = new CompleteTaskRequest();
        request.setApproved(false);
        request.setComment(comment);
        return completeTask(taskId, request);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> transferTask(String taskId, String transferTargetId, String comment) {
        String currentUserId = SecurityUtils.getCurrentUserId();

        Task task = flowableTaskService.createTaskQuery()
                .taskId(taskId)
                .singleResult();

        if (task == null) {
            throw new ServiceException("任务不存在");
        }

        // 权限校验
        if (task.getAssignee() == null || !task.getAssignee().equals(currentUserId)) {
            throw new ServiceException("无权转办该任务");
        }

        // 设置转办目标
        flowableTaskService.setAssignee(taskId, transferTargetId);

        // 保存审批记录
        saveApprovalRecord(task, "TRANSFER", comment, currentUserId);

        log.info("任务已转办: taskId={}, targetUser={}, userId={}",
                taskId, transferTargetId, currentUserId);

        return Result.ok();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> addSignTask(String taskId, String userId, String comment) {
        String currentUserId = SecurityUtils.getCurrentUserId();

        Task task = flowableTaskService.createTaskQuery()
                .taskId(taskId)
                .singleResult();

        if (task == null) {
            throw new ServiceException("任务不存在");
        }

        // 在当前任务前添加审批人（通过flowable的加签API）
        runtimeService.addMultiInstanceExecution(task.getExecutionId(),
                Collections.singletonMap("approverList", Collections.singletonList(userId)), 1);

        // 保存审批记录
        saveApprovalRecord(task, "ADD_SIGN", comment, currentUserId);

        log.info("任务已加签: taskId={}, signUser={}, userId={}", taskId, userId, currentUserId);

        return Result.ok();
    }

    @Override
    public Result<Void> claimTask(String taskId, String userId) {
        flowableTaskService.claim(taskId, userId);
        log.info("任务已签收: taskId={}, userId={}", taskId, userId);
        return Result.ok();
    }

    @Override
    public Result<Void> unclaimTask(String taskId) {
        flowableTaskService.unclaim(taskId);
        log.info("任务已取消签收: taskId={}", taskId);
        return Result.ok();
    }

    @Override
    public Result<List<ApprovalRecordVO>> getApprovalHistory(String processInstanceId) {
        List<HistoricTaskInstance> historicTasks = historyService
                .createHistoricTaskInstanceQuery()
                .processInstanceId(processInstanceId)
                .orderByHistoricTaskInstanceStartTime()
                .asc()
                .list();

        List<ApprovalRecordVO> records = historicTasks.stream()
                .map(this::convertToRecordVO)
                .collect(Collectors.toList());

        return Result.ok(records);
    }

    @Override
    public Result<List<ApprovalRecordVO>> getApprovalProgress(String processInstanceId) {
        // 获取历史任务
        List<HistoricTaskInstance> historicTasks = historyService
                .createHistoricTaskInstanceQuery()
                .processInstanceId(processInstanceId)
                .orderByHistoricTaskInstanceStartTime()
                .asc()
                .list();

        // 获取当前运行中的任务
        List<Task> activeTasks = flowableTaskService.createTaskQuery()
                .processInstanceId(processInstanceId)
                .active()
                .list();

        List<ApprovalRecordVO> records = new ArrayList<>();

        // 已完成的节点
        historicTasks.forEach(task -> {
            ApprovalRecordVO vo = convertToRecordVO(task);
            vo.setNodeStatus("HISTORIC");
            records.add(vo);
        });

        // 当前节点
        activeTasks.forEach(task -> {
            ApprovalRecordVO vo = new ApprovalRecordVO();
            vo.setTaskId(task.getId());
            vo.setTaskName(task.getName());
            vo.setNodeStatus("CURRENT");
            if (task.getAssignee() != null) {
                vo.setApproverId(task.getAssignee());
                vo.setApproverName(companyUserService.getUserName(task.getAssignee()));
            }
            records.add(vo);
        });

        return Result.ok(records);
    }

    /**
     * 转换 Task 为 VO
     */
    private TaskVO convertToVO(Task task, String currentUserId) {
        TaskVO vo = new TaskVO();
        vo.setId(task.getId());
        vo.setName(task.getName());
        vo.setDescription(task.getDescription());
        vo.setPriority(task.getPriority());
        vo.setAssignee(task.getAssignee());
        vo.setProcessInstanceId(task.getProcessInstanceId());
        vo.setProcessDefinitionId(task.getProcessDefinitionId());
        vo.setTaskDefinitionKey(task.getTaskDefinitionKey());
        vo.setCreateTime(task.getCreateTime() != null ?
                task.getCreateTime().toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDateTime() : null);
        vo.setDueDate(task.getDueDate() != null ?
                task.getDueDate().toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDateTime() : null);

        // 设置审批人姓名
        if (task.getAssignee() != null) {
            vo.setAssigneeName(companyUserService.getUserName(task.getAssignee()));
        }

        // 获取流程变量
        Map<String, Object> variables = runtimeService.getVariables(task.getProcessInstanceId());
        vo.setVariables(variables);

        // 获取发起人
        Object initiator = variables.get("initiator");
        if (initiator != null) {
            vo.setInitiator(initiator.toString());
            vo.setInitiatorName(companyUserService.getUserName(initiator.toString()));
        }

        // 获取业务标题
        vo.setBusinessTitle(variables.get("businessTitle") != null ?
                variables.get("businessTitle").toString() : "");

        // 获取流程定义名称
        var definition = repositoryService
                .createProcessDefinitionQuery()
                .processDefinitionId(task.getProcessDefinitionId())
                .singleResult();
        if (definition != null) {
            vo.setProcessDefinitionName(definition.getName());
            vo.setProcessDefinitionKey(definition.getKey());
        }

        return vo;
    }

    /**
     * 转换 HistoricTaskInstance 为 VO
     */
    private TaskVO convertHistoricToVO(HistoricTaskInstance task) {
        TaskVO vo = new TaskVO();
        vo.setId(task.getId());
        vo.setName(task.getName());
        vo.setDescription(task.getDescription());
        vo.setPriority(task.getPriority());
        vo.setAssignee(task.getAssignee());
        vo.setProcessInstanceId(task.getProcessInstanceId());
        vo.setProcessDefinitionId(task.getProcessDefinitionId());
        vo.setTaskDefinitionKey(task.getTaskDefinitionKey());

        if (task.getAssignee() != null) {
            vo.setAssigneeName(companyUserService.getUserName(task.getAssignee()));
        }

        if (task.getStartTime() != null) {
            vo.setCreateTime(task.getStartTime().toInstant()
                    .atZone(java.time.ZoneId.systemDefault()).toLocalDateTime());
        }

        return vo;
    }

    /**
     * 转换 HistoricTaskInstance 为 ApprovalRecordVO
     */
    private ApprovalRecordVO convertToRecordVO(HistoricTaskInstance task) {
        ApprovalRecordVO vo = new ApprovalRecordVO();
        vo.setTaskId(task.getId());
        vo.setTaskName(task.getName());
        vo.setProcessInstanceId(task.getProcessInstanceId());

        if (task.getAssignee() != null) {
            vo.setApproverId(task.getAssignee());
            vo.setApproverName(companyUserService.getUserName(task.getAssignee()));
        }

        if (task.getStartTime() != null) {
            vo.setApprovalTime(task.getStartTime().toInstant()
                    .atZone(java.time.ZoneId.systemDefault()).toLocalDateTime());
        }

        // 判断审批动作
        if (task.getDeleteReason() != null) {
            vo.setAction("REJECT");
            vo.setActionDesc("拒绝");
        } else {
            vo.setAction("APPROVE");
            vo.setActionDesc("同意");
        }

        return vo;
    }

    /**
     * 保存审批记录
     */
    private void saveApprovalRecord(Task task, String action, String comment, String userId) {
        ApprovalRecordEntity record = ApprovalRecordEntity.builder()
                .processInstanceId(task.getProcessInstanceId())
                .taskId(task.getId())
                .taskDefinitionKey(task.getTaskDefinitionKey())
                .taskName(task.getName())
                .approverId(userId)
                .approverName(companyUserService.getUserName(userId))
                .action(action)
                .comment(comment)
                .approvalTime(LocalDateTime.now())
                .build();
        approvalRecordMapper.insert(record);
    }

}
