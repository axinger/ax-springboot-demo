# a3504-flowable-cmmn - Flowable CMMN 案例管理演示

## 项目概述

本项目演示 Flowable CMMN（Case Management Model and Notation）案例管理的使用，通过客户投诉处理场景，展示如何处理非结构化、不可预测的业务流程。

## CMMN 核心概念

| 概念 | 说明 | 类比 |
|------|------|------|
| **Case (案例)** | 整个业务案例 | 一个客户投诉 |
| **Stage (阶段)** | 组织相关任务的容器 | 初步处理/调查/解决 |
| **Human Task (人工任务)** | 需要人工处理的任务 | 分配客服、深入调查 |
| **Milestone (里程碑)** | 进度标记 | 投诉已登记、已分配客服 |
| **Sentry (哨兵)** | 条件触发器 | 严重投诉→触发调查 |
| **Event Listener (事件监听)** | 监听外部事件 | 客户追加投诉 |
| **PlanItemInstance** | 计划项实例（运行时） | 每个任务的运行状态 |

## CMMN vs BPMN 对比

| 特性 | BPMN | CMMN |
|------|------|------|
| 流程结构 | 预定义、固定路径 | 运行时动态、灵活 |
| 执行方式 | 自动流转 | 可手动触发任务 |
| 适用场景 | 重复性、标准化流程 | 知识型、探索性流程 |
| 任务触发 | 前序任务完成后自动触发 | 条件满足后手动/自动触发 |
| 典型应用 | 请假审批、报销流程 | 客户投诉、保险理赔、法律案件 |

## 客户投诉处理案例流程

```
┌─────────────────────────────────────────────────────────────────────────┐
│                    客户投诉处理案例 (Case)                                │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│  ┌─────────────────┐     ┌─────────────────┐     ┌─────────────────┐   │
│  │  登记投诉信息    │ ──▶ │  分配客服人员    │ ──▶ │  初步评估       │   │
│  │  (自动触发)     │     │  (人工任务)      │     │  (人工任务)     │   │
│  └─────────────────┘     └─────────────────┘     └────────┬────────┘   │
│                                                           │            │
│                                          ┌────────────────┼────────┐   │
│                                          │                │        │   │
│                                          ▼                ▼        │   │
│                                   ┌────────────┐   ┌──────────┐   │   │
│                                   │ 一般投诉    │   │ 严重投诉  │   │   │
│                                   │ 直接进入   │   │ 需要调查  │   │   │
│                                   │ 解决阶段   │   │          │   │   │
│                                   └─────┬──────┘   └────┬─────┘   │   │
│                                         │               │         │   │
│                                         │               ▼         │   │
│                                         │        ┌───────────┐   │   │
│                                         │        │ 深入调查   │   │   │
│                                         │        │ (人工任务) │   │   │
│                                         │        └─────┬─────┘   │   │
│                                         │              │         │   │
│                                         │              ▼         │   │
│                                         │        ┌───────────┐   │   │
│                                         │        │ 高级审核   │   │   │
│                                         │        │ (严重时)   │   │   │
│                                         │        └─────┬─────┘   │   │
│                                         │              │         │   │
│                                         ▼              ▼         │   │
│                                   ┌─────────────────────────┐     │   │
│                                   │      解决阶段           │     │   │
│                                   │  ┌───────────────────┐  │     │   │
│                                   │  │ 制定解决方案       │  │     │   │
│                                   │  │ (人工任务)         │  │     │   │
│                                   │  └─────────┬─────────┘  │     │   │
│                                   │            ▼            │     │   │
│                                   │  ┌───────────────────┐  │     │   │
│                                   │  │ 客户回访          │  │     │   │
│                                   │  │ (人工任务)         │  │     │   │
│                                   │  └───────────────────┘  │     │   │
│                                   └─────────────────────────┘     │   │
│                                                                         │
│  里程碑: ★投诉已登记  ★已分配客服  ★初步评估完成  ★调查完成  ★投诉已解决  │
└─────────────────────────────────────────────────────────────────────────┘
```

## CMMN 文件结构

