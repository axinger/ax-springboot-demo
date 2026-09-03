package com.github.axinger;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Arthas Spring Boot 演示应用
 * <p>
 * Arthas 是 Java 诊断利器，本模块演示如何在 Spring Boot 2.x 中集成 arthas-spring-boot-starter，
 * 并提供一系列诊断端点供 Arthas 命令（watch / trace / stack / tt / thread / jad / heapdump 等）在线排查。
 * </p>
 *
 * @author xing
 * @see <a href="https://arthas.aliyun.com/">Arthas 官方文档</a>
 */
@SpringBootApplication
public class A0712ArthasApplication {

    public static void main(String[] args) {
        SpringApplication.run(A0712ArthasApplication.class, args);
    }

}
