package com.github.axinger.enums;

import cn.hutool.core.lang.func.Func1;
import cn.hutool.core.lang.func.LambdaUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.core.util.RandomUtil;
import lombok.Getter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.util.Arrays;
import java.util.EnumSet;

/**
 * 枚举（Enum）合并测试。
 * <p>
 * 合并来源：
 * <ul>
 *     <li>{@code EnumTest} —— 枚举的 name/ordinal/valueOf/fromCode/from、嵌套 InnerEnum、EnumSet。
 *         注意：{@code EnumTest} 内部定义了一个 {@code Week} 枚举（含 name/description/code），
 *         与独立的 {@link Week} 不同，本文件保留为嵌套枚举，用于 fromCode/from 场景。</li>
 *     <li>{@code DeviceStatusTests} —— 嵌套枚举 + switch 表达式组合判断。</li>
 *     <li>{@code NumberComputeTests} —— 策略模式枚举（抽象方法，各常量实现不同算法）。</li>
 *     <li>{@code StepTests} —— 责任链/步骤枚举，next() 串联 STEP1→STEP2→STEP3。</li>
 *     <li>{@code WeekTest} —— 使用独立的 {@link Week}，print / isWeekEnd。</li>
 *     <li>{@code ProcessChainExample} —— 流程链式跳转为 @Test 演示。</li>
 * </ul>
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class EnumTests {

    // ──────────────────────── 嵌套枚举（来源：EnumTest，与独立 Week.java 不同） ────────────────────────

    /**
     * 内部 Week 枚举：含 name/description/code 三个字段，用于 fromCode/from 通用取值场景。
     * 注意 {@code NONE} 的 name 为空字符串 ""（与独立 {@link Week} 完全不同）。
     */
    @Getter
    enum CodeWeek {
        NONE("", -1),
        ONE("一", 1),
        TWO("二", 2),

        ;

        private final String name;
        private final Integer code;

        CodeWeek(String name, Integer code) {
            this.name = name;
            this.code = code;
        }

        public static CodeWeek fromCode(Integer code) {
            return Arrays.stream(CodeWeek.values())
                    .filter(val -> val.getCode() == code)
                    .findFirst()
                    .orElse(NONE);
        }

        /**
         * 枚举通用取值
         *
         * @param func 字段 getter
         * @param name 匹配值
         * @param <R>  字段类型
         * @return 匹配的枚举常量，未找到返回 NONE
         */
        public static <R> CodeWeek from(Func1<R, ?> func, Object name) {
            String fieldName = LambdaUtil.getFieldName(func);
            return Arrays.stream(CodeWeek.values())
                    .filter(val -> ObjectUtil.equals(ReflectUtil.getFieldValue(val, fieldName), name))
                    .findFirst()
                    .orElse(NONE);
        }

    }

    // ──────────────────────── 嵌套枚举（来源：EnumTest#test2） ────────────────────────

    public enum OuterEnum {
        A,
        B,
        C;

        public enum InnerEnum {
            X,
            Y,
            Z;
        }
    }

    // ──────────────────────── 测试用例 ────────────────────────

    /**
     * 来源：EnumTest#test1
     * 枚举基本用法：name/ordinal/valueOf、自定义 fromCode/from 通用取值。
     */
    @Test
    @Order(1)
    @DisplayName("枚举基本用法：name/ordinal/valueOf/fromCode/from")
    public void enumValueOfAndFrom() {

        System.out.println("CodeWeek.ONE = " + CodeWeek.ONE);
        System.out.println("CodeWeek.ONE.name() = " + CodeWeek.ONE.name());
        System.out.println("CodeWeek.ONE.ordinal() = " + CodeWeek.ONE.ordinal());
        System.out.println("CodeWeek.valueOf(1) = " + CodeWeek.valueOf("ONE"));

        System.out.println("CodeWeek.fromCode(1) = " + CodeWeek.fromCode(1));
        System.out.println("CodeWeek.fromCode(0) = " + CodeWeek.fromCode(0));

        System.out.println("CodeWeek.from(CodeWeek::getName,\"1\") = " + CodeWeek.from(CodeWeek::getName, "1"));

        System.out.println("CodeWeek.from(CodeWeek::getName, \"一\") = " + CodeWeek.from(CodeWeek::getName, "一"));


        System.out.println("CodeWeek.from(CodeWeek::getCode, 1) = " + CodeWeek.from(CodeWeek::getCode, 1));
    }

    /**
     * 来源：EnumTest#test2
     * 嵌套枚举（枚举内部定义枚举）。
     */
    @Test
    @Order(2)
    @DisplayName("嵌套枚举：枚举内部定义枚举")
    public void nestedInnerEnum() {
        OuterEnum.InnerEnum e = OuterEnum.InnerEnum.X;
        System.out.println("e = " + e);
    }

    /**
     * 来源：EnumTest#test3
     * EnumSet 枚举集合。
     */
    @Test
    @Order(3)
    @DisplayName("EnumSet 枚举集合：allOf 遍历所有枚举值")
    public void enumSetAllOf() {
        EnumSet<CodeWeek> weeks = EnumSet.allOf(CodeWeek.class);
        System.out.println("weeks = " + weeks);
    }

    /**
     * 来源：DeviceStatusTests#test1（空 test2 已丢弃）
     * 嵌套枚举 + switch 表达式组合判断。
     */
    @Test
    @Order(4)
    @DisplayName("DeviceStatus 嵌套枚举与 switch 组合判断")
    public void deviceStatusSwitch() {
        System.out.println("DeviceStatus.CLOSE.type() = " + DeviceStatus.CLOSE.code());
        System.out.println("DeviceStatus.CLOSE = " + DeviceStatus.CLOSE);
        System.out.println("DeviceStatus.CLOSE.getType().type() = " + DeviceStatus.CLOSE.deviceSwitch().code());

        System.out.println("DeviceStatus.RUNNING.type() = " + DeviceStatus.RUNNING.code());
        System.out.println("DeviceStatus.RUNNING.getCode() = " + DeviceStatus.RUNNING.deviceSwitch().code());
        System.out.println("DeviceStatus.RUNNING.name() = " + DeviceStatus.RUNNING.name());


        DeviceStatus status = !RandomUtil.randomBoolean() ? DeviceStatus.CLOSE : DeviceStatus.RUNNING;

        System.out.println("status = " + status);
        switch (status) {
            case CLOSE -> {
                switch (status.deviceSwitch()) {
                    case ON -> {
                        System.out.println("CLOSE-ON=============");
                    }
                    case OFF -> {
                        System.out.println("CLOSE-OFF=============2");
                    }
                }
            }
            case RUNNING -> {
                switch (status.deviceSwitch()) {
                    case ON -> {
                        System.out.println("RUNNING-ON=============2");
                    }
                    case OFF -> {
                        System.out.println("RUNNING-OFF=============2");
                    }
                }
            }
            default -> {
                System.out.println("!CLOSE=============");
            }
        }
    }

    /**
     * 来源：NumberComputeTests#main → @Test
     * 策略模式枚举：ADD / MULTIPLY。
     */
    @Test
    @Order(5)
    @DisplayName("策略模式枚举：NumberCompute ADD/MULTIPLY")
    public void numberComputeStrategy() {
        System.out.println(NumberCompute.ADD.compute(1, 2));
        System.out.println(NumberCompute.MULTIPLY.compute(1, 2));
    }

    /**
     * 来源：StepTests#main → @Test
     * 责任链/步骤枚举：STEP1→STEP2→STEP3 串联。
     */
    @Test
    @Order(6)
    @DisplayName("责任链枚举：Step STEP1→STEP2→STEP3 串联")
    public void stepChain() {
        Step currentStep = Step.STEP1;

        while (currentStep != null) {
            System.out.println("Current Step: " + currentStep);
            System.out.println("Result: " + currentStep.step(1, 1));
            currentStep = currentStep.next();
        }
    }

    /**
     * 来源：WeekTest#main → @Test
     * 独立 Week.java：print / isWeekEnd。
     */
    @Test
    @Order(7)
    @DisplayName("独立 Week 枚举：print 与 isWeekEnd")
    public void weekIsWeekEnd() {
        Week.MONDAY.print();
        Week.TUESDAY.print();
        System.out.println("Week.TUESDAY.isWeekEnd() = " + Week.TUESDAY.isWeekEnd());
        System.out.println("Week.SATURDAY.isWeekEnd() + " + Week.SATURDAY.isWeekEnd());
    }

    /**
     * 来源：ProcessChainExample#main → @Test
     * 流程链式跳转（Process 枚举）：收货 → 下一节点。
     */
    @Test
    @Order(8)
    @DisplayName("流程链式跳转：Process 枚举链式 next")
    public void processChainNext() {
        Process currentStep = Process.收货;
        int a = 5;
        int b = 3;

        currentStep = currentStep.next(a, b);

        System.out.println("currentStep.previous() = " + currentStep.previous());
        System.out.println("currentStep = " + currentStep);
    }
}
