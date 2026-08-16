package com.github.axinger.tool.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class StringUtil {

    /**
     * 使用 {@code {}} 占位符格式化字符串，行为与 SLF4J 日志格式化保持一致。
     *
     * <p><b>占位符规则：</b></p>
     * <ul>
     *   <li>{@code {}} 为位置占位符，按参数顺序依次替换</li>
     *   <li>参数为 {@code null} 时输出字面量 {@code "null"}</li>
     * </ul>
     *
     * <p><b>与 SLF4J 一致的处理策略：</b></p>
     * <ul>
     *   <li>占位符多于参数：未匹配的 {@code {}} 保留原样</li>
     *   <li>参数多于占位符：多余参数追加到结果末尾</li>
     * </ul>
     *
     * <p><b>示例：</b></p>
     * <pre>{@code
     * // 完全匹配
     * format("姓名={},年龄={}", "jim", 20);          // → "姓名=jim,年龄=20"
     *
     * // 占位符多于参数：保留 {}
     * format("姓名={},年龄={},性别={}", "jim", 20);   // → "姓名=jim,年龄=20,性别={}"
     *
     * // 参数多于占位符：多余参数追加末尾
     * format("hi {}", "a", "b", "c");                // → "hi a b c"
     *
     * // null 值处理
     * format("值={}", null);                          // → "值=null"
     *
     * // 空参数
     * format("hello");                                // → "hello"
     * format("{}", 1, 2);                             // → "12"
     * }</pre>
     *
     * @param template 包含 {@code {}} 占位符的模板字符串，为 {@code null} 时返回 {@code "null"}
     * @param params   用于替换占位符的参数列表
     * @return 格式化后的字符串
     * @see String#format(String, Object...) 本方法使用 {@code {}} 而非 {@code %s}，语义更接近 SLF4J
     */
    public static String format(CharSequence template, Object... params) {
        if (template == null) {
            return "null";
        }
        // 正则 \\{} 匹配字面量占位符 "{}"
        Pattern pattern = Pattern.compile("\\{}");
        Matcher matcher = pattern.matcher(template);
        StringBuilder result = new StringBuilder();
        int index = 0;
        while (matcher.find()) {
            if (index >= params.length) {
                // 占位符多于参数：跳过替换，保留 "{}" 原样（appendTail 会追加未匹配文本）
                continue;
            }
            Object value = params[index++];
            // Matcher.quoteReplacement 对替换字符串中的 \ 和 $ 进行转义，避免被解释为反向引用
            matcher.appendReplacement(result, Matcher.quoteReplacement(value == null ? "null" : value.toString()));
        }
        // 追加模板末尾未被匹配的文本（含未替换的 "{}" 占位符）
        matcher.appendTail(result);
        // 参数多于占位符：将多余参数依次追加到末尾，与 SLF4J 行为一致
        while (index < params.length) {
            Object value = params[index++];
            result.append(value == null ? "null" : value.toString());
        }
        return result.toString();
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
     * <p><b>与 SLF4J 的区别：</b></p>
     * <ul>
     *   <li>SLF4J 仅支持位置占位符 {@code {}}，本方法扩展为命名占位符</li>
     *   <li>适用于需要明确语义、参数较多或可复用的模板场景</li>
     * </ul>
     *
     * <p><b>示例：</b></p>
     * <pre>{@code
     * Map<String, Object> params = Map.of("name", "jim", "age", 20);
     *
     * // 完全匹配
     * format("姓名={name},年龄={age}", params);                // → "姓名=jim,年龄=20"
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
    public static String format(CharSequence template, Map<String, Object> paramsMap) {
        if (template == null) {
            return "null";
        }
        // 正则解析：
        //   \\{     匹配字面量 "{"（{ 在正则中有分组含义，需转义）
        //   (.+?)   捕获组，非贪婪匹配占位符内的 key（尽可能少匹配）
        //   \\}     匹配字面量 "}"
        Pattern pattern = Pattern.compile("\\{(.+?)}");
        Matcher matcher = pattern.matcher(template);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            // group(1) 获取捕获组内容，即占位符中的 key
            String key = matcher.group(1);
            Object value = paramsMap.get(key);
            if (value == null) {
                // key 不存在或值为 null：保留占位符原样，与位置版行为一致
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
