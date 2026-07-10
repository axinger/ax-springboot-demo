package com.github.axinger.number;

import cn.hutool.core.util.NumberUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.text.DecimalFormat;
import java.util.BitSet;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 数值与数学合并测试。
 * 合并来源：NumberTest / 数值解析Test / 随机数Test / BitSetTests
 */
@SuppressWarnings("all")
public class MathTests {

    // ===== NumberTest 部分 =====

    @Test
    @Order(1)
    @DisplayName("DecimalFormat 多种模板格式化数字（NumberTest#test1，FormatDemo 内联）")
    void decimalFormatTemplates() {
        // 来自 FormatDemo.format1 的逻辑，直接内联为 DecimalFormat
        format1("###,###.###", 123468.4986);
        format1("000,000.000", 18956.6615);
        format1("###,###.###￥", 156498.948165);
        format1("000,000.000￥", 49861.49861);
        format1("##.###%", 0.1656498);
        format1("00.###%", 0.0156165);
        format1("###,###", 0.1684489);
    }

    // 此方法用于完成数字的格式化显示（原 FormatDemo.format1）
    private void format1(String parrent, double value) {
        DecimalFormat decimalFormat = new DecimalFormat(parrent);// 实例化并传入模板
        String string = decimalFormat.format(value);// 格式化数字
        System.out.println("string = " + string);
    }

    @Test
    @Order(2)
    @DisplayName("DecimalFormat 与 BigDecimal 百分比（NumberTest#test2）")
    void decimalFormatAndBigDecimalPercent() {
        final DecimalFormat decimalFormat = new DecimalFormat("0.0000");
        System.out.println(decimalFormat.format(20.0 / 2));

        final DecimalFormat df2 = new DecimalFormat("0.00");
        System.out.println("df2 = " + df2.format(((float) 1 / 8) * 100));

        BigDecimal percentage = BigDecimal.valueOf(1)
                .divide(BigDecimal.valueOf(8), 4, RoundingMode.FLOOR)
                .multiply(BigDecimal.valueOf(100));
        System.out.println("percentage = " + percentage);
    }

    @Test
    @Order(3)
    @DisplayName("BigDecimal 精度与 printf（NumberTest#test3）")
    void bigDecimalPrecision() {
        BigDecimal bigDecimal = BigDecimal.valueOf(2.1234);
        System.out.println("bigDecimal = " + bigDecimal);
        System.out.printf("%.1f%n", bigDecimal);
    }

    @Test
    @Order(4)
    @DisplayName("位运算、Math.pow 与指定进制转换（NumberTest#test4）")
    void bitShiftPowAndRadix() {
        System.out.println("m*(2的n次方）====================");
        // m<<n: 等于m*(2的n次方）
        System.out.println(2 << 2); // 8 2*2的2次方
        System.out.println(2 << 3); // 16
        System.out.println(2 << 4); // 32
        System.out.println(2 << 5); // 64

        System.out.println(3 << 2); // 12 3*2的2次方
        System.out.println(3 << 3); // 24 3*2的3次方

        System.out.println(1 << 3); // 8 1*2的3次方


        System.out.println("m的n次方====================");
        // Math.pow(m，n)，表示m的n次方
        System.out.println(Math.pow(2, 6));
        System.out.println(Math.pow(2.1, 6));

        System.out.println("指定进制====================");
        // 源的指定进制,转换为十进制结果
        System.out.println(Integer.valueOf("10", 2));
        System.out.println(Integer.valueOf("10", 8));
        System.out.println(Integer.valueOf("10", 10));
        System.out.println(Integer.valueOf("10", 16));
        System.out.println(Integer.valueOf("01", 16));
        System.out.println(Integer.valueOf("0a", 16));
    }

    @Test
    @Order(5)
    @DisplayName("Integer.getInteger 获取系统属性（NumberTest#test5）")
    void integerSystemPropertyLookup() {
        /*
易混淆场景：该方法不用于普通字符串转换（如 "123"），而是查找系统属性。误用可能导致意外结果。
正确转换方式：若需将字符串转为整数，应使用 Integer.parseInt() 或 Integer.valueOf()。
         */

        // 获取系统属性 "thread.count"，不存在则返回 null
        Integer threads = Integer.getInteger("thread.count");
        System.out.println("threads = " + threads);

        // 获取系统属性 "timeout"，不存在或无效则返回默认值 30
        Integer timeout = Integer.getInteger("timeout", 30);
        System.out.println("timeout = " + timeout);
    }

    @Test
    @Order(6)
    @DisplayName("Integer.valueOf 与 parseInt 抛异常对比（NumberTest#test6）")
    void integerValueOfVsParseInt() {
        String str1 = null;

        try {
            Integer integer = Integer.valueOf(str1);
            System.out.println("integer = " + integer);
        } catch (NumberFormatException e) {
            System.err.println("NumberFormatException");
        }
        try {
            int i = Integer.parseInt(str1);
            System.out.println("i = " + i);
        } catch (NumberFormatException e) {
            System.err.println("NumberFormatException");
        }

        int i = NumberUtil.parseInt(str1, -1);
        System.out.println("i = " + i);
    }

    // ===== 数值解析Test 部分 =====

