package com.github.axinger.core.util;

import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class StringUtil {

    /**
     * 使用 {@code {}} 占位符格式化字符串，基于 SLF4J {@link org.slf4j.helpers.MessageFormatter} 实现。
     *
     * <p><b>占位符规则：</b></p>
     * <ul>
     *   <li>{@code {}} 为位置占位符，按参数顺序依次替换</li>
     *   <li>参数为 {@code null} 时输出字面量 {@code "null"}</li>
     *   <li>占位符多于参数：未匹配的 {@code {}} 保留原样</li>
     *   <li>参数多于占位符：多余参数忽略</li>
     * </ul>
     *
     * <p><b>示例：</b></p>
     * <pre>{@code
     * format("姓名={},年龄={}", "jim", 20);           // → "姓名=jim,年龄=20"
     * format("姓名={},年龄={},性别={}", "jim", 20);    // → "姓名=jim,年龄=20,性别={}"
     * format("hi {}", "a", "b", "c");                 // → "hi a"
     * format("值={}", null);                           // → "值=null"
     * format("hello");                                 // → "hello"
     * }</pre>
     *
     * @param template 包含 {@code {}} 占位符的模板字符串，为 {@code null} 时返回 {@code "null"}
     * @param params   用于替换占位符的参数列表
     * @return 格式化后的字符串
     */
    public static String format(String template, Object... params) {
        if (template == null) {
            return "null";
        }
        FormattingTuple format = MessageFormatter.format(template, params);
        return format.getMessage();
    }

    /**
     * 使用命名占位符 {@code {key}} 格式化字符串，通过 Map 提供键值对参数。
     *
     * <p><b>占位符规则：</b></p>
     * <ul>
     *   <li>{@code {key}} 为命名占位符，key 由 {@code Map} 提供</li>
     *   <li>Map 中不存在对应 key 或值为 {@code null} 时，保留 {@code {key}} 原样</li>
     * </ul>
     *
     * <p><b>示例：</b></p>
     * <pre>{@code
     * Map<String, Object> params = Map.of("name", "jim", "age", 20);
     *
     * // 完全匹配
     * format("姓名={name},年龄={age}", params);                // → "姓名=jim,年龄=20"`
     *
     * // 缺失 key：保留占位符
     * format("姓名={name},性别={sex}", params);                // → "姓名=jim,性别={sex}"
     *
     * // value 为 null：保留占位符
     * format("姓名={name}", Map.of("name", null));             // → "姓名={name}"
     *
     * // 空 Map：所有占位符保留
     * format("姓名={name}", Map.of());                         // → "姓名={name}"
     * }</pre>
     *
     * @param template  包含 {@code {key}} 占位符的模板字符串，为 {@code null} 时返回 {@code "null"}
     * @param paramsMap 用于替换占位符的 key-value 映射
     * @return 格式化后的字符串
     */
    public static String format(String template, Map<String, Object> paramsMap) {
        if (template == null) {
            return "null";
        }
        Pattern pattern = Pattern.compile("\\{(.+?)}");
        Matcher matcher = pattern.matcher(template);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String key = matcher.group(1);
            Object value = paramsMap.get(key);
            if (value == null) {
                // key 不存在或值为 null：保留占位符原样
                continue;
            }
            // Matcher.quoteReplacement 转义替换字符串中的 \ 和 $，避免被当作反向引用
            matcher.appendReplacement(result, Matcher.quoteReplacement(value.toString()));
        }
        // 追加模板末尾未被匹配的文本（含未替换的 "{key}" 占位符）
        matcher.appendTail(result);
        return result.toString();
    }


    /**
     * 将时间日期字符串转换成cron表达式
     *
     * @param dateStr
     * @return
     */
    public static String toCronExpression(String dateStr, Integer minute) {
        DateTimeFormatter localDateTimeFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        LocalDateTime date = LocalDateTime.parse(dateStr, localDateTimeFormat);
        if (minute != null) {
            date = date.plusMinutes(minute);
        }
        return date.getSecond() + " " + date.getMinute() + " " + date.getHour() + " " + date.getDayOfMonth() + " " + date.getMonthValue() + " " + "?";
    }

}
