package com.github.axinger;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component("dataProcessor")
public class DataProcessor {

    public String process(String data) {
        log.info("DataProcessor 处理数据: {}", data);
        String result = "返回数据===: " + data.toUpperCase();
        log.info("DataProcessor 返回结果: {}", result);
        return result;
    }
}