    @Test
    @Order(7)
    @DisplayName("Integer.getInteger 对无效属性返回 null（数值解析#test1）")
    void integerGetIntegerInvalidProperty() {
        //获取系统属性,不是解析
        Integer integer = Integer.getInteger("a"); //解析失败为null
        System.out.println("integer = " + integer);

        Integer integer2 = Integer.getInteger(null); //解析失败为null
        System.out.println("integer2 = " + integer2);
    }

    @Test
    @Order(8)
    @DisplayName("Integer.parseInt 解析非法字符串抛异常（数值解析#test2）")
    void parseIntInvalidString() {
        // valueOf 调用就是parseLong,会报错
        try {
            int a = Integer.parseInt("a");
            System.out.println("valueOf = " + a);
        } catch (NumberFormatException e) {
            System.err.println("NumberFormatException");
        }
    }

    @Test
    @Order(9)
    @DisplayName("Integer.valueOf 解析非法字符串抛异常（数值解析#test3）")
    void valueOfInvalidString() {
        // valueOf 调用就是parseLong,会报错
        try {
            int a = Integer.valueOf("a");
            System.out.println("valueOf = " + a);
        } catch (NumberFormatException e) {
            System.err.println("NumberFormatException");
        }
    }

    // ===== 随机数Test 部分 =====

    @Test
    @Order(10)
    @DisplayName("Random 生成随机整数（随机数#test1）")
    void randomNumberGeneration() {
        Random random = new Random();
        for (int i = 0; i < 10; i++) {
            int j = random.nextInt(10);
            System.out.println(j);
        }
    }

    @Test
    @Order(11)
    @DisplayName("SecureRandom 安全随机整数（随机数#test2）")
    void secureRandomNumberGeneration() {
        SecureRandom random = new SecureRandom();
        for (int i = 0; i < 10; i++) {
            int j = random.nextInt(10);
            System.out.println(j);
        }
    }

    @Test
    @Order(12)
    @DisplayName("Math.random 生成随机浮点数（随机数#test3）")
    void mathRandomDouble() {
        //内部调用Random
        for (int i = 0; i < 10; i++) {
            double random = Math.random();
            System.out.println(random);
        }
    }

    @Test
    @Order(13)
    @DisplayName("ThreadLocalRandom 线程本地随机数（随机数#test4）")
    void threadLocalRandomGeneration() {
        ThreadLocalRandom current = ThreadLocalRandom.current();
        for (int i = 0; i < 10; i++) {
            int j = current.nextInt(10);
            System.out.println(j);
        }
    }

    // ===== BitSetTests 部分 =====

    @Test
    @Order(14)
    @DisplayName("BitSet set/clear/get/flip 操作（BitSet#testBitSet）")
    void bitSetBasicOperations() {
        //创建与清除
        BitSet bit1 = new BitSet(20);
        bit1.set(0);
        bit1.set(1);
        bit1.set(3);
        bit1.set(4); // 将索引为10的位设置为1
        System.out.println("bit1 = " + bit1); // 只会打印位上为true的下标
        bit1.clear(1);  // 将索引为1的位设置为0,
        System.out.println("bit1 = " + bit1);
        boolean bitValue = bit1.get(10); // 获取索引为10的位的值
        System.out.println("bitValue = " + bitValue);

        bit1.flip(5); // 如果索引为5的位是0，则变为1；如果是1，则变为0
        System.out.println("bit1 = " + bit1);
    }

    @Test
    @Order(15)
    @DisplayName("BitSet andNot 删除另一个 BitSet 的位（BitSet#testBitSet2）")
    void bitSetAndNot() {
        //一个BitSet中删除另一个BitSet中的所有位。
        BitSet bit1 = new BitSet(16);
        BitSet bit2 = new BitSet(16);
        bit1.set(1);
        bit1.set(2);

        bit2.set(2);
        bit1.andNot(bit2);

        System.out.println("bit1 = " + bit1);
    }

    @Test
    @Order(16)
    @DisplayName("BitSet 大位图设置（BitSet#testBitSet3）")
    void bitSetLargeBitmap() {
        //高效位操作
        //创建了一个包含1000万个位的BitSet
        BitSet bigInt = new BitSet();
        System.out.println("bigInt = " + bigInt);
        //设置第900000位为1
        bigInt.set(9000000);
        System.out.println("bigInt = " + bigInt);
    }

    @Test
    @Order(17)
    @DisplayName("BitSet 按位或 or 操作（BitSet#testBitSet4）")
    void bitSetOr() {
        //将两个BitSet进行按位或操作
        BitSet bitSet1 = new BitSet();
        BitSet bitSet2 = new BitSet();
        bitSet1.set(0);
        bitSet2.set(1);
        bitSet1.or(bitSet2);

        System.out.println("bitSet1 = " + bitSet1);
    }

    @Test
    @Order(18)
    @DisplayName("BitSet 按位与 and 操作（BitSet#testBitSet5）")
    void bitSetAnd() {
        //将两个BitSet进行按位与操作.

        BitSet bitSet1 = new BitSet();
        BitSet bitSet2 = new BitSet();
        bitSet1.set(0);

        bitSet2.set(0);
        bitSet2.set(1);
        bitSet1.and(bitSet2); // 2个0位上都是true, 1位置上只有一个是true, 所有打印就只有下标0的

        System.out.println("bitSet1 = " + bitSet1);
    }
}
