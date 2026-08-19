package com.github.axinger.service;

import com.axing.common.response.dto.PageResult;
import com.axing.common.response.dto.Result;
import com.github.axinger.dto.FlowDesignJson;
import com.github.axinger.dto.StartProcessRequest;
import com.github.axinger.vo.ProcessDefinitionVO;
import com.github.axinger.vo.ProcessInstanceVO;

import java.util.List;

/**
 * 流程管理服务接口
 *
 * @author xing
 */
public interface ProcessService {

    /**
     * 启动流程实例
     *
     * @param request 启动请求
     * @return 流程实例ID
     */
    Result<String> startProcess(StartProcessRequest request);

    /**
     * 根据流程定义KEY启动流程
     *
     * @param processKey    流程定义KEY
     * @param businessKey   业务主键
     * @param businessTitle 业务标题
     * @param variables     流程变量
     * @return 流程实例ID
     */
    Result<String> startProcess(String processKey, String businessKey, String businessTitle,
                                java.util.Map<String, Object> variables);

    /**
     * 查询流程定义列表
     *
     * @param category 流程分类（可选）
     * @return 流程定义列表
     */
    Result<List<ProcessDefinitionVO>> listProcessDefinitions(String category);

    /**
     * 查询已部署的流程定义（分页）
     *
     * @param page     页码
     * @param size     每页大小
     * @param category 分类
     * @return 分页结果
     */
    Result<PageResult<ProcessDefinitionVO>> pageProcessDefinitions(int page, int size, String category);

    /**
     * 查询我的流程实例列表
     *
     * @param userId   用户ID
     * @param status   状态（可选）
     * @param page     页码
     * @param size     每页大小
     * @return 分页结果
     */
    Result<PageResult<ProcessInstanceVO>> listMyProcessInstances(String userId, String status, int page, int size);

    /**
     * 查询流程实例详情
     *
     * @param processInstanceId 流程实例ID
     * @return 流程实例
     */
    Result<ProcessInstanceVO> getProcessInstance(String processInstanceId);

    /**
     * 删除流程实例
     *
     * @param processInstanceId 流程实例ID
     * @param reason            删除原因
     * @return 结果
     */
    Result<Void> deleteProcessInstance(String processInstanceId, String reason);

    /**
     * 挂起流程定义
     *
     * @param processDefinitionId 流程定义ID
     * @return 结果
     */
    Result<Void> suspendProcessDefinition(String processDefinitionId);

    /**
     * 激活流程定义
     *
     * @param processDefinitionId 流程定义ID
     * @return 结果
     */
    Result<Void> activateProcessDefinition(String processDefinitionId);

    /**
     * 从流程设计JSON部署流程
     *
     * @param designJson 流程设计JSON
     * @return 部署ID
     */
    Result<String> deployFromDesign(FlowDesignJson designJson);

    /**
     * 获取流程图
     *
     * @param processInstanceId 流程实例ID
     * @return 流程图PNG字节
     */
    byte[] getProcessDiagram(String processInstanceId);

    /**
     * 获取流程定义XML
     *
     * @param processDefinitionId 流程定义ID
     * @return BPMN XML
     */
    Result<String> getProcessDefinitionXml(String processDefinitionId);
}
