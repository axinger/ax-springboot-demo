package com.github.axinger.sim;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * S7 PLC 模拟服务端 — 启动后监听 102 端口，客户端可连
 */
@SpringBootApplication
public class S7ServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(S7ServerApplication.class, args);
        System.out.println("====== S7 模拟服务端启动完成 (端口 102) ======");
    }
}
