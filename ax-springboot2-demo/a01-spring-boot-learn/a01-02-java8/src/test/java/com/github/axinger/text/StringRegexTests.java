package com.github.axinger.text;

import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.util.StrUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 字符串与正则合并测试。
 * 合并来源：StringTest / StringFormatTests / 正则表达式Tests / DigestUtilsTests
 */
@SuppressWarnings("all")
public class StringRegexTests {

    // ===== StringTest 部分 =====
    String string = "good";
    char[] chars = {'t', 'e', 's', 't'};
    StringBuffer string2 = new StringBuffer("good");
    private Long totalSpent;

    public void change(String string, char[] ch) {
        string = "test ok";
        ch[0] = 'b';
    }

    public void change2(StringBuffer string2) {
        string2 = new StringBuffer("test ok");
    }

    @Test
    @Order(1)
    @DisplayName("antMatchers 可变参数与 List 转数组")
    void antMatchersVarargsAndList() {
        List<String> list = ListUtil.of("1", "2");
        String[] objects = list.toArray(new String[list.size()]);
        antMatchers("1", "2");
    }

    public void antMatchers(String... antPatterns) {
        System.out.println("antPatterns = " + antPatterns);
    }

    @Test
    @Order(2)
    @DisplayName("BigDecimal 除法：秒转小时（StringTest#test_str）")
    void bigDecimalDivideSecondsToHours() {
        BigDecimal run = new BigDecimal(String.valueOf(21 * 60 * 60)).divide(new BigDecimal("3600000"), 2, RoundingMode.HALF_UP);
        System.out.println("run = " + run);
    }

    @Test
    @Order(3)
    @DisplayName("Boolean.valueOf 解析各种字符串（StringTest#test_Boolean）")
    void booleanParseValues() {
        System.out.println("Boolean.valueOf = " + Boolean.valueOf("d"));
        System.out.println("Boolean.valueOf = " + Boolean.valueOf("true"));
        System.out.println("Boolean.valueOf = " + Boolean.valueOf("1"));
        System.out.println("Boolean.valueOf = " + Boolean.valueOf("1.0"));

        Object obj;
        obj = "false";
        System.out.println("Boolean.valueOf(obj.toString()) = " + Boolean.valueOf(obj.toString()));
    }

    @Test
    @Order(4)
    @DisplayName("BigDecimal 与 null Long 相加（StringTest#test_BigDecimal）")
    void bigDecimalAddNullLong() {
        BigDecimal stopTime = BigDecimal.ZERO;
        // long totalSpent 默认 null，此处会抛 NPE，与原行为一致（演示自动拆箱风险）
        try {
            stopTime = stopTime.add(new BigDecimal(totalSpent));
        } catch (NullPointerException e) {
            System.out.println("NullPointerException：totalSpent 为 null，自动拆箱失败");
        }
        System.out.println("stopTime = " + stopTime);
    }

    @Test
    @Order(5)
    @DisplayName("Boolean.parseBoolean 与 hutool 数字判断（StringTest#test_format）")
    void booleanParseAndNumericCheck() {
        String val = "1";
        System.out.println("Boolean.parseBoolean(val) = " + Boolean.parseBoolean(val));

        String val2 = "1";
        if (StrUtil.isNumeric(val2)) {
            System.out.println("Integer.parseInt(val) = " + Integer.parseInt(val2));
        }
    }

    @Test
    @Order(6)
    @DisplayName("StringUtils 尾部裁替换（StringTest#test2）")
    void springStringUtilsTrimAndReplace() {
        String str = "http://localhost";
        System.out.println("str = " + str);
        final String s = StringUtils.trimTrailingCharacter(str, '/');
        System.out.println("s = " + s);

        final String th = StringUtils.replace(str, "https", "tcp");
        System.out.println("th = " + th);
        System.out.println("str = " + str);
    }

    // ===== StringFormatTests 部分 =====

