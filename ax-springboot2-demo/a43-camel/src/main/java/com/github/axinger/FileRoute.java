package com.github.axinger;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

/**
 * 文件传输路由：从 input 目录读取文件，处理后写入 output1 目录。
 *
 * <p>常用 file 组件参数：
 * <ul>
 *   <li>noop=true — 保留原文件不删除（适合测试）</li>
 *   <li>delete=true — 处理后删除原文件</li>
 *   <li>recursive=true — 递归子目录</li>
 *   <li>include=.*\.txt — 过滤文件类型</li>
 *   <li>delay=5000 — 轮询间隔（毫秒）</li>
 * </ul>
 */
@Component
public class FileRoute extends RouteBuilder {

    @Override
    public void configure() throws Exception {
        from("file:input?noop=true")
                .log("处理文件: ${header.CamelFileName}")
                .process(exchange -> {
                    String fileName = exchange.getIn().getHeader("CamelFileName", String.class);
                    String body = exchange.getIn().getBody(String.class);
                    log.info("读取文件: fileName={}, body长度={}", fileName, body != null ? body.length() : 0);
                })
                .to("file:output1");
    }
}
