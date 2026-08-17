package com.github.axinger.controller;

import com.github.axinger.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Controller;

import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 定时推送控制器 —— 模拟系统通知
 */
@Slf4j
@Controller
@EnableScheduling
@RequiredArgsConstructor
public class ScheduledController {

    private final NotificationService notificationService;
    private final Random random = new Random();
    private final AtomicInteger counter = new AtomicInteger(0);

    private static final String[] SYSTEM_USERS = {"系统助手", "运维监控", "消息中心", "告警机器人"};
    private static final String[] MESSAGES = {
            "CPU 使用率超过 80%，请注意",
            "检测到异常登录，请确认",
            "数据库连接池已恢复",
            "新版本已发布，请及时更新",
            "定时任务执行成功",
            "内存使用率正常"
    };

    /**
     * 每 10 秒推送一条系统通知
     */
    @Scheduled(fixedRate = 10000)
    public void pushSystemNotice() {
        String from = SYSTEM_USERS[random.nextInt(SYSTEM_USERS.length)];
        String content = MESSAGES[random.nextInt(MESSAGES.length)];
        int count = counter.incrementAndGet();

        log.info("⏰ 定时推送 #{}: [{}] {}", count, from, content);
        notificationService.broadcast("notice", content + " (#" + count + ")");
    }
}
