package com.github.axinger.listener;

import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.event.FlowableEngineEntityEvent;
import org.flowable.engine.delegate.event.FlowableEngineEventType;
import org.flowable.engine.delegate.event.FlowableEvent;
import org.flowable.engine.delegate.event.FlowableEventListener;
import org.flowable.engine.impl.persistence.entity.ExecutionEntity;
import org.springframework.stereotype.Component;

/**
 * 流程完成监听器
 * 监听流程结束事件，更新业务状态
 *
 * @author xing
 */
@Slf4j
@Component
public class ProcessCompleteListener implements FlowableEventListener {

    @Override
    public void onEvent(FlowableEvent event) {
        if (event.getType() == FlowableEngineEventType.PROCESS_COMPLETED) {
            FlowableEngineEntityEvent entityEvent = (FlowableEngineEntityEvent) event;
            ExecutionEntity execution = (ExecutionEntity) entityEvent.getEntity();
            String processInstanceId = execution.getProcessInstanceId();
            log.info("流程实例[{}]已完成", processInstanceId);

            // TODO: 更新业务状态为已完成
        }
    }

    @Override
    public boolean isFailOnException() {
        return false;
    }

    @Override
    public boolean isFireOnTransactionLifecycleEvent() {
        return false;
    }

    @Override
    public String getOnTransaction() {
        return null;
    }
}
