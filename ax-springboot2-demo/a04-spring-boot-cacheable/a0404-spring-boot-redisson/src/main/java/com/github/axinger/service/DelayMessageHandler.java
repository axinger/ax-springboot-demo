package com.github.axinger.service;

import com.github.axinger.annotation.RedissonDelayListener;
import com.github.axinger.model.MessageBody;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 延迟消息处理器 — 注解方式示例
 *
 * <p>只需 @RedissonDelayListener 注解，启动时自动注册消费者线程。
 * 对比原始 API 方式（MessageService），代码量减少 80%。
 *
 * <pre>
 * 原始 API (MessageService):
 *   new Thread + while(running) + blockingQueue.take() = ~10 行
 *
 * 注解方式:
 *   @RedissonDelayListener("queue:name") = 1 行
 * </pre>
 */
@Slf4j
@Component
public class DelayMessageHandler {

    /** 订单超时队列 */
    public static final String ORDER_QUEUE = "delay:order:queue";

    /** 提醒推送队列 */
    public static final String REMIND_QUEUE = "delay:remind:queue";

    /** 已消费消息 — 供 API 查看 */
    private final List<MessageBody> orderMessages = new ArrayList<>();
    private final List<MessageBody> remindMessages = new ArrayList<>();

    /**
     * 订单超时处理 — 双线程并发消费
     * <p>场景: 下单后 30 分钟未支付, 发送超时消息 → 自动取消订单
     */
    @RedissonDelayListener(value = ORDER_QUEUE, concurrency = 2)
    public void handleOrderTimeout(MessageBody msg) {
        log.info("[订单超时] 处理订单: {}, 发送时间: {}, 投递时间: {}",
                msg.getContent(), msg.getSendTime(), msg.getDeliverTime());
        synchronized (orderMessages) {
            orderMessages.add(msg);
        }
    }

    /**
     * 到时提醒 — 单线程消费
     * <p>场景: 用户设置闹钟/提醒 → 延迟消息到期 → 推送通知
     */
    @RedissonDelayListener(REMIND_QUEUE)
    public void handleRemind(MessageBody msg) {
        log.info("[到时提醒] 推送通知: {}", msg.getContent());
        synchronized (remindMessages) {
            remindMessages.add(msg);
        }
    }

    // ========== 查询 ==========

    public List<MessageBody> getOrderMessages() {
        synchronized (orderMessages) { return new ArrayList<>(orderMessages); }
    }

    public List<MessageBody> getRemindMessages() {
        synchronized (remindMessages) { return new ArrayList<>(remindMessages); }
    }

    public void clear() {
        synchronized (orderMessages) { orderMessages.clear(); }
        synchronized (remindMessages) { remindMessages.clear(); }
    }
}
