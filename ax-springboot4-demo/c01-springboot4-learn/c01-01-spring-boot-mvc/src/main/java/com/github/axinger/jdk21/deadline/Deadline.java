package com.github.axinger.jdk21.deadline;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Callable;
import java.util.concurrent.StructuredTaskScope;

/**
 * 07: 别把超时当魔法数字
 * <p>
 * setReadTimeout(5000) 复制粘贴到十五个文件里，不是超时策略。
 * 那是十五个各自独立的猜测，没有一个知道用户已经放弃了。
 * <p>
 * 新写法: 给整个请求一个预算，然后把剩下的分给每一步。
 * 用 ScopedValue 传播截止时间，每个调用点自动感知剩余时间。
 * <p>
 * 用法:
 * <pre>
 * Deadline.within(Duration.ofSeconds(8), () -> {
 *     var auth = authService.authenticate(token);   // 自动知道还剩多少时间
 *     var pricing = pricingService.price(order);    // 自动知道还剩多少时间
 *     return pricing;
 * });
 * </pre>
 */
public final class Deadline {

    /** 请求的截止时间 */
    static final ScopedValue<Instant> END = ScopedValue.newInstance();

    private Deadline() {
    }

    /**
     * 在指定时间内执行任务，超时自动抛出异常。
     * <p>
     * 使用 StructuredTaskScope 实现真正的超时中断:
     * 超时后所有子任务都会被取消。
     *
     * @param total 总时间预算
     * @param body  要执行的任务
     * @return 任务结果
     * @throws Exception 超时或任务本身抛出的异常
     */
    public static <T> T within(Duration total, Callable<T> body) throws Exception {
        Instant end = Instant.now().plus(total);
        try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {
            var task = scope.fork(() -> ScopedValue.where(END, end).call(body));
            scope.joinUntil(end);
            scope.throwIfFailed();
            return task.get();
        }
    }

    /**
     * 获取剩余的截止时间。
     *
     * @return 剩余时间，如果未设置则返回 Duration.ZERO
     */
    public static Duration remaining() {
        Instant end = END.orElse(Instant.now());
        Duration remaining = Duration.between(Instant.now(), end);
        return remaining.isNegative() ? Duration.ZERO : remaining;
    }

    /**
     * 检查是否还有剩余时间。
     *
     * @return true 如果还有剩余时间
     */
    public static boolean hasTimeRemaining() {
        return remaining().toMillis() > 0;
    }
}
