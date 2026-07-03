package com.github.axinger.controller;

import com.github.axinger.service.DelayMessageHandler;
import com.github.axinger.service.MessageService;
import com.github.axinger.model.MessageBody;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.redisson.api.RBlockingQueue;
import org.redisson.api.RDelayedQueue;
import org.redisson.api.RedissonClient;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 消息 Controller — 3 种消息模式 + 注解方式对比
 *
 * <pre>
 * 编程式 API:
 *   GET /message/topic/send         — RTopic 普通 Pub/Sub
 *   GET /message/sharded/send       — RShardedTopic 分片
 *   GET /message/delayed/send       — RDelayedQueue 延迟消息
 *   GET /message/stream/send        — RStream 持久化流
 *
 * 注解方式 (演示):
 *   GET /message/annotation/order   — 发送订单超时 → @RedissonDelayListener 自动消费
 *   GET /message/annotation/remind  — 发送到时提醒 → @RedissonDelayListener 自动消费
 * </pre>
 */
@Tag(name = "消息Demo", description = "普通消息 + 延迟消息 + Stream + 注解方式")
@RestController
@RequestMapping("/message")
public class MessageController {

    @Resource
    private MessageService svc;

    @Resource
    private DelayMessageHandler delayHandler;

    @Resource
    private RedissonClient redissonClient;

    // ==================== 编程式 API ====================

    @Operation(summary = "发送普通消息")
    @GetMapping("/topic/send")
    public Map<String, Object> sendTopic(@RequestParam(defaultValue = "Hello") String content) {
        svc.sendTopic(content);
        return Map.of("status", "ok", "type", "RTopic Pub/Sub");
    }

    @GetMapping("/sharded/send")
    public Map<String, Object> sendSharded(@RequestParam(defaultValue = "Hello") String content) {
        svc.sendSharded(content);
        return Map.of("status", "ok", "type", "RShardedTopic");
    }

    @Operation(summary = "发送延迟消息（编程式）")
    @GetMapping("/delayed/send")
    public Map<String, Object> sendDelayed(@RequestParam(defaultValue = "延迟消息") String content,
                                           @RequestParam(defaultValue = "5") long delay) {
        svc.sendDelayed(content, delay);
        return Map.of("status", "ok", "type", "RDelayedQueue (编程式)",
                "queue", MessageService.DELAY_QUEUE, "delaySeconds", delay);
    }

    @GetMapping("/stream/send")
    public Map<String, Object> sendStream(@RequestParam(defaultValue = "Hello") String content) {
        return Map.of("status", "ok", "type", "RStream", "msgId", svc.sendStream(content));
    }

    // ==================== 注解方式 ====================

    @Operation(summary = "[注解] 发送订单超时消息", description = "@RedissonDelayListener(value=\"delay:order:queue\", concurrency=2)")
    @GetMapping("/annotation/order")
    public Map<String, Object> sendOrderTimeout(@RequestParam(defaultValue = "ORD-1001") String orderNo) {
        RBlockingQueue<MessageBody> q = redissonClient.getBlockingQueue(DelayMessageHandler.ORDER_QUEUE);
        RDelayedQueue<MessageBody> dq = redissonClient.getDelayedQueue(q);
        dq.offer(MessageBody.ofDelayed("订单超时:" + orderNo, 3), 3, TimeUnit.SECONDS);
        return Map.of("status", "ok", "mode", "注解方式(@RedissonDelayListener)",
                "queue", DelayMessageHandler.ORDER_QUEUE, "concurrency", 2,
                "desc", "3秒后自动触发 handleOrderTimeout()");
    }

    @Operation(summary = "[注解] 发送到时提醒消息", description = "@RedissonDelayListener(\"delay:remind:queue\")")
    @GetMapping("/annotation/remind")
    public Map<String, Object> sendRemind(@RequestParam(defaultValue = "会议开始") String content) {
        RBlockingQueue<MessageBody> q = redissonClient.getBlockingQueue(DelayMessageHandler.REMIND_QUEUE);
        RDelayedQueue<MessageBody> dq = redissonClient.getDelayedQueue(q);
        dq.offer(MessageBody.ofDelayed(content, 5), 5, TimeUnit.SECONDS);
        return Map.of("status", "ok", "mode", "注解方式(@RedissonDelayListener)",
                "queue", DelayMessageHandler.REMIND_QUEUE, "concurrency", 1,
                "desc", "5秒后自动触发 handleRemind()");
    }

    @Operation(summary = "[注解] 查看消费结果", description = "对比注解方式和编程方式的消费结果")
    @GetMapping("/annotation/result")
    public Map<String, Object> annotationResult() {
        return Map.of(
                "programmatic", svc.getDelayedMessages(),
                "annotation_order", delayHandler.getOrderMessages(),
                "annotation_remind", delayHandler.getRemindMessages()
        );
    }

    // ==================== 查询 & 清空 ====================

    @GetMapping("/result")
    public Map<String, Object> result() {
        return svc.allMessages();
    }

    @DeleteMapping("/clear")
    public Map<String, Object> clear() {
        svc.clearAll();
        delayHandler.clear();
        return Map.of("status", "ok");
    }

    @Operation(summary = "消息模式对比概览")
    @GetMapping("/overview")
    public Map<String, Object> overview() {
        return Map.of(
                "title", "Redisson 消息系统",
                "RTopic", "Redis 2.0+ | Pub/Sub | 即发即忘",
                "RShardedTopic", "Redis 7.0+ | 分片 | 避免广播风暴",
                "RDelayedQueue", "Redis 2.0+ | ZSet延迟 | 定时投递",
                "RStream", "Redis 5.0+ | 持久化 | 消费者组+ACK",
                "编程式 vs 注解式", Map.of(
                        "编程式_API", "手动 new Thread + while(take()) — ~15行代码",
                        "注解方式(@RedissonDelayListener)", "1行注解自动注册 — 启动扫描 → 守护线程 → 反射回调"
                )
        );
    }
}