    @Test
    @Order(7)
    @DisplayName("String.format 千位分隔符 %,d（StringFormatTests#test1）")
    void formatThousandsSeparator() {
        int number = 1234567890;

        // 使用普通的%d格式化
        System.out.println("使用%d格式化: " + String.format("%d", number));

        // 使用%,d格式化，添加千位分隔符
        System.out.println("使用%,d格式化: " + String.format("%,d", number));

        // 更多示例
        System.out.println("\n更多示例:");
        System.out.println("%,d with 1000: " + String.format("%,d", 1000));
        System.out.println("%d with 1000: " + String.format("%d", 1000));
        System.out.println("%,d with 1234567: " + String.format("%,d", 1234567));
        System.out.println("%d with 1234567: " + String.format("%d", 1234567));
    }

    @Test
    @Order(8)
    @DisplayName("String.format 左右对齐（StringFormatTests#test2）")
    void formatAlignment() {
        System.out.println("右对齐=" + String.format("%5s", "A"));
        System.out.println("右对齐=" + String.format("%-5s", "A") + "<<<");
    }

    @Test
    @Order(9)
    @DisplayName("String.format 浮点数精度与科学计数法（StringFormatTests#test3）")
    void formatFloatPrecision() {
        // 浮点数格式化
        double d = 123.456789;
        System.out.println("默认浮点数: " + String.format("%f", d));
        System.out.println("保留2位小数: " + String.format("%.2f", d));
        System.out.println("保留4位小数: " + String.format("%.4f", d));
        System.out.println("总宽度为10，保留2位小数: " + String.format("%10.2f", d));
        System.out.println("左对齐，总宽度为10，保留2位小数: " + String.format("%-10.2f", d) + "<<<");

        // 科学计数法
        System.out.println("科学计数法: " + String.format("%e", d));
    }

    @Test
    @Order(10)
    @DisplayName("String.format 整数/八进制/十六进制/前导零（StringFormatTests#test4）")
    void formatIntegerRadixAndPadding() {
        // 整数格式化
        int i = 42;
        System.out.println("十进制: " + String.format("%d", i));
        System.out.println("八进制: " + String.format("%o", i));
        System.out.println("十六进制(小写): " + String.format("%x", i));
        System.out.println("十六进制(大写): " + String.format("%X", i));

        // 前导零填充
        System.out.println("2位数字，前导零填充: " + String.format("%02d", i));
        System.out.println("5位数字，前导零填充: " + String.format("%05d", i));
    }

    @Test
    @Order(11)
    @DisplayName("String.format 日期时间格式化（StringFormatTests#test5）")
    void formatDateTime() {
        // 日期时间格式化
        java.util.Date date = new java.util.Date();
        System.out.println("完整日期时间: " + String.format("%tF %tT", date, date));
        System.out.println("日期(ISO标准): " + String.format("%tF", date));
        System.out.println("时间(HH:mm:ss): " + String.format("%tT", date));
        System.out.println("年份: " + String.format("%tY", date));
        System.out.println("月份: " + String.format("%tm", date));
        System.out.println("日期: " + String.format("%td", date));
    }

    @Test
    @Order(12)
    @DisplayName("String.format 百分比与复合示例（StringFormatTests#test6）")
    void formatPercentAndComposite() {
        // 百分比格式化
        double percent = 0.1234;
        System.out.println("百分比: " + String.format("%,.2f%%", percent * 100));

        // 复杂示例
        String name = "张三";
        int age = 25;
        double score = 98.5;
        String format = String.format("姓名: %s, 年龄: %d, 成绩: %.1f分", name, age, score);
        System.out.println(format);
    }

    // ===== 正则表达式Tests 部分 =====

    @Test
    @Order(13)
    @DisplayName("String.matches 与 Pattern.matches 邮箱校验（正则#test1）")
    void regexEmailMatches() {
        String regex = "^[a-zA-Z0-9_-]+@[a-zA-Z0-9_-]+(\\.[a-zA-Z0-9_-]+)+$";
        String email = "axinger@163.com";
        boolean matches = email.matches(regex);
        System.out.println("matches = " + matches);
        boolean matches1 = Pattern.matches(regex, email);
        System.out.println("matches1 = " + matches1);
    }

