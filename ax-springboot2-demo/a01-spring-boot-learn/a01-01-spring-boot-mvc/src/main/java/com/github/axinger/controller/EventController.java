package com.github.axinger.controller;

import cn.hutool.core.date.StopWatch;
import cn.hutool.extra.spring.SpringUtil;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEvent;
import org.springframework.context.event.EventListener;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@RestController
@RequestMapping("/event")
public class EventController {

    @GetMapping("/test1")
    public Object test(String name) {

        StopWatch stopWatch = new StopWatch();
        stopWatch.start();
        log.info("发送事件：{},线程={}", name, Thread.currentThread().getName());
        SpringUtil.publishEvent(new MyApplicationEvent(name));
        stopWatch.stop();
        return Map.of("耗时", stopWatch.getTotalTimeSeconds());
    }

    public static class MyApplicationEvent extends ApplicationEvent {
        public MyApplicationEvent(Object source) {
            super(source);
        }
    }

    /// 不是主线程，但也不是异步线程 是同步执行的，
    /// 它运行在发布事件的线程上（即调用 ApplicationEventPublisher.publishEvent() 的那个线程），而不是 JVM 的主线程（main 线程）。
    @SneakyThrows
    @EventListener
    public void listen(MyApplicationEvent event) {
        log.info("接收到事件：{},线程={}", event.getSource(), Thread.currentThread().getName());
        TimeUnit.SECONDS.sleep(5);
    }

    @SneakyThrows
    @TransactionalEventListener(fallbackExecution = true)
    public void listen2(MyApplicationEvent event) {
        log.info("事务,接收到事件：{},线程={}", event.getSource(), Thread.currentThread().getName());
        TimeUnit.SECONDS.sleep(5);
    }
}
