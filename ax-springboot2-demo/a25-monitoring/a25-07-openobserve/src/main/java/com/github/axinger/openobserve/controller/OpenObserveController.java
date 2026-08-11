package com.github.axinger.openobserve.controller;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 演示接口: 触发各级别日志, 用于被 OTel Agent 或 Fluent Bit 采集到 OpenObserve。
 */
@Slf4j
@RestController
@RequestMapping("/openobserve")
public class OpenObserveController {

    /**
     * 触发不同级别的日志, 演示 Agent 自动采集或 Fluent Bit 采集。
     */
    @GetMapping("/emit")
    public Map<String, Object> emitLogs() {
        Map<String, Object> result = new LinkedHashMap<>();
        MDC.put("traceId", UUID.randomUUID().toString());
        try {
            log.trace("这是一条 TRACE 日志");
            log.debug("这是一条 DEBUG 日志, 时间={}", System.currentTimeMillis());
            log.info("这是一条 INFO 日志, app=a46-openobserve-demo");
            log.warn("这是一条 WARN 日志");
            try {
                int x = 1 / 0;
            } catch (Exception e) {
                log.error("这是一条带异常的 ERROR 日志", e);
            }
            result.put("success", true);
            result.put("action", "emit");
            result.put("message", "已触发 trace/debug/info/warn/error 五级日志, 请稍候在 OpenObserve 中查看");
        } finally {
            MDC.clear();
        }
        return result;
    }

    /**
     * 健康 / 连通性检查。
     */
    @GetMapping("/ping")
    public Map<String, Object> ping() {
        Map<String, Object> result = new LinkedHashMap<>();
        MDC.put("traceId", UUID.randomUUID().toString());
        try {
            log.info("[healthcheck] ping from /openobserve/ping, {}", System.currentTimeMillis());
            result.put("success", true);
            result.put("message", "应用已启动, 日志已通过 OTel Agent 或 Fluent Bit 发往 OpenObserve");
        } finally {
            MDC.clear();
        }
        return result;
    }
}