    @Test
    @Order(14)
    @DisplayName("Pattern+Matcher 提取时间描述分组（正则#test2）")
    void regexTimeDescriptionGroups() {
        Pattern pattern = Pattern.compile("(T\\+)?(\\d+(?:\\.\\d+)?)(年|月|个月|日|天|时|小时|分|分钟|秒|Y|M|d|H|m|s)");
        List<String> list = List.of("T+1天", "T+1H", "T+1M", "T+1Y", "T+1.5天", "T+1.5H", "T+1.5M", "T+1.5Y", "2小时", "3m", "OK");
        for (String text : list) {
            Matcher matcher = pattern.matcher(text);

            if (matcher.find()) {
                String index0 = matcher.group(0); // 自身字符
                String index1 = matcher.group(1); // T+, 第一个匹配的项目
                String amount = matcher.group(2);// 提取数字
                String unit = matcher.group(3); // 提取单位
                System.out.println("index1 = " + index1);
                switch (unit) {
                    case "年":
                    case "Y":
                        System.out.println("text :" + index0 + "," + "年数：" + amount);
                        break;
                    case "个月":
                    case "M":
                        System.out.println("text :" + index0 + "," + "月数：" + amount);
                        break;
                    case "天":
                        System.out.println("text :" + index0 + "," + "天数：" + amount);
                        break;
                    case "小时":
                    case "H":
                        System.out.println("text :" + index0 + "," + "小时数：" + amount);
                        break;
                    case "分钟":
                    case "m":
                        System.out.println("text :" + index0 + "," + "分钟数：" + amount);
                        break;
                    default:
                        System.out.println("无效的时间描述：" + index0);
                }
            } else {
                System.out.println("无效的时间描述：" + text);
            }
        }
    }

    @Test
    @Order(15)
    @DisplayName("Pattern.split 与 Pattern.quote（正则#test3）")
    void regexSplitAndQuote() {
        //无论单词之间有多少个空格（一个或多个），都会被当作一个分隔符处理
        Pattern p = Pattern.compile("\\s+");
        String[] words = p.split("hello   world  java");
        System.out.println("words = " + Arrays.toString(words));
        // 简写形式：
        String[] arr2 = "apple,banana,orange".split(",");
        System.out.println(Arrays.toString(arr2));

        String quote = Pattern.quote("a.b*c?");
        System.out.println("quote = " + quote);
    }

