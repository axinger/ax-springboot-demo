package com.github.axinger.misc;

import com.github.axinger.core.util.StringUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

/**
 * 工具（Tool）测试。
 * <p>
 * 合并来源：{@code AxingerToolTests} —— 自定义 {@link StringUtil#format} 模板引擎。
 */
public class AxingerToolTests {

    /**
     * 来源：AxingerToolTests#test1
     * 自定义 StringUtil.format 模板引擎：命名占位符与可变参数两种用法。
     */
    @Test
    @Order(1)
    @DisplayName("StringUtil.format 模板引擎：命名占位符与可变参数")
    void stringTemplateFormat() {
        String template = "姓名={name},年龄={age},性别={sex}";
        Map<String, Object> params = new HashMap<>();
        params.put("name", "jim");
        params.put("age", 20);
        System.out.println(StringUtil.format(template, params));

        System.out.println("===================");
        System.out.println(StringUtil.format("姓名={},年龄={},性别={}", "jim", 20));
    }
}
