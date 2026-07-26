package com.github.axinger;

import com.lmax.disruptor.EventHandler;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class OrderEventHandler implements EventHandler<OrderEvent> {

    @Override
    public void onEvent(OrderEvent event, long sequence, boolean endOfBatch) {
        // 捕获异常，防止 EventProcessor 线程因未处理异常而终止（参考 Example 10）
        try {
            processOrder(event);
        } catch (Exception ex) {
            // 仅记录并继续处理下一条；全局异常处理器会额外兜底
            log.error("订单处理失败 sequence={}, orderId={}", sequence, event.getOrderId(), ex);
        }
    }

    private void processOrder(OrderEvent orderEvent) {
        log.info("处理订单: orderId={}, userId={}, price={}",
                orderEvent.getOrderId(), orderEvent.getUserId(), orderEvent.getPrice());

        // 假设订单处理通过后更新订单状态
        orderEvent.setStatus("已支付");

        // 模拟库存扣减逻辑
        reduceInventory(orderEvent);

        log.info("订单处理完成: orderId={}, status={}", orderEvent.getOrderId(), orderEvent.getStatus());
    }

    private void reduceInventory(OrderEvent orderEvent) {
        log.info("扣减库存: orderId={}", orderEvent.getOrderId());
        // 假设库存扣减成功
    }
}
