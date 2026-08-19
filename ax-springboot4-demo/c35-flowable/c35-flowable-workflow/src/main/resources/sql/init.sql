-- ============================================
-- Flowable 工作流审批系统 - 数据库初始化脚本
-- ============================================
-- 创建数据库
CREATE DATABASE IF NOT EXISTS flowable_demo DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE flowable_demo;

-- ============================================
-- 流程实例业务表
-- ============================================
DROP TABLE IF EXISTS wf_process_instance;
CREATE TABLE wf_process_instance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    process_instance_id VARCHAR(64) NOT NULL COMMENT 'Flowable流程实例ID',
    process_definition_key VARCHAR(255) DEFAULT NULL COMMENT '流程定义KEY',
    process_definition_name VARCHAR(255) DEFAULT NULL COMMENT '流程定义名称',
    business_key VARCHAR(255) DEFAULT NULL COMMENT '业务主键',
    business_title VARCHAR(500) DEFAULT NULL COMMENT '业务标题',
    initiator_id VARCHAR(64) DEFAULT NULL COMMENT '发起人ID',
    initiator_name VARCHAR(100) DEFAULT NULL COMMENT '发起人姓名',
    status VARCHAR(20) DEFAULT 'RUNNING' COMMENT '流程状态：RUNNING-运行中, COMPLETED-已完成, REJECTED-已拒绝, CANCELED-已取消',
    form_data TEXT COMMENT '流程变量JSON',
    current_node_name VARCHAR(255) DEFAULT NULL COMMENT '当前节点名称',
    current_node_id VARCHAR(64) DEFAULT NULL COMMENT '当前节点ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除：0-未删除, 1-已删除',
    version INT DEFAULT 1 COMMENT '乐观锁版本号',
    INDEX idx_process_instance_id (process_instance_id),
    INDEX idx_business_key (business_key),
    INDEX idx_initiator_id (initiator_id),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程实例业务表';

-- ============================================
-- 审批记录表
-- ============================================
DROP TABLE IF EXISTS wf_approval_record;
CREATE TABLE wf_approval_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    process_instance_id VARCHAR(64) NOT NULL COMMENT '流程实例ID',
    task_id VARCHAR(64) DEFAULT NULL COMMENT '任务ID',
    task_definition_key VARCHAR(255) DEFAULT NULL COMMENT '任务节点KEY',
    task_name VARCHAR(255) DEFAULT NULL COMMENT '任务节点名称',
    approver_id VARCHAR(64) DEFAULT NULL COMMENT '审批人ID',
    approver_name VARCHAR(100) DEFAULT NULL COMMENT '审批人姓名',
    action VARCHAR(20) DEFAULT NULL COMMENT '审批动作：APPROVE-同意, REJECT-拒绝, TRANSFER-转办, ADD_SIGN-加签, CC-抄送',
    comment TEXT COMMENT '审批意见',
    transfer_target_id VARCHAR(64) DEFAULT NULL COMMENT '转办目标人ID',
    sign_user_id VARCHAR(64) DEFAULT NULL COMMENT '加签人ID',
    cc_user_ids TEXT COMMENT '抄送人ID列表JSON',
    approval_time DATETIME DEFAULT NULL COMMENT '审批时间',
    variables_snapshot TEXT COMMENT '流程变量快照JSON',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除：0-未删除, 1-已删除',
    version INT DEFAULT 1 COMMENT '乐观锁版本号',
    INDEX idx_process_instance_id (process_instance_id),
    INDEX idx_task_id (task_id),
    INDEX idx_approver_id (approver_id),
    INDEX idx_action (action)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='审批记录表';

-- ============================================
-- 流程定义扩展表
-- ============================================
DROP TABLE IF EXISTS wf_process_definition;
CREATE TABLE wf_process_definition (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    process_definition_id VARCHAR(64) DEFAULT NULL COMMENT 'Flowable流程定义ID',
    process_definition_key VARCHAR(255) NOT NULL COMMENT '流程定义KEY',
    name VARCHAR(255) DEFAULT NULL COMMENT '流程定义名称',
    description VARCHAR(500) DEFAULT NULL COMMENT '流程描述',
    category VARCHAR(100) DEFAULT NULL COMMENT '流程分类',
    version INT DEFAULT 1 COMMENT '流程版本',
    design_json TEXT COMMENT '流程设计JSON数据',
    bpmn_xml MEDIUMTEXT COMMENT 'BPMN XML内容',
    deployment_id VARCHAR(64) DEFAULT NULL COMMENT '部署ID',
    active TINYINT DEFAULT 1 COMMENT '是否激活：1-激活, 0-未激活',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除：0-未删除, 1-已删除',
    INDEX idx_process_definition_key (process_definition_key),
    INDEX idx_deployment_id (deployment_id),
    INDEX idx_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程定义扩展表';

-- ============================================
-- 插入测试数据
-- ============================================

-- 插入测试审批记录
INSERT INTO wf_approval_record (process_instance_id, task_id, task_name, approver_id, approver_name, action, comment, approval_time)
VALUES
('test-proc-001', 'test-task-001', '部门经理审批', 'lisi', '李四', 'APPROVE', '同意，费用合理', NOW()),
('test-proc-001', 'test-task-002', '财务审批', 'wangwu', '王五', 'APPROVE', '审核通过', NOW());
