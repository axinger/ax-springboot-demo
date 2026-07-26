package com.github.axinger;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

/**
 * Logback 生产级日志演示应用
 *
 * <p>功能特性：
 * <ul>
 *   <li>通用日志按级别分离：debug.log / info.log / warn.log / error.log / all.log</li>
 *   <li>业务日志独立输出：order_info.log / order_error.log / payment_info.log / payment_error.log</li>
 *   <li>MDC 链路追踪：traceId / userId 贯穿所有日志</li>
 *   <li>异步日志：AsyncAppender 减少 IO 阻塞</li>
 *   <li>容器化友好：控制台始终输出到 stdout</li>
 * </ul>
 *
 * @author xing
 */
@Slf4j
@SpringBootApplication
public class A36LogbackApplication {

    private static final Logger orderLog = LoggerFactory.getLogger("ORDER_LOG");
    private static final Logger paymentLog = LoggerFactory.getLogger("PAYMENT_LOG");

    public static void main(String[] args) {
        SpringApplication.run(A36LogbackApplication.class, args);
    }

    /**
     * 应用启动完成后打印日志配置验证信息
     */
    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        log.info("========== 应用启动成功 ==========");
        log.info("日志路径: 请查看 logback-spring.xml 中 log.dir 配置");
        log.info("通用日志: debug.log / info.log / warn.log / error.log / all.log");
        log.info("业务日志: order_info.log / order_error.log / payment_info.log / payment_error.log");

        // 验证业务日志
        orderLog.info("ORDER_LOG 验证启动");
        paymentLog.info("PAYMENT_LOG 验证启动");

        log.info("===================================");
    }
}
