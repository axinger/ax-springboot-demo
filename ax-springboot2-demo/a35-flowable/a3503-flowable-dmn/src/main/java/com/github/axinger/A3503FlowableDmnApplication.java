package com.github.axinger;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Flowable DMN 决策表演示应用
 *
 * 演示内容:
 * 1. DMN 决策表定义报销审批路由规则
 * 2. BPMN 流程通过 businessRuleTask 调用 DMN 决策
 * 3. 支持多维度决策（金额 + 部门级别 + 费用类型）
 */
@SpringBootApplication
public class A3503FlowableDmnApplication {

    public static void main(String[] args) {
        SpringApplication.run(A3503FlowableDmnApplication.class, args);
        System.out.println("=================================================");
        System.out.println("  Flowable DMN 决策表演示应用启动成功！");
        System.out.println("  端口: 13505");
        System.out.println("  API文档: http://localhost:13505/api/expense-dmn");
        System.out.println("=================================================");
    }
}
