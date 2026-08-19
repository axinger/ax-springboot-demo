package com.github.axinger.service;

import com.axing.common.response.dto.PageResult;
import com.axing.common.response.dto.Result;
import com.github.axinger.dto.CompleteTaskRequest;
import com.github.axinger.vo.ApprovalRecordVO;
import com.github.axinger.vo.TaskVO;

import java.util.List;

/**
 * 任务管理服务接口
 *
 * @author xing
 */
public interface TaskService {

    /**
     * 查询当前用户的待办任务
     *
     * @param userId 用户ID
     * @param page   页码
     * @param size   每页大小
     * @return 待办任务列表
     */
    Result<PageResult<TaskVO>> getTodoTasks(String userId, int page, int size);

    /**
     * 查询当前用户的已办任务
     *
     * @param userId 用户ID
     * @param page   页码
     * @param size   每页大小
     * @return 已办任务列表
     */
    Result<PageResult<TaskVO>> getDoneTasks(String userId, int page, int size);

    /**
     * 查询我发起的流程
     *
     * @param userId 用户ID
     * @param page   页码
     * @param size   每页大小
     * @return 流程列表
     */
    Result<PageResult<TaskVO>> getMyStartedTasks(String userId, int page, int size);

    /**
     * 查询任务详情
     *
     * @param taskId 任务ID
     * @return 任务详情
     */
    Result<TaskVO> getTaskDetail(String taskId);

    /**
     * 完成审批任务（同意/拒绝）
     *
     * @param taskId  任务ID
     * @param request 完成请求
     * @return 结果
     */
    Result<Void> completeTask(String taskId, CompleteTaskRequest request);

    /**
     * 同意任务
     *
     * @param taskId  任务ID
     * @param comment 审批意见
     * @return 结果
     */
    Result<Void> approveTask(String taskId, String comment);

    /**
     * 拒绝任务
     *
     * @param taskId  任务ID
     * @param comment 拒绝原因
     * @return 结果
     */
    Result<Void> rejectTask(String taskId, String comment);

    /**
     * 转办任务
     *
     * @param taskId           任务ID
     * @param transferTargetId 转办目标用户ID
     * @param comment          转办原因
     * @return 结果
     */
    Result<Void> transferTask(String taskId, String transferTargetId, String comment);

    /**
     * 加签（在当前节点前/后添加审批人）
     *
     * @param taskId  任务ID
     * @param userId  加签用户ID
     * @param comment 加签原因
     * @return 结果
     */
    Result<Void> addSignTask(String taskId, String userId, String comment);

    /**
     * 签收任务
     *
     * @param taskId 任务ID
     * @param userId 用户ID
     * @return 结果
     */
    Result<Void> claimTask(String taskId, String userId);

    /**
     * 取消签收
     *
     * @param taskId 任务ID
     * @return 结果
     */
    Result<Void> unclaimTask(String taskId);

    /**
     * 查询审批历史
     *
     * @param processInstanceId 流程实例ID
     * @return 审批记录列表
     */
    Result<List<ApprovalRecordVO>> getApprovalHistory(String processInstanceId);

    /**
     * 查询流程实例的审批进度
     *
     * @param processInstanceId 流程实例ID
     * @return 审批进度（包含已完成和当前节点）
     */
    Result<List<ApprovalRecordVO>> getApprovalProgress(String processInstanceId);
}
