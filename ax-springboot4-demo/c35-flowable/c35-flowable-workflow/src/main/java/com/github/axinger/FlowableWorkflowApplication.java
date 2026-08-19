package com.github.axinger;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Flowable 8.0 工作流审批系统主应用
 *
 * @author xing
 */
@SpringBootApplication
@MapperScan("com.github.axinger.mapper")
public class FlowableWorkflowApplication {

    public static void main(String[] args) {
        SpringApplication.run(FlowableWorkflowApplication.class, args);
    }
}
