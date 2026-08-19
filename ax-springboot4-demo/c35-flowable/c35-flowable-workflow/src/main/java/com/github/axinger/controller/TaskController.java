package com.github.axinger.controller;

import com.axing.common.response.dto.Result;
import com.github.axinger.dto.CompleteTaskRequest;
import com.github.axinger.service.TaskService;
import com.github.axinger.util.SecurityUtils;
import com.github.axinger.vo.ApprovalRecordVO;
import com.github.axinger.vo.TaskVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 任务管理控制器
 *
 * @author xing
 */
@Slf4j
@RestController
@RequestMapping("/api/workflow")
@RequiredArgsConstructor
@Tag(name = "任务管理", description = "待办任务、已办任务、审批操作等")
public class TaskController {

    private final TaskService taskService;

    /**
     * 查询待办任务
     */
    @GetMapping("/task/todo")
    @Operation(summary = "查询待办任务")
    public Result<?> getTodoTasks(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页大小", example = "10") @RequestParam(defaultValue = "10") int size) {
        String userId = SecurityUtils.getCurrentUserId();
        return taskService.getTodoTasks(userId, page, size);
    }

    /**
     * 查询已办任务
     */
    @GetMapping("/task/done")
    @Operation(summary = "查询已办任务")
    public Result<?> getDoneTasks(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页大小", example = "10") @RequestParam(defaultValue = "10") int size) {
        String userId = SecurityUtils.getCurrentUserId();
        return taskService.getDoneTasks(userId, page, size);
    }

    /**
     * 查询我发起的流程
     */
    @GetMapping("/task/my-started")
    @Operation(summary = "查询我发起的流程")
    public Result<?> getMyStartedTasks(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页大小", example = "10") @RequestParam(defaultValue = "10") int size) {
        String userId = SecurityUtils.getCurrentUserId();
        return taskService.getMyStartedTasks(userId, page, size);
    }

    /**
     * 查询任务详情
     */
    @GetMapping("/task/{taskId}")
    @Operation(summary = "查询任务详情")
    public Result<TaskVO> getTaskDetail(
            @Parameter(description = "任务ID") @PathVariable String taskId) {
        return taskService.getTaskDetail(taskId);
    }

    /**
     * 完成审批任务（同意/拒绝/转办/加签）
     */
    @PostMapping("/task/{taskId}/complete")
    @Operation(summary = "完成审批任务")
    public Result<Void> completeTask(
            @Parameter(description = "任务ID") @PathVariable String taskId,
            @RequestBody CompleteTaskRequest request) {
        return taskService.completeTask(taskId, request);
    }

    /**
     * 同意任务
     */
    @PostMapping("/task/{taskId}/approve")
    @Operation(summary = "同意任务")
    public Result<Void> approveTask(
            @Parameter(description = "任务ID") @PathVariable String taskId,
            @Parameter(description = "审批意见") @RequestParam(required = false) String comment) {
        return taskService.approveTask(taskId, comment);
    }

    /**
     * 拒绝任务
     */
    @PostMapping("/task/{taskId}/reject")
    @Operation(summary = "拒绝任务")
    public Result<Void> rejectTask(
            @Parameter(description = "任务ID") @PathVariable String taskId,
            @Parameter(description = "拒绝原因") @RequestParam(required = false) String comment) {
        return taskService.rejectTask(taskId, comment);
    }

    /**
     * 转办任务
     */
    @PostMapping("/task/{taskId}/transfer")
    @Operation(summary = "转办任务")
    public Result<Void> transferTask(
            @Parameter(description = "任务ID") @PathVariable String taskId,
            @Parameter(description = "转办目标用户ID") @RequestParam String transferTargetId,
            @Parameter(description = "转办原因") @RequestParam(required = false) String comment) {
        return taskService.transferTask(taskId, transferTargetId, comment);
    }

    /**
     * 加签
     */
    @PostMapping("/task/{taskId}/add-sign")
    @Operation(summary = "加签")
    public Result<Void> addSignTask(
            @Parameter(description = "任务ID") @PathVariable String taskId,
            @Parameter(description = "加签用户ID") @RequestParam String signUserId,
            @Parameter(description = "加签原因") @RequestParam(required = false) String comment) {
        return taskService.addSignTask(taskId, signUserId, comment);
    }

    /**
     * 签收任务
     */
    @PostMapping("/task/{taskId}/claim")
    @Operation(summary = "签收任务")
    public Result<Void> claimTask(
            @Parameter(description = "任务ID") @PathVariable String taskId) {
        String userId = SecurityUtils.getCurrentUserId();
        return taskService.claimTask(taskId, userId);
    }

    /**
     * 取消签收
     */
    @PostMapping("/task/{taskId}/unclaim")
    @Operation(summary = "取消签收")
    public Result<Void> unclaimTask(
            @Parameter(description = "任务ID") @PathVariable String taskId) {
        return taskService.unclaimTask(taskId);
    }

    /**
     * 查询审批历史
     */
    @GetMapping("/process/{processInstanceId}/history")
    @Operation(summary = "查询审批历史")
    public Result<List<ApprovalRecordVO>> getApprovalHistory(
            @Parameter(description = "流程实例ID") @PathVariable String processInstanceId) {
        return taskService.getApprovalHistory(processInstanceId);
    }

    /**
     * 查询审批进度
     */
    @GetMapping("/process/{processInstanceId}/progress")
    @Operation(summary = "查询审批进度")
    public Result<List<ApprovalRecordVO>> getApprovalProgress(
            @Parameter(description = "流程实例ID") @PathVariable String processInstanceId) {
        return taskService.getApprovalProgress(processInstanceId);
    }
}
