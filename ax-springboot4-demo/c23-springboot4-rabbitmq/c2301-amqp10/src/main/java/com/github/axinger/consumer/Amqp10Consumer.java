package com.github.axinger.consumer;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.client.AmqpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * AMQP 1.0 消费者 (Spring AMQP 4.1 - spring-amqp-client)
 * 基于 Apache Qpid ProtonJ2 的流式 AmqpClient API
 *
 * 消费方式: amqpClient.from(address).receive()
 */
@Slf4j
@Component
public class Amqp10Consumer implements CommandLineRunner {

    private final AmqpClient amqpClient;

    @Value("${axinger.amqp10.queue:test-queue}")
    private String queueName;

    public Amqp10Consumer(AmqpClient amqpClient) {
        this.amqpClient = amqpClient;
    }

    @Override
    public void run(String... args) {
        // 启动消费循环
        consumeLoop();
    }

    /**
     * 持续消费消息
     */
    private void consumeLoop() {
        log.info("📩📩📩[AMQP 1.0 消费者启动] queue = {}", queueName);

        // 异步消费循环
        Runnable consumerTask = new Runnable() {
            @Override
            public void run() {
                while (!Thread.currentThread().isInterrupted()) {
                    try {
                        // 流式接收: amqpClient.from(queueName).timeout(Duration.ofSeconds(5)).receive()
                        var message = amqpClient.from(queueName)
                                .timeout(Duration.ofSeconds(5))
                                .receive()
                                .get();

                        if (message != null) {
                            log.info("📩📩📩[AMQP 1.0 收到] queue = {}, body = {}", queueName, message.getBody());
                        }
                    } catch (Exception e) {
                        if (!Thread.currentThread().isInterrupted()) {
                            log.error("❌ AMQP 1.0 消费异常: {}", e.getMessage());
                        }
                    }
                }
            }
        };

        // 启动消费线程
        Thread consumerThread = new Thread(consumerTask, "amqp10-consumer");
        consumerThread.setDaemon(true);
        consumerThread.start();
    }
}
