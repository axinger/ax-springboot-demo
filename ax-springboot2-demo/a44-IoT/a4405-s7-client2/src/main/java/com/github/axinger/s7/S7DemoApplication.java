package com.github.axinger.s7;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * S7 PLC Demo 启动类 — Future-Proof 版（字段直接写 S7 地址，不依赖模板）
 */
@SpringBootApplication
public class S7DemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(S7DemoApplication.class, args);
        System.out.println("====== S7 Demo (Future-Proof) 启动完成 ======");
    }
}