    @Test
    @Order(16)
    @DisplayName("正则提取版本号（CASE_INSENSITIVE|MULTILINE）（正则#test4）")
    void regexVersionExtraction() {
        Pattern pattern = Pattern.compile(
                "v\\w*\\d+(?:\\.\\d+)?",  // \\w* 匹配中间的字母（如 ersion）
                Pattern.CASE_INSENSITIVE | Pattern.MULTILINE
        );

        String text =
                "这是版本v1\n" +
                        "当前是V2.5\n" +
                        "下一个版本是v3\n" +
                        "已废弃version0.9\n" +
                        "无关内容：abc123";

        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            System.out.println("找到版本: " + matcher.group());
        }
    }

    @Test
    @Order(17)
    @DisplayName("Pattern.CASE_INSENSITIVE 忽略大小写（正则#testCaseInsensitive）")
    void patternCaseInsensitive() {
        System.out.println("=== Pattern.CASE_INSENSITIVE 示例 ===");
        String text = "Hello World Java";
        Pattern pattern1 = Pattern.compile("java");
        Pattern pattern2 = Pattern.compile("java", Pattern.CASE_INSENSITIVE);

        Matcher matcher1 = pattern1.matcher(text);
        Matcher matcher2 = pattern2.matcher(text);

        System.out.println("普通匹配 'java' in 'Hello World Java': " + matcher1.find()); // false
        System.out.println("忽略大小写匹配 'java' in 'Hello World Java': " + matcher2.find()); // true
    }

    @Test
    @Order(18)
    @DisplayName("Pattern.DOTALL . 匹配换行符（正则#testDotAll）")
    void patternDotAll() {
        System.out.println("\n=== Pattern.DOTALL 示例 ===");
        String text = "Hello\nWorld";

        Pattern pattern1 = Pattern.compile("Hello.World");
        Pattern pattern2 = Pattern.compile("Hello.World", Pattern.DOTALL);

        Matcher matcher1 = pattern1.matcher(text);
        Matcher matcher2 = pattern2.matcher(text);

        System.out.println("普通匹配 'Hello.World' in 'Hello\\nWorld': " + matcher1.matches()); // false
        System.out.println("DOTALL匹配 'Hello.World' in 'Hello\\nWorld': " + matcher2.matches()); // true
    }

    @Test
    @Order(19)
    @DisplayName("Pattern.MULTILINE ^$ 匹配每行（正则#testMultiline）")
    void patternMultiline() {
        System.out.println("\n=== Pattern.MULTILINE 示例 ===");
        String text = "Hello\nWorld\nJava";

        Pattern pattern1 = Pattern.compile("^World$");
        Pattern pattern2 = Pattern.compile("^World$", Pattern.MULTILINE);

        Matcher matcher1 = pattern1.matcher(text);
        Matcher matcher2 = pattern2.matcher(text);

        System.out.println("普通匹配 '^World$' in 'Hello\\nWorld\\nJava': " + matcher1.find()); // false
        System.out.println("MULTILINE匹配 '^World$' in 'Hello\\nWorld\\nJava': " + matcher2.find()); // true
    }

    @Test
    @Order(20)
    @DisplayName("Pattern.COMMENTS 注释模式（正则#testComments）")
    void patternComments() {
        System.out.println("\n=== Pattern.COMMENTS 示例 ===");
        String text = "123abc456";

        // 普通写法
        Pattern pattern1 = Pattern.compile("\\d+[a-z]+\\d+");

        // 使用 COMMENTS 标志，可以添加注释和空白提高可读性
        Pattern pattern2 = Pattern.compile(
                "\\d+     # 数字部分  \n" +
                        "[a-z]+   # 字母部分  \n" +
                        "\\d+      # 数字部分",
                Pattern.COMMENTS
        );

        Matcher matcher1 = pattern1.matcher(text);
        Matcher matcher2 = pattern2.matcher(text);

        System.out.println("普通写法匹配 '\\d+[a-z]+\\d+' in '123abc456': " + matcher1.matches()); // true
        System.out.println("COMMENTS写法匹配带注释的模式 in '123abc456': " + matcher2.matches()); // true
    }

    @Test
    @Order(21)
    @DisplayName("组合标志 CASE_INSENSITIVE|MULTILINE（正则#testCombinedFlags）")
    void patternCombinedFlags() {
        System.out.println("\n=== 组合标志示例 ===");
        String text = "Hello\nWORLD\njava";

        // 组合使用 CASE_INSENSITIVE 和 MULTILINE 标志
        Pattern pattern = Pattern.compile("^world$", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);
        Matcher matcher = pattern.matcher(text);

        System.out.println("组合使用CASE_INSENSITIVE|MULTILINE匹配 '^world$' in 'Hello\\nWORLD\\njava': " + matcher.find()); // true
    }

    // ===== DigestUtilsTests 部分 =====

    @Test
    @Order(22)
    @DisplayName("Spring DigestUtils MD5 加密（DigestUtils#testMD5）")
    void digestUtilsMd5() {
        String password = "123456";
        String md5DigestPassword = DigestUtils.md5DigestAsHex(password.getBytes());
        System.out.println("md5加密密码: " + md5DigestPassword);
    }

    @Test
    @Order(23)
    @DisplayName("Spring DigestUtils SHA1 加密（已注释演示）（DigestUtils#testSHA1）")
    void digestUtilsSha1() {
//        String password = "123456";
//        String sha1DigestPassword = DigestUtils.sha1DigestAsHex(password.getBytes());
//        System.out.println("sha1加密密码: " + sha1DigestPassword);
    }

    @Test
    @Order(24)
    @DisplayName("Spring DigestUtils SHA256 加密（已注释演示）（DigestUtils#testSHA256）")
    void digestUtilsSha256() {
//        String password = "123456";
//        String sha256DigestPassword = DigestUtils.sha256DigestAsHex(password.getBytes());
//        System.out.println("sha256加密密码: " + sha256DigestPassword);
    }
}