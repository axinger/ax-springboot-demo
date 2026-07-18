package com.github.axinger.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@Slf4j
public class Job {

    @Scheduled(cron = "0/5 * * * * *")
    public void test1() {
        log.info("info日志={}", LocalDateTime.now());
        log.error("error日志={}", LocalDateTime.now());
        log.debug("debug日志={}", LocalDateTime.now());
        log.warn("warn日志={}", LocalDateTime.now());
        log.trace("trace日志={}", LocalDateTime.now());
    }
}
