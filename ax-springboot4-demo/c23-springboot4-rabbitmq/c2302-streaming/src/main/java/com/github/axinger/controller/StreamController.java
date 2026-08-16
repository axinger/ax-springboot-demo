package com.github.axinger.controller;

import com.github.axinger.service.StreamService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Stream 测试接口
 */
@RestController
@RequestMapping("/stream")
@RequiredArgsConstructor
public class StreamController {

    private final StreamService streamService;

    /**
     * 发送消息到 Stream
     * POST /stream/send?content=hello-stream
     */
    @PostMapping("/send")
    public Map<String, Object> send(@RequestParam String content) {
        streamService.send(content);
        return Map.of("success", true, "protocol", "RabbitMQ Stream", "stream", "my-stream", "content", content);
    }
}
