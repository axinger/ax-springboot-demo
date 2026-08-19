package com.github.axinger.listener;

import com.github.axinger.identity.CompanyUserService;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.TaskListener;
import org.flowable.task.service.delegate.DelegateTask;
import org.springframework.stereotype.Component;

/**
 * 自动设置审批人监听器
 * 在任务创建时，根据流程变量自动设置审批人
 *
 * 使用场景：发起人的直接上级审批
 *
 * @author xing
 */
@Slf4j
@Component("assigneeAutoSetListener")
public class AssigneeAutoSetListener implements TaskListener {

    private final CompanyUserService companyUserService;

    public AssigneeAutoSetListener(CompanyUserService companyUserService) {
        this.companyUserService = companyUserService;
    }

    @Override
    public void notify(DelegateTask delegateTask) {
        // 获取发起人
        Object initiator = delegateTask.getVariable("initiator");
        if (initiator == null) {
            log.warn("任务[{}]未设置发起人变量initiator", delegateTask.getId());
            return;
        }

        // 自动获取发起人的直接上级作为审批人
        String supervisor = companyUserService.findDirectSupervisor(initiator.toString());
        if (supervisor != null) {
            log.info("任务[{}]自动设置审批人为发起人[{}]的直接上级[{}]",
                    delegateTask.getId(), initiator, supervisor);
            delegateTask.setAssignee(supervisor);
        } else {
            log.warn("发起人[{}]没有配置直接上级，任务[{}]无审批人",
                    initiator, delegateTask.getId());
        }

        // 设置任务发起人变量
        delegateTask.setVariable("taskInitiator", initiator);
    }
}
