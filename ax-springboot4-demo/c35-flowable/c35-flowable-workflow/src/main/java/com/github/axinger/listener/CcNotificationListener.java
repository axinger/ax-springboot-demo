package com.github.axinger.listener;

import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

/**
 * 抄送通知监听器
 * 当流程执行到抄送节点时触发
 *
 * @author xing
 */
@Slf4j
@Component("ccNotificationListener")
public class CcNotificationListener implements JavaDelegate {

    @Override
    public void execute(DelegateExecution execution) {
        String processInstanceId = execution.getProcessInstanceId();
        String activityId = execution.getCurrentActivityId();
        String activityName = execution.getCurrentActivityName();

        log.info("抄送通知: processInstanceId={}, activityId={}, activityName={}",
                processInstanceId, activityId, activityName);

        // 获取抄送人列表
        Object ccUsers = execution.getVariable("ccUserIds");
        if (ccUsers instanceof java.util.List<?> userList) {
            for (Object userId : userList) {
                // TODO: 调用通知服务发送抄送通知
                log.info("发送抄送通知给用户: {}", userId);
                // notificationService.send(userId.toString(), "您有一条抄送通知: " + activityName);
            }
        }

        // 获取抄送消息
        Object ccMessage = execution.getVariable("ccMessage");
        if (ccMessage != null) {
            log.info("抄送消息: {}", ccMessage);
        }
    }
}
