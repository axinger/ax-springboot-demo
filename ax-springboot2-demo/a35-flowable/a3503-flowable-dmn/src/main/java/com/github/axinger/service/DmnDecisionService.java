package com.github.axinger.service;

import lombok.extern.slf4j.Slf4j;
import org.flowable.dmn.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DMN 决策执行服务
 *
 * 封装 DMN 决策表的查询和执行逻辑
 * 使用 Flowable 6.8.0 的 DMN API
 */
@Service
@Slf4j
public class DmnDecisionService {

    @Autowired
    private DmnRepositoryService dmnRepositoryService;

    @Autowired
    private org.flowable.dmn.api.DmnDecisionService flowableDmnDecisionService;

    /**
     * 查询所有已部署的决策表
     */
    public List<DmnDecision> listDecisionTables() {
        return dmnRepositoryService.createDecisionQuery()
                .latestVersion()
                .orderByDecisionKey()
                .asc()
                .list();
    }

    /**
     * 查询所有 DMN 部署
     */
    public List<DmnDeployment> listDeployments() {
        return dmnRepositoryService.createDeploymentQuery()
                .orderByDeploymentTime()
                .desc()
                .list();
    }

    /**
     * 执行报销审批路由决策
     *
     * @param amount      报销金额
     * @param deptLevel   部门级别
     * @param expenseType 费用类型
     * @return 决策结果 Map，包含:
     *         - approvalRoute: 审批路线
     *         - needViceManager: 是否需要副总审批
     *         - needGeneralManager: 是否需要总经理审批
     *         - riskLevel: 风险等级
     *         - routeDesc: 路线说明
     */
    public Map<String, Object> evaluateExpenseApprovalRoute(BigDecimal amount,
                                                            String deptLevel,
                                                            String expenseType) {
        // 准备输入变量
        Map<String, Object> variables = new HashMap<>();
        variables.put("amount", amount);
        variables.put("deptLevel", deptLevel);
        variables.put("expenseType", expenseType);

        log.info("执行DMN决策 - 金额: {}, 部门级别: {}, 费用类型: {}",
                amount, deptLevel, expenseType);

        // 执行决策表 - 使用 ExecuteDecisionBuilder
        Map<String, Object> decisionResult = flowableDmnDecisionService.executeWithSingleResult(
                flowableDmnDecisionService.createExecuteDecisionBuilder()
                        .decisionKey("expenseApprovalDecision")
                        .variables(variables)
        );

        log.info("DMN决策结果 - 路线: {}, 需要副总: {}, 需要总经理: {}, 风险等级: {}, 说明: {}",
                decisionResult.get("approvalRoute"),
                decisionResult.get("needViceManager"),
                decisionResult.get("needGeneralManager"),
                decisionResult.get("riskLevel"),
                decisionResult.get("routeDesc"));

        return decisionResult;
    }

    /**
     * 执行指定决策表的决策
     */
    public Map<String, Object> evaluateDecision(String decisionKey, Map<String, Object> variables) {
        Map<String, Object> decisionResult = flowableDmnDecisionService.executeWithSingleResult(
                flowableDmnDecisionService.createExecuteDecisionBuilder()
                        .decisionKey(decisionKey)
                        .variables(variables)
        );

        return decisionResult;
    }
}
