package com.github.axinger;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Flowable CMMN 案例管理演示应用
 *
 * 演示内容:
 * 1. CMMN 案例定义 - 客户投诉处理
 * 2. Stage (阶段) - 初步处理/调查/解决
 * 3. Milestone (里程碑) - 进度跟踪
 * 4. Sentry (哨兵) - 条件触发
 * 5. PlanItemInstance - 动态任务管理
 *
 * CMMN vs BPMN:
 * - BPMN: 预定义流程，按固定路径执行
 * - CMMN: 运行时动态，根据条件灵活触发任务
 */
@SpringBootApplication
public class A3504FlowableCmmnApplication {

    public static void main(String[] args) {
        SpringApplication.run(A3504FlowableCmmnApplication.class, args);
        System.out.println("=================================================");
        System.out.println("  Flowable CMMN 案例管理演示应用启动成功！");
        System.out.println("  端口: 13506");
        System.out.println("  API文档: http://localhost:13506/api/complaint-cmmn");
        System.out.println("=================================================");
    }
}
