package com.github.axinger.mqtt;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 系统推送模拟器 —— 定时向 RabbitMQ 发送消息，模拟服务端主动推送
 * 前端浏览器订阅 /topic/notice 即可收到
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SystemPushSimulator implements CommandLineRunner {

    private final StompClient stompClient;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private final Random random = new SecureRandom();

    private static final String[] SYSTEM_USERS = {"系统助手", "运维监控", "消息中心", "告警机器人"};
    private static final String[] MESSAGES = {
            "CPU 使用率超过 80%，请注意",
            "检测到异常登录，IP: 192.168.101." + new Random(100).nextInt(255),
            "数据库连接池已恢复",
            "新版本 v2.3.1 已发布，请及时更新",
            "定时任务执行成功，耗时 1.2s",
            "内存使用率正常",
            "收到新的工单 #20260816，请处理"
    };

    @Override
    public void run(String... args) {
        log.info("🚀 系统推送模拟器启动，每 5 秒推送一条消息...");
        // 延迟 3 秒后开始，每 5 秒推送一条
        scheduler.scheduleAtFixedRate(this::pushSystemNotice, 3, 5, TimeUnit.SECONDS);
    }

    /**
     * 推送系统通知 (广播到所有订阅者)
     */
    private void pushSystemNotice() {
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("type", "system");
            message.put("from", SYSTEM_USERS[random.nextInt(SYSTEM_USERS.length)]);
            message.put("content", MESSAGES[random.nextInt(MESSAGES.length)]);
            message.put("time", LocalDateTime.now().toString());
            message.put("level", randomLevel());

            // 广播到 /topic/notice，所有订阅该主题的客户端都会收到
            stompClient.send("/topic/notice", message);
        } catch (Exception e) {
            log.error("推送系统通知失败: {}", e.getMessage());
        }
    }

    private String level = "info";
    private String randomLevel() {
        String[] levels = {"info", "warning", "error"};
        level = levels[random.nextInt(levels.length)];
        return level;
    }
}
