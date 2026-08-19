import request from '@/utils/request'

/**
 * 流程管理 API
 */
export const workflowApi = {
  // ==================== 流程定义 ====================

  // 获取流程定义列表
  getProcessDefinitions(category) {
    return request({
      url: '/workflow/definitions',
      method: 'get',
      params: { category },
    })
  },

  // 获取流程定义XML
  getProcessDefinitionXml(processDefinitionId) {
    return request({
      url: `/workflow/definition/${processDefinitionId}/xml`,
      method: 'get',
    })
  },

  // 挂起流程定义
  suspendProcessDefinition(processDefinitionId) {
    return request({
      url: `/workflow/definition/${processDefinitionId}/suspend`,
      method: 'post',
    })
  },

  // 激活流程定义
  activateProcessDefinition(processDefinitionId) {
    return request({
      url: `/workflow/definition/${processDefinitionId}/activate`,
      method: 'post',
    })
  },

  // ==================== 流程实例 ====================

  // 启动流程
  startProcess(data) {
    return request({
      url: '/workflow/process/start',
      method: 'post',
      data,
    })
  },

  // 启动流程（简化版）
  startProcessSimple(params) {
    return request({
      url: '/workflow/process/start-simple',
      method: 'post',
      params,
    })
  },

  // 获取我的流程实例
  getMyProcessInstances(params) {
    return request({
      url: '/workflow/process/my',
      method: 'get',
      params,
    })
  },

  // 获取流程实例详情
  getProcessInstance(processInstanceId) {
    return request({
      url: `/workflow/process/${processInstanceId}`,
      method: 'get',
    })
  },

  // 删除流程实例
  deleteProcessInstance(processInstanceId, reason) {
    return request({
      url: `/workflow/process/${processInstanceId}`,
      method: 'delete',
      params: { reason },
    })
  },

  // 获取流程图
  getProcessDiagram(processInstanceId) {
    return request({
      url: `/workflow/process/${processInstanceId}/diagram`,
      method: 'get',
      responseType: 'blob',
    })
  },

  // ==================== 任务管理 ====================

  // 获取待办任务
  getTodoTasks(params) {
    return request({
      url: '/workflow/task/todo',
      method: 'get',
      params,
    })
  },

  // 获取已办任务
  getDoneTasks(params) {
    return request({
      url: '/workflow/task/done',
      method: 'get',
      params,
    })
  },

  // 获取我发起的流程
  getMyStartedTasks(params) {
    return request({
      url: '/workflow/task/my-started',
      method: 'get',
      params,
    })
  },

  // 获取任务详情
  getTaskDetail(taskId) {
    return request({
      url: `/workflow/task/${taskId}`,
      method: 'get',
    })
  },

  // 完成任务
  completeTask(taskId, data) {
    return request({
      url: `/workflow/task/${taskId}/complete`,
      method: 'post',
      data,
    })
  },

  // 同意任务
  approveTask(taskId, comment) {
    return request({
      url: `/workflow/task/${taskId}/approve`,
      method: 'post',
      params: { comment },
    })
  },

  // 拒绝任务
  rejectTask(taskId, comment) {
    return request({
      url: `/workflow/task/${taskId}/reject`,
      method: 'post',
      params: { comment },
    })
  },

  // 转办任务
  transferTask(taskId, transferTargetId, comment) {
    return request({
      url: `/workflow/task/${taskId}/transfer`,
      method: 'post',
      params: { transferTargetId, comment },
    })
  },

  // 加签
  addSignTask(taskId, signUserId, comment) {
    return request({
      url: `/workflow/task/${taskId}/add-sign`,
      method: 'post',
      params: { signUserId, comment },
    })
  },

  // 签收任务
  claimTask(taskId) {
    return request({
      url: `/workflow/task/${taskId}/claim`,
      method: 'post',
    })
  },

  // 取消签收
  unclaimTask(taskId) {
    return request({
      url: `/workflow/task/${taskId}/unclaim`,
      method: 'post',
    })
  },

  // ==================== 审批历史 ====================

  // 获取审批历史
  getApprovalHistory(processInstanceId) {
    return request({
      url: `/workflow/process/${processInstanceId}/history`,
      method: 'get',
    })
  },

  // 获取审批进度
  getApprovalProgress(processInstanceId) {
    return request({
      url: `/workflow/process/${processInstanceId}/progress`,
      method: 'get',
    })
  },

  // ==================== 流程设计 ====================

  // 从设计JSON部署流程
  deployFromDesign(data) {
    return request({
      url: '/workflow/design/deploy',
      method: 'post',
      data,
    })
  },

  // 获取示例流程设计
  getSampleDesign() {
    return request({
      url: '/workflow/design/sample',
      method: 'get',
    })
  },

  // 获取请假流程示例
  getLeaveSampleDesign() {
    return request({
      url: '/workflow/design/sample/leave',
      method: 'get',
    })
  },

  // 获取会签流程示例
  getCountersignSampleDesign() {
    return request({
      url: '/workflow/design/sample/countersign',
      method: 'get',
    })
  },
}
