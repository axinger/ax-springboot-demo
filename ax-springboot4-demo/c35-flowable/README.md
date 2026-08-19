# c35-flowable - 工作流审批系统

基于 Spring Boot 4 + Flowable 8.0 + Vue3 的通用工作流审批系统。

## 技术栈

### 后端
- Spring Boot 4.1.0
- Flowable 8.0.0 (工作流引擎)
- MyBatis Plus 3.5.x (ORM框架)
- Spring Security (认证授权)
- MySQL 8.0+ (数据库)
- Knife4j / OpenAPI 3 (API文档)
- Lombok, Hutool, FastJSON2 (工具库)

### 前端
- Vue 3.4+
- Element Plus (UI组件库)
- Pinia (状态管理)
- Vue Router (路由)
- Axios (HTTP客户端)
- LogicFlow (流程设计器)
- Vite (构建工具)

## 项目结构

```
c35-flowable/
├── pom.xml                          # 父POM
├── README.md                        # 项目文档
├── c35-flowable-workflow/           # 后端模块
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/github/axinger/
│       │   ├── FlowableWorkflowApplication.java  # 启动类
│       │   ├── config/              # 配置类
│       │   │   ├── FlowableConfig.java           # Flowable配置
│       │   │   └── SecurityConfiguration.java    # 安全配置
│       │   ├── controller/          # REST控制器
│       │   │   ├── ProcessController.java        # 流程管理API
│       │   │   ├── TaskController.java           # 任务管理API
│       │   │   └── DesignController.java         # 流程设计API
│       │   ├── service/             # 业务逻辑层
│       │   │   ├── ProcessService.java           # 流程服务接口
│       │   │   ├── TaskService.java              # 任务服务接口
│       │   │   └── impl/                         # 服务实现
│       │   ├── entity/              # 数据库实体
│       │   │   ├── ProcessInstanceEntity.java    # 流程实例
│       │   │   ├── ApprovalRecordEntity.java     # 审批记录
│       │   │   └── ProcessDefinitionEntity.java  # 流程定义扩展
│       │   ├── mapper/              # MyBatis Mapper
│       │   ├── vo/                  # 视图对象
│       │   ├── dto/                 # 数据传输对象
│       │   ├── identity/            # 用户身份集成
│       │   │   ├── CompanyUserService.java       # 用户服务接口
│       │   │   └── CompanyUserServiceDefaultImpl.java
│       │   ├── listener/            # 流程监听器
│       │   │   ├── AssigneeAutoSetListener.java   # 自动设置审批人
│       │   │   ├── ProcessCompleteListener.java  # 流程完成监听
│       │   │   └── CcNotificationListener.java   # 抄送通知监听
│       │   ├── converter/           # 转换器
│       │   │   └── BpmnConverter.java            # JSON转BPMN XML
│       │   └── util/                # 工具类
│       │       └── SecurityUtils.java
│       └── resources/
│           ├── application.yml      # 主配置
│           ├── application-dev.yml  # 开发环境配置
│           ├── processes/           # BPMN流程定义文件
│           │   ├── expense-approval.bpmn20.xml    # 费用报销
│           │   ├── leave-approval.bpmn20.xml      # 请假审批
│           │   └── countersign-approval.bpmn20.xml # 会签流程
│           ├── mapper/              # MyBatis XML映射
│           └── sql/
│               └── init.sql         # 数据库初始化脚本
│
└── c35-flowable-frontend/           # 前端模块
    ├── package.json
    ├── vite.config.js
    ├── index.html
    └── src/
        ├── main.js                  # 入口文件
        ├── App.vue                  # 根组件
        ├── api/                     # API接口
        │   └── workflow.js
        ├── router/                  # 路由配置
        │   └── index.js
        ├── stores/                  # Pinia状态管理
        │   └── user.js
        ├── layout/                  # 布局组件
        │   ├── index.vue
        │   ├── SidebarItem.vue
        │   └── Breadcrumb.vue
        ├── views/                   # 页面组件
        │   ├── Dashboard.vue        # 工作台
        │   ├── ProcessDesign.vue    # 流程设计器
        │   ├── ProcessList.vue      # 流程定义列表
        │   ├── StartProcess.vue     # 发起流程
        │   ├── MyProcess.vue        # 我的流程
        │   ├── ProcessDetail.vue    # 流程详情
        │   ├── TodoTask.vue         # 待办任务
        │   ├── DoneTask.vue         # 已办任务
        │   ├── TaskDetail.vue       # 任务详情
        │   └── Monitor.vue          # 流程监控
        ├── utils/                   # 工具函数
        │   └── request.js
        └── assets/                  # 静态资源
            └── main.css
```

## 功能特性

### 1. 流程管理
- 流程定义部署（支持BPMN文件和前端设计JSON）
- 流程定义列表、挂起、激活
- 流程实例启动、查询、删除
- 流程图查看

