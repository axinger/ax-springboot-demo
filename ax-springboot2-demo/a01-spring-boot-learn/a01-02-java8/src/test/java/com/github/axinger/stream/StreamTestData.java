package com.github.axinger.stream;

import cn.hutool.core.date.DateUtil;
import com.github.axinger.model.Person;
import com.github.axinger.model.Staff;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/**
 * 统一的 Stream 测试数据源。
 * 原来分散在 {@code StreamTests} 中的 4 个实例/静态数据 helper 移到这里，
 * 成为 public static 方法，供拆分后的 7 个测试类共同使用。
 */
public final class StreamTestData {

    private StreamTestData() {
    }

    /**
     * StreamGroupingTests 原始 personList() —— 4 条，仅 id/sex/age/address，name 为空。
     */
    public static List<Person> personList() {
        List<Person> list = new ArrayList<>();
        list.add(Person.builder().id(2).sex("女").age(10).address("安徽").build());
        list.add(Person.builder().id(4).sex("女").age(12).address("江苏").build());
        list.add(Person.builder().id(1).sex("男").age(10).address("安徽").build());
        list.add(Person.builder().id(3).sex("女").age(11).address("安徽").build());
        return list;
    }

    /**
     * StreamGroupingTests 原始 personList2 —— 6 条，含 name，用于分组场景。
     */
    public static List<Person> personList2() {
        return Arrays.asList(
                Person.builder().id(1).name("张三").sex("男").age(18).address("安徽").build(),
                Person.builder().id(2).name("李四").sex("男").age(20).address("安徽").build(),
                Person.builder().id(3).name("王五").sex("女").age(18).address("江苏").build(),
                Person.builder().id(4).name("赵六").sex("女").age(22).address("上海").build(),
                Person.builder().id(5).name("孙七").sex("男").age(18).address("安徽").build(),
                Person.builder().id(6).name("周八").sex("女").age(20).address("上海").build()
        );
    }

    public static List<Staff> staffList() {
        List<Staff> staffList = new ArrayList<>();
        staffList.add(new Staff("张三", DateUtil.parse("2022-01-01", "yyyy-MM-dd"), new BigDecimal(10)));
        staffList.add(new Staff("张三", DateUtil.parse("2022-01-02", "yyyy-MM-dd"), new BigDecimal(14)));
        staffList.add(new Staff("张三", DateUtil.parse("2022-01-03", "yyyy-MM-dd"), new BigDecimal(11)));
        staffList.add(new Staff("张三", DateUtil.parse("2022-02-03", "yyyy-MM-dd"), new BigDecimal(10)));
        staffList.add(new Staff("张三", DateUtil.parse("2022-02-04", "yyyy-MM-dd"), new BigDecimal(10)));
        return staffList;
    }

    public static Stream<Character> fromStringToStream(String str) {
        List<Character> list = new ArrayList<>();
        for (Character c : str.toCharArray()) {
            list.add(c);
        }
        return list.stream();
    }
}
