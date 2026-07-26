package com.github.axinger.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * MDC 链路追踪演示 Controller
 * 展示同步和异步场景下的 traceId 传递效果
 *
 * @author xing
 */
@Slf4j
@RestController
@RequestMapping("/demo")
public class DemoController {

    @Autowired
    @Qualifier("mdcExecutor")
    private Executor mdcExecutor;

    /**
     * 测试 MDC 链路追踪（同步）
     */
    @GetMapping("/test1")
    public Map<String, Object> test() {
        log.info("同步请求处理完成, traceId={}", org.slf4j.MDC.get("traceId"));

        Map<String, Object> result = new HashMap<>();
        result.put("message", "success");
        return result;
    }

    /**
     * 测试 MDC 链路追踪（异步 - 使用 mdcExecutor 线程池）
     */
    @GetMapping("/async-test")
    public Map<String, Object> asyncTest() {
        log.info("主线程开始, traceId={}", org.slf4j.MDC.get("traceId"));

        CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
            log.info("异步线程处理, traceId={}", org.slf4j.MDC.get("traceId"));
        }, mdcExecutor);

        future.join();
        log.info("主线程结束, traceId={}", org.slf4j.MDC.get("traceId"));

        Map<String, Object> result = new HashMap<>();
        result.put("message", "async-success");
        return result;
    }

    /**
     * 测试异常日志
     */
    @GetMapping("/error")
    public void error() {
        log.info("即将抛出异常");
        throw new RuntimeException("测试异常日志");
    }
}
