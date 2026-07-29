package com.github.axinger;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

/**
 * 文件变更监控路由（file-watch 组件）
 * 事件类型：CREATE(创建) / MODIFY(修改) / DELETE(删除)
 */
@Component
public class FileChangeRoute extends RouteBuilder {

    @Override
    public void configure() throws Exception {
        from("file-watch:input?events=CREATE,MODIFY,DELETE")
                // 过滤临时文件（如编辑器生成的 ~ 结尾文件）
                .filter(exchange -> {
                    String fileName = exchange.getIn().getHeader("CamelFileName", String.class);
                    return fileName != null && !fileName.endsWith("~");
                })
                // 幂等过滤：跳过重复事件，避免 MODIFY 多次触发重复处理
                .idempotentConsumer(header("CamelFileName"), org.apache.camel.support.processor.idempotent.MemoryIdempotentRepository.memoryIdempotentRepository(200))
                .log("文件变更事件: ${header.CamelFileEventType}, 文件: ${header.CamelFileName}")
                .process(exchange -> {
                    String fileName = exchange.getIn().getHeader("CamelFileName", String.class);
                    String body = exchange.getIn().getBody(String.class);
                    log.info("处理文件变更: fileName={}, body长度={}", fileName, body != null ? body.length() : 0);
                })
                .to("file:output2");
    }
}
