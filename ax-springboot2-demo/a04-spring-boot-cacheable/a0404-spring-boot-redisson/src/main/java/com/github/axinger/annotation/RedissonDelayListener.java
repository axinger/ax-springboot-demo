package com.github.axinger.annotation;

import java.lang.annotation.*;

/**
 * Redisson 延迟消息监听注解 — 类似 @KafkaListener 风格
 *
 * <pre>{@code
 * @Component
 * public class OrderDelayHandler {
 *
 *     // 订单超时取消 — 30分钟后检查
 *     @RedissonDelayListener(value = "delay:order:queue", concurrency = 2)
 *     public void handleOrderTimeout(MessageBody msg) {
 *         log.info("订单超时处理: {}", msg);
 *     }
 *
 *     // 提醒推送 — 单线程消费
 *     @RedissonDelayListener("delay:remind:queue")
 *     public void handleRemind(MessageBody msg) {
 *         log.info("到时提醒: {}", msg);
 *     }
 * }
 * }</pre>
 *
 * <p>原理: BeanPostProcessor 扫描 → 创建 RDelayedQueue 消费者线程 → 阻塞 take() → 反射调用方法
 * <p>生命周期: 应用启动自动注册, @PreDestroy 统一关闭
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RedissonDelayListener {

    /** 延迟队列名称 */
    String value();

    /** 消费者线程数, 默认 1 */
    int concurrency() default 1;
}
