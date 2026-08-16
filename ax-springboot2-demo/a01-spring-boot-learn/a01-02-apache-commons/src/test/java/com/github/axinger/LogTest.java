package com.github.axinger;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;

import java.util.Arrays;

@Slf4j
public class LogTest {

    @Test
    public void testLog() {
        String username = "张三";
// 使用 MessageFormatter 进行格式化，但不打印
        FormattingTuple format = MessageFormatter.format("用户 {} 登录了", username);

// 现在 formattedMessage 的值就是 "用户 张三 登录了"
        System.out.println(format.getMessage());
        System.out.println(Arrays.toString(format.getArgArray()));
        System.out.println(format.getThrowable());

        log.info(format.getMessage());
    }
}
