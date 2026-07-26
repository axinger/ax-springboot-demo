package com.github.axinger;

import com.lmax.disruptor.ExceptionHandler;
import com.lmax.disruptor.dsl.Disruptor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PreDestroy;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Configuration
public class DisruptorConfig {

    /** RingBuffer 大小，2 的幂次以满足 Disruptor 要求 */
    private static final int BUFFER_SIZE = 1024;

    private Disruptor<OrderEvent> disruptor;

    @Bean
    public Disruptor<OrderEvent> disruptor() {
        OrderEventFactory factory = new OrderEventFactory();

        // 命名线程工厂：便于线程 dump 诊断（参考 Observability - Name threads consistently）
        ThreadFactory namedFactory = new NamedThreadFactory("disruptor-order");

        disruptor = new Disruptor<>(factory, BUFFER_SIZE, namedFactory);

        // 全局异常处理器：防止 EventHandler 异常导致 EventProcessor 线程终止（参考 Example 10）
        disruptor.setDefaultExceptionHandler(new LoggingExceptionHandler());

        // 绑定事件处理器
        disruptor.handleEventsWith(new OrderEventHandler());
        disruptor.start();
        log.info("Disruptor 已启动，RingBuffer 大小={}", BUFFER_SIZE);
        return disruptor;
    }

    /** 优雅关闭：应用停止时释放 Disruptor 线程，避免事件丢失与线程泄漏（参考 Example 2） */
    @PreDestroy
    public void shutdown() {
        if (disruptor != null) {
            log.info("Disruptor 正在关闭...");
            disruptor.shutdown();
            log.info("Disruptor 已关闭");
        }
    }

    @Bean
    public OrderEventProducer orderEventProducer(Disruptor<OrderEvent> disruptor) {
        return new OrderEventProducer(disruptor.getRingBuffer());
    }

    /** 命名线程工厂，提升线程 dump 可诊断性 */
    private static class NamedThreadFactory implements ThreadFactory {
        private final AtomicInteger threadNumber = new AtomicInteger(1);
        private final String namePrefix;

        NamedThreadFactory(String namePrefix) {
            this.namePrefix = namePrefix + "-thread-";
        }

        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, namePrefix + threadNumber.getAndIncrement());
            t.setDaemon(false);
            return t;
        }
    }

    /** 日志异常处理器：记录异常而非静默吞掉，避免 EventProcessor 线程意外终止 */
    private static class LoggingExceptionHandler implements ExceptionHandler<OrderEvent> {
        @Override
        public void handleEventException(Throwable ex, long sequence, OrderEvent event) {
            log.error("Disruptor 处理事件异常 sequence={}, orderId={}", sequence,
                    event != null ? event.getOrderId() : "null", ex);
        }

        @Override
        public void handleOnStartException(Throwable ex) {
            log.error("Disruptor 启动异常", ex);
        }

        @Override
        public void handleOnShutdownException(Throwable ex) {
            log.error("Disruptor 关闭异常", ex);
        }
    }
}
