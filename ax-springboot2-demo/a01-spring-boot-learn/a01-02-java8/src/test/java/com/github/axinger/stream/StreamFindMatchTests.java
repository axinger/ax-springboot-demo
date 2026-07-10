package com.github.axinger.stream;

import com.github.axinger.model.Person;
import com.google.common.collect.Lists;
import org.junit.jupiter.api.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Stream;

/**
 * allMatch / anyMatch / noneMatch / findFirst / findAny / orElse。
 * 方法来源于原 {@code StreamTests} 的 findFirst、AnyMatch 章节。
 */
@SuppressWarnings("all")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class StreamFindMatchTests {

    // ========================================================================
    // 四、查找 findFirst
    // ========================================================================

    @Test
    @Order(1)
    @DisplayName("按姓名查找第一条匹配记录：filter + findFirst")
    void findFirstByName() {
        List<Person> localList = new ArrayList<>() {{
            add(Person.builder().id(1).name("jim").sex("男").age(10).address("安徽").build());
            add(Person.builder().id(1).name("lili").sex("女").age(10).address("安徽").build());
            add(Person.builder().id(1).name("Lucy").sex("女").age(18).address("安徽").build());
            add(Person.builder().id(1).name("小红").sex("女").age(20).address("江苏").build());
        }};
        localList.stream().filter(val -> val.getName().equals("jim")).findFirst().ifPresent(val ->
                System.out.println("val = " + val));
    }

    @Test
    @Order(2)
    @DisplayName("过滤 age>20 取第一条：findFirst")
    void findFirstAfterFilter() {
        Optional<Person> p = Person.personList.stream().filter(x -> x.getAge() > 20).findFirst();
        System.out.println("p = " + p);
    }

    @Test
    @Order(3)
    @DisplayName("过滤 age>20 取任意一条（并行流）：findAny")
    void findAnyAfterFilter() {
        Optional<Person> p = Person.personList.stream().filter(x -> x.getAge() > 20).findAny();
        System.out.println("p = " + p);
    }

    @Test
    @Order(4)
    @DisplayName("findFirst / findAny / anyMatch 匹配示例")
    void findFirstAnyAndAnyMatch() {
        List<Integer> list = Arrays.asList(7, 6, 9, 3, 8, 2, 1);
        list.stream().findFirst().ifPresent(val -> System.out.println("匹配第一个值：" + val));

        list.parallelStream().filter(x -> x > 5).findFirst().ifPresent(val -> System.out.println("匹配第一个值,大于5的:" + val));
        list.parallelStream().filter(x -> x > 5).findAny().ifPresent(val -> System.out.println("匹配任意一个值,大于5的:" + val));

        boolean anyMatch = list.stream().anyMatch(x -> x < 6);
        System.out.println("是否存在小于6的值：" + anyMatch);
    }

    @Test
    @Order(5)
    @DisplayName("过滤取首条或默认值，并演示取小时、取模")
    void findFirstOrDefault() {
        final List<Integer> list = Arrays.asList(1, 2, 3, 4, 5);
        final Integer integer = list.stream().filter(o -> o > 3).findFirst().orElse(-1);
        System.out.println("integer = " + integer);

        final int i = LocalDateTime.now().getHour() / 2;
        System.out.println("i = " + i);
        System.out.println("i = " + (4 % 2));
    }

    @Test
    @Order(6)
    @DisplayName("空列表 findFirst 返回默认值，skip + findFirst 取指定位置")
    void findFirstSkipWithNullCheck() {
        final List<Integer> list = Lists.newArrayList();
        final Integer integer = list.stream().findFirst().orElse(-1);
        System.out.println("integer = " + integer);

        List<Integer> list2 = null;
        list2 = Lists.newArrayList(1);
        final Integer val = Optional.ofNullable(list2).orElse(new ArrayList<>()).stream().findFirst().orElse(-1);
        System.out.println("val = " + val);

        list2 = Lists.newArrayList(1, 2, 3, 4);
        final Integer s2 = Optional.ofNullable(list2).orElse(new ArrayList<>()).stream().skip(2).findFirst().orElse(-1);
        System.out.println("s2 = " + s2);
    }

    // ========================================================================
    // 七、匹配 allMatch / anyMatch / noneMatch
    // ========================================================================

    @Test
    @Order(7)
    @DisplayName("全部 age>20 是否成立：allMatch")
    void allMatchAge() {
        boolean b = Person.personList.stream().allMatch(val -> val.getAge() > 20);
        System.out.println("b = " + b);
    }

    @Test
    @Order(8)
    @DisplayName("是否存在 age>20：anyMatch")
    void anyMatchAge() {
        boolean b = Person.personList.stream().anyMatch(val -> val.getAge() > 20);
        System.out.println("b = " + b);
    }

    @Test
    @Order(9)
    @DisplayName("是否全部 age 都不大于 20：noneMatch")
    void noneMatchAge() {
        boolean b = Person.personList.stream().noneMatch(val -> val.getAge() > 20);
        System.out.println("b = " + b);
    }

    @Test
    @Order(10)
    @DisplayName("使用 HashSet 判断是否存在安徽籍员工：anyMatch + set.contains")
    void anyMatchByAddressSet2() {
        Set<String> set = new HashSet<>(List.of("安徽"));
        boolean b = Person.personList.stream().anyMatch(x -> set.contains(x.getAddress()));
        System.out.println("b = " + b);
    }

    @Test
    @Order(11)
    @DisplayName("使用 HashSet 过滤安徽籍员工取任意一条：filter + findAny")
    void findAnyByAddressSet() {
        Set<String> set = new HashSet<>(List.of("安徽"));
        Optional<Person> list = Person.personList.stream().filter(x -> set.contains(x.getAddress())).findAny();
        System.out.println("list = " + list);
    }
}