```xml
<case id="customerComplaintCase">
    <casePlanModel>
        <!-- 里程碑 -->
        <milestone id="milestone_registered" name="投诉已登记">
            <sentry>
                <planItemOnPart sourceRef="task_registerComplaint"/>
            </sentry>
        </milestone>

        <!-- 人工任务 -->
        <humanTask id="task_registerComplaint" name="登记投诉信息">
            <entryCriterion>
                <sentry>
                    <planItemOnPart sourceRef="casePlanModel"/>
                </sentry>
            </entryCriterion>
        </humanTask>

        <!-- 阶段 (包含子任务) -->
        <stage id="stage_investigation" name="深入调查阶段">
            <entryCriterion>
                <sentry>
                    <ifPart>
                        <condition>${severity == '严重'}</condition>
                    </ifPart>
                </sentry>
            </entryCriterion>
            <!-- 子任务 -->
        </stage>
    </casePlanModel>
</case>
```

## API 接口

### 1. 创建客户投诉案例

```bash
POST /api/complaint-cmmn/create
Content-Type: application/json

{
  "customerName": "张三",
  "complaintDetails": "购买的产品存在质量问题，要求退货退款",
  "severity": "严重",
  "initiator": "e001"
}
```

返回：
```json
{
  "caseInstanceId": "xxx",
  "caseDefinitionId": "customerComplaintCase:1:xxx",
  "businessKey": "COMPLAINT-1725541234567",
  "message": "投诉案例已创建，系统将根据严重程度自动规划处理流程"
}
```

### 2. 查询案例的计划项实例 (展示 CMMN 动态特性)

```bash
GET /api/complaint-cmmn/plan-items?caseInstanceId=xxx
```

返回每个计划项的状态：
- **Available**: 条件满足，可以触发
- **Active**: 正在执行
- **Completed**: 已完成
- **Terminated**: 已终止

### 3. 查询里程碑完成情况

```bash
GET /api/complaint-cmmn/milestones?caseInstanceId=xxx
```

### 4. 查询待办任务

```bash
GET /api/complaint-cmmn/tasks?userId=customerServiceManager
```

### 5. 完成任务

```bash
POST /api/complaint-cmmn/complete-task
Content-Type: application/json

{
  "taskId": "xxx",
  "variables": {
    "assignedAgent": "agent01"
  }
}
```

### 6. 手动触发计划项 (CMMN 特性)

```bash
POST /api/complaint-cmmn/trigger-plan-item
Content-Type: application/json

{
  "planItemInstanceId": "xxx"
}
```

### 7. 终止案例

```bash
POST /api/complaint-cmmn/terminate
Content-Type: application/json

{
  "caseInstanceId": "xxx"
}
```

### 8. 查询案例定义

```bash
GET /api/complaint-cmmn/case-definitions
```

### 9. 查询历史案例

```bash
GET /api/complaint-cmmn/historic-cases
```

## 运行方式

```bash
# 编译
cd a3504-flowable-cmmn
mvn clean package

# 运行
mvn spring-boot:run
```

## CMMN 关键 API

| API | 说明 |
|-----|------|
| CmmnRuntimeService | 案例运行时服务（创建案例、触发任务） |
| CmmnTaskService | 任务服务（查询/完成任务） |
| CmmnRepositoryService | 仓库服务（查询案例定义、部署） |
| CmmnHistoryService | 历史服务（查询历史案例） |

## CMMN 运行时操作

| 操作 | 方法 | 说明 |
|------|------|------|
| 创建案例 | start() | 启动案例实例 |
| 触发任务 | triggerPlanItemInstance() | 手动触发可用任务 |
| 启用任务 | startPlanItemInstance() | 将任务从 Available 变为 Active |
| 完成任务 | completeTask() | 完成人工任务 |
| 终止任务 | terminatePlanItemInstance() | 终止计划项 |
| 终止案例 | terminateCaseInstance() | 终止整个案例 |

## 技术栈

- Spring Boot 2.7.x
- Flowable 6.8.0 (BPMN + CMMN)
- MySQL
- MyBatis Plus
