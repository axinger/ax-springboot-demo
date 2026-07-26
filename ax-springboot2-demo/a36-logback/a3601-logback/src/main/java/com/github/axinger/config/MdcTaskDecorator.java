package com.github.axinger.config;

import org.slf4j.MDC;
import org.springframework.core.task.TaskDecorator;

import java.util.Map;

/*
 * 解决 MDC 在异步线程中丢失的问题。
 * <p>
 * 使用方式：
 * <pre>
 *     // 方式1：使用 ThreadPoolTaskExecutor 时设置
 *     executor.setTaskDecorator(new MdcTaskDecorator());
 *
 *     // 方式2：CompletableFuture 手动传递
 *     Map<String, String> context = MDC.getCopyOfContextMap();
 *     CompletableFuture.runAsync(() -> {
 *         MDC.setContextMap(context);
 *         log.info("异步日志可以正常获取 traceId");
 *     });
 * </pre>
 *
 * @author xing
 */
public class MdcTaskDecorator implements TaskDecorator {

    @Override
    public Runnable decorate(Runnable runnable) {
        // 捕获当前线程的 MDC 上下文
        Map<String, String> contextMap = MDC.getCopyOfContextMap();
        return () -> {
            try {
                // 将 MDC 上下文设置到子线程
                if (contextMap != null) {
                    MDC.setContextMap(contextMap);
                }
                runnable.run();
            } finally {
                // 执行完后清理，避免线程池复用导致的污染
                MDC.clear();
            }
        };
    }
}
