package com.github.axinger.openobserve;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.time.LocalDateTime;

@SpringBootApplication
@Slf4j
public class OpenObserveApplication {

    public static void main(String[] args) {
        SpringApplication.run(OpenObserveApplication.class, args);
        MDC.put("traceId", "startup");
        try {
            log.info("✅ OpenObserve Demo 启动成功, 当前时间={}", LocalDateTime.now());
            log.info("📋 演示接口:");
            log.info("   GET  /openobserve/ping   健康检查");
            log.info("   GET  /openobserve/emit   触发各级别日志");
            log.info("");
            log.info("📡 采集方式 (二选一):");
            log.info("   方案一: OTel Agent  → ./agent/start.sh");
            log.info("   方案二: Fluent Bit  → docker compose up -d");
        } finally {
            MDC.remove("traceId");
        }
    }
}
