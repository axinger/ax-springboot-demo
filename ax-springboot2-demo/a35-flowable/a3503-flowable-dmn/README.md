# a3503-flowable-dmn - Flowable DMN 决策表演示

## 项目概述

本项目演示 Flowable DMN（Decision Model and Notation）决策表的使用，通过报销审批路由决策场景，展示如何将业务决策规则从 BPMN 流程中解耦。

## 与 a3501-flowable-basic 的对比

特性

a3501-flowable-basic

a3503-flowable-dmn

决策方式

BPMN 排他网关硬编码

DMN 决策表

修改规则

改 XML + 重新部署

改 DMN 文件即可

决策维度

仅金额

金额 + 部门级别 + 费用类型

规则复用

不可复用

可复用到多个流程

业务人员维护

需要开发介入

可用 DMN 编辑器修改

## DMN 决策表规则

### 输入条件

输入

类型

可选值

amount

decimal

任意金额

deptLevel

string

核心 / 普通

expenseType

string

日常 / 差旅 / 招待

### 输出结果

输出

类型

说明

approvalRoute

string

审批路线：route_a / route_b / route_c / route_d

needViceManager

boolean

是否需要副总审批

needGeneralManager

boolean

是否需要总经理审批

riskLevel

string

风险等级：低 / 中 / 高

routeDesc

string

路线说明

### 决策规则表

```
┌───────────────┬──────────┬──────────┬──────────────┬──────────────┬───────────────┬──────────┐
│ 金额范围       │ 部门级别  │ 费用类型  │ 审批路线      │ 需要副总      │ 需要总经理     │ 风险等级  │
├───────────────┼──────────┼──────────┼──────────────┼──────────────┼───────────────┼──────────┤
│ <= 1000       │ 任意     │ 日常     │ route_a      │ false        │ false         │ 低       │
│ <= 1000       │ 任意     │ 差旅     │ route_b      │ true         │ false         │ 中       │
│ <= 1000       │ 任意     │ 招待     │ route_b      │ true         │ false         │ 中       │
│ 1000~5000     │ 普通     │ 任意     │ route_b      │ true         │ false         │ 中       │
│ 1000~5000     │ 核心     │ 任意     │ route_c      │ true         │ true          │ 中       │
│ > 5000        │ 任意     │ 日常     │ route_c      │ true         │ true          │ 高       │
│ > 5000        │ 任意     │ 差旅     │ route_c      │ true         │ true          │ 高       │
│ > 5000        │ 任意     │ 招待     │ route_d      │ true         │ true          │ 高       │
└───────────────┴──────────┴──────────┴──────────────┴──────────────┴───────────────┴──────────┘
```

### 审批路线说明

路线

审批路径

适用场景

route_a

直接财务审核

小额日常费用

route_b

副总审核 → 财务审核

差旅/招待/中等金额普通部门

route_c

副总审核 → 总经理审核 → 财务审核

大额日常/差旅/中等金额核心部门

route_d

副总审核 → 总经理审核 → 财务审核(加强)

大额招待费

## BPMN 流程说明

```
开始 → 提交报销申请 → 部门领导审核 → [DMN业务规则任务: 决策审批路由]
                                                    │
                          ┌─────────────────────────┼─────────────────────────┐
                          │                         │                         │
                     route_a                   route_b                 route_c/d
                    (直接财务)              (副总→财务)         (副总→总经理→财务)
```

关键节点：`businessRuleTask` 调用 DMN 决策表，结果写入 `dmnResult` 流程变量。

## API 接口

### 1. 测试 DMN 决策（不启动流程）

```bash
POST /api/expense-dmn/evaluate
Content-Type: application/json

{
  "amount": 800,
  "deptLevel": "普通",
  "expenseType": "日常"
}
```

返回：

```json
{
  "input": { "amount": 800, "deptLevel": "普通", "expenseType": "日常" },
  "output": {
    "approvalRoute": "route_a",
    "needViceManager": false,
    "needGeneralManager": false,
    "riskLevel": "低",
    "routeDesc": "小额日常费用，直接财务审核"
  }
}
```

### 2. 启动报销审批流程

```bash
POST /api/expense-dmn/start
Content-Type: application/json

{
  "applicant": "e001",
  "amount": 3000,
  "title": "出差报销",
  "description": "北京出差3天",
  "deptLevel": "普通",
  "expenseType": "差旅"
}
```

### 3. 查询待办任务

```bash
GET /api/expense-dmn/tasks?userId=e002
```

### 4. 完成任务

```bash
POST /api/expense-dmn/complete
Content-Type: application/json

{
  "taskId": "xxx",
  "userId": "e002",
  "comment": "同意"
}
```

### 5. 查询已部署的决策表

```bash
GET /api/expense-dmn/decisions
```

### 6. 查询流程定义

```bash
GET /api/expense-dmn/process-definitions
```

## 运行方式

```bash
# 编译
cd a3503-flowable-dmn
mvn clean package

# 运行
mvn spring-boot:run
```

## 修改决策规则

修改 `src/main/resources/dmn/expense-approval-route.dmn.xml` 中的规则，重启应用即可生效。

也可以使用 Flowable Modeler 或 DMN 编辑器可视化编辑决策表。

## 技术栈

-   Spring Boot 2.7.x
-   Flowable 6.8.0 (BPMN + DMN)
-   MySQL
-   MyBatis Plus