### 2. 任务管理
- 待办任务查询
- 已办任务查询
- 任务审批（同意/拒绝）
- 任务转办
- 任务加签
- 任务签收/取消签收

### 3. 流程设计
- 可视化流程设计器（拖拽式）
- 支持节点类型：开始、审批、条件分支、抄送、结束
- 支持审批类型：或签、会签、依次审批
- 支持条件表达式配置
- JSON预览和部署

### 4. 审批模式
- **或签**：多人审批，一人同意即可通过
- **会签**：多人审批，全部同意才通过
- **依次审批**：按顺序依次审批
- **条件分支**：根据流程变量动态路由
- **发起人上级**：自动获取发起人直接上级作为审批人

### 5. 用户身份集成
- 通过 `CompanyUserService` 接口对接公司用户系统
- 支持角色、部门、用户等多种审批人类型
- 默认提供模拟数据实现

## 快速开始

### 后端启动

1. 创建数据库：
```sql
CREATE DATABASE flowable_demo DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

2. 执行初始化脚本：
```bash
mysql -u root -p flowable_demo < c35-flowable-workflow/src/main/resources/sql/init.sql
```

3. 修改数据库配置（application.yml）：
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/flowable_demo
    username: root
    password: your_password
```

4. 启动应用：
```bash
cd c35-flowable-workflow
mvn spring-boot:run
```

5. 访问API文档：http://localhost:8080/doc.html

### 前端启动

1. 安装依赖：
```bash
cd c35-flowable-frontend
npm install
```

2. 启动开发服务器：
```bash
npm run dev
```

3. 访问前端：http://localhost:3000

## REST API 概览

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/workflow/process/start` | POST | 启动流程实例 |
| `/api/workflow/process/my` | GET | 查询我的流程 |
| `/api/workflow/process/{id}` | GET | 查询流程详情 |
| `/api/workflow/process/{id}` | DELETE | 删除流程实例 |
| `/api/workflow/process/{id}/diagram` | GET | 获取流程图 |
| `/api/workflow/process/{id}/history` | GET | 查询审批历史 |
| `/api/workflow/process/{id}/progress` | GET | 查询审批进度 |
| `/api/workflow/definitions` | GET | 查询流程定义列表 |
| `/api/workflow/definition/{id}/xml` | GET | 获取流程定义XML |
| `/api/workflow/definition/{id}/suspend` | POST | 挂起流程定义 |
| `/api/workflow/definition/{id}/activate` | POST | 激活流程定义 |
| `/api/workflow/task/todo` | GET | 查询待办任务 |
| `/api/workflow/task/done` | GET | 查询已办任务 |
| `/api/workflow/task/{id}` | GET | 查询任务详情 |
| `/api/workflow/task/{id}/complete` | POST | 完成审批任务 |
| `/api/workflow/task/{id}/approve` | POST | 同意任务 |
| `/api/workflow/task/{id}/reject` | POST | 拒绝任务 |
| `/api/workflow/task/{id}/transfer` | POST | 转办任务 |
| `/api/workflow/task/{id}/add-sign` | POST | 加签 |
| `/api/workflow/task/{id}/claim` | POST | 签收任务 |
| `/api/workflow/design/deploy` | POST | 从设计JSON部署流程 |
| `/api/workflow/design/sample` | GET | 获取示例流程设计 |

## 流程变量说明

启动流程时可传入以下常用变量：

| 变量名 | 类型 | 说明 |
|--------|------|------|
| `initiator` | String | 发起人ID（自动设置） |
| `businessTitle` | String | 业务标题 |
| `amount` | Number | 金额（用于条件分支） |
| `approverList` | List | 会签/或签审批人列表 |
| `customApprover` | String | 自定义审批人 |
| `ccUserIds` | List | 抄送人ID列表 |

## 示例流程

### 1. 费用报销审批 (`expense_approval`)
- 发起人提交报销申请
- 直接上级审批
- 根据金额判断：
  - < 5000：直接通过
  - 5000-50000：需要财务审批
  - >= 50000：需要总经理审批

### 2. 请假审批 (`leave_approval`)
- 发起人提交请假申请
- 直接上级审批
- HR备案

### 3. 项目立项会签 (`countersign_approval`)
- 多部门会签
- 所有审批人都同意才通过

## 扩展开发

### 对接公司用户系统

实现 `CompanyUserService` 接口，替换默认实现：

```java
@Component
public class MyCompanyUserService implements CompanyUserService {
    @Override
    public List<String> findGroupIdsByUserId(String userId) {
        // 从公司用户系统查询
    }
    // ... 其他方法
}
```

### 自定义监听器

```java
@Component("myListener")
public class MyTaskListener implements TaskListener {
    @Override
    public void notify(DelegateTask delegateTask) {
        // 自定义逻辑
    }
}
```

## License

MIT License
