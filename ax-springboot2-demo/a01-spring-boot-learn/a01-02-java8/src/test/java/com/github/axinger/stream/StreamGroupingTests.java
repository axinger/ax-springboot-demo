package com.github.axinger.stream;

import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson2.JSON;
import com.github.axinger.model.DeviceModel;
import com.github.axinger.model.Person;
import com.github.axinger.model.Staff;
import org.junit.jupiter.api.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * groupingBy / partitioningBy / collectingAndThen。
 * 方法来源于原 {@code StreamTests} 的 groupingBy 章节。
 */
@SuppressWarnings("all")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class StreamGroupingTests {

    // ========================================================================
    // 九、分组 groupingBy / partitioningBy
    // ========================================================================

    @Test
    @Order(1)
    @DisplayName("综合：分组 / 分区 / 求和 / 计数 / map排序 / top")
    void groupingByFieldSummingSorting() {
        Collection<List<Person>> listCollection = StreamTestData.personList().stream().collect(Collectors.groupingBy(Person::getSex)).values();
        System.out.println("分组转list = " + listCollection);

        Map<String, List<Person>> sortedGroupedPeople = StreamTestData.personList().stream()
                .collect(Collectors.groupingBy(Person::getSex))
                .entrySet()
                .stream()
                .sorted(Map.Entry.comparingByKey())
                .collect(Collectors.toMap(Map.Entry::getKey,
                        Map.Entry::getValue,
                        (oldValue, newValue) -> oldValue,
                        LinkedHashMap::new));
        System.out.println("分组后排序 = " + listCollection);

        Map<Boolean, List<Person>> part = StreamTestData.personList().stream().collect(Collectors.partitioningBy(x -> x.getAge() > 2));
        Map<String, List<Person>> group = StreamTestData.personList().stream().collect(Collectors.groupingBy(Person::getSex));
        Map<String, Map<String, List<Person>>> group2 = StreamTestData.personList().stream().collect(Collectors.groupingBy(Person::getSex, Collectors.groupingBy(Person::getAddress)));
        System.out.println("员工按薪资是否大于8000分组情况：" + part);
        System.out.println("员工按性别分组情况：" + group);
        System.out.println("员工按性别、地区：" + group2);

        // 分组求和--summingInt
        Map<String, Integer> collect = StreamTestData.personList().stream()
                .collect(Collectors.groupingBy(
                                Person::getSex,
                                Collectors.summingInt(Person::getAge)
                        )
                );
        System.out.println("分组求和 = " + collect);

        // 分组个数
        Map<String, Long> collect1 = StreamTestData.personList().stream()
                .collect(Collectors.groupingBy(
                                Person::getSex,
                                Collectors.counting()
                        )
                );
        System.out.println("分组个数 = " + collect1);

        // map排序成list
        List<Map.Entry<String, Long>> collect2 = collect1.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()).collect(Collectors.toList());
        System.out.println("map排序 = " + collect2);

        List<Map.Entry<String, Long>> collect3 = collect1.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(1)
                .collect(Collectors.toList());
        System.out.println("map排序top = " + collect3);

        // 多种排序 先按工资再按年龄升序排序(nullsLast)
        List<String> newList3 = StreamTestData.personList().stream()
                .sorted(Comparator.comparing(Person::getAge, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Person::getAge, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(Person::getName)
                .toList();
        System.out.println("newList3 = " + newList3);
    }

    @Test
    @Order(2)
    @DisplayName("先排序再按 age 分组，结果转 LinkedHashMap 保留顺序")
    void groupingAfterSort() {
        Collection<List<Person>> listCollection = StreamTestData.personList().stream().collect(Collectors.groupingBy(Person::getSex)).values();
        System.out.println("分组转list = " + listCollection);

        Map<Integer, List<Person>> sortedGroupedPeople = StreamTestData.personList().stream()
                .sorted(Comparator.comparing(Person::getId))
                .collect(Collectors.groupingBy(Person::getAge))
                .entrySet()
                .stream()
                .sorted(Map.Entry.comparingByKey())
                .collect(Collectors.toMap(Map.Entry::getKey,
                        Map.Entry::getValue,
                        (oldValue, newValue) -> oldValue,
                        LinkedHashMap::new));
        System.out.println("分组后排序map = " + sortedGroupedPeople);

        Collection<List<Person>> listCollection1 = sortedGroupedPeople.values();
        System.out.println("分组后排序转list = " + listCollection1);
    }

    @Test
    @Order(3)
    @DisplayName("按性别分组收集姓名，排序后分组保留 LinkedHashMap 顺序")
    void groupingByMappingNames() {
        Map<String, List<String>> collect = Person.personList.stream()
                .collect(Collectors.groupingBy(Person::getSex,
                        Collectors.mapping(Person::getName, Collectors.toList())
                ));
        System.out.println("collect = " + collect);

        //排序后分组
        LinkedHashMap<String, List<Person>> collect3 = Person.personList.stream()
                .sorted(Comparator.comparing(Person::getAge))
                .collect(Collectors.groupingBy(Person::getSex, LinkedHashMap::new, Collectors.toList()));
        System.out.println("collect3 = " + JSON.toJSONString(collect3));
    }

    @Test
    @Order(4)
    @DisplayName("场景一：按单字段分组，收集姓名为 List")
    void groupingBySingleField() {
        Map<String, List<String>> result = StreamTestData.personList2().stream()
                .collect(Collectors.groupingBy(
                        Person::getSex,
                        Collectors.mapping(Person::getName, Collectors.toList())
                ));
        System.out.println("按性别分组，收集姓名：" + result);
    }

    @Test
    @Order(5)
    @DisplayName("场景二：按多字段联合分组（sex + age），使用 record 作 key")
    void groupingByMultipleFields() {
        record SexAgeKey(String sex, Integer age) {
        }

        Map<SexAgeKey, List<Person>> map = StreamTestData.personList2().stream()
                .collect(Collectors.groupingBy(
                        p -> new SexAgeKey(p.getSex(), p.getAge())
                ));
        System.out.println("按性别+年龄联合分组：" + map);

        record Key2(String address, String sex, Integer age) {
        }

        Map<Key2, List<Person>> map2 = StreamTestData.personList2().stream()
                .collect(Collectors.groupingBy(
                        p -> new Key2(p.getAddress(), p.getSex(), p.getAge())
                ));
        System.out.println("地区+性别+年龄联合分组：" + map2);
        System.out.println("地区+性别+年龄联合分组：" + JSON.toJSONString(map2));

        List<Person> list3 = map2.get(new Key2("安徽", "男", 20));
        System.out.println("map2.get(new Key2(\"安徽\", \"男\", 20)) = " + list3);

        Map<String, List<Person>> map3 = StreamTestData.personList2().stream()
                .collect(Collectors.groupingBy(
                        p -> p.getAddress() + "_" + p.getSex() + "_" + p.getAge()
                ));
        System.out.println("地区+性别+年龄联合分组map3：" + map3);
        System.out.println("地区+性别+年龄联合分组map3：" + JSON.toJSONString(map3));
    }

    @Test
    @Order(6)
    @DisplayName("场景三：嵌套分组（先按性别，再按年龄）")
    void nestedGrouping() {
        Map<String, Map<Integer, List<Person>>> result = StreamTestData.personList2().stream()
                .collect(Collectors.groupingBy(
                        Person::getSex,
                        Collectors.groupingBy(Person::getAge)
                ));
        System.out.println("嵌套分组：" + result);
    }

    @Test
    @Order(7)
    @DisplayName("场景四：多字段分组 + 只收集姓名字段")
    void groupingByMultipleFieldsMappingName() {
        record SexAgeKey(String sex, Integer age) {
        }

        Map<SexAgeKey, List<String>> result = StreamTestData.personList2().stream()
                .collect(Collectors.groupingBy(
                        p -> new SexAgeKey(p.getSex(), p.getAge()),
                        Collectors.mapping(Person::getName, Collectors.toList())
                ));
        System.out.println("按性别+年龄分组，收集姓名：" + result);
    }

    @Test
    @Order(8)
    @DisplayName("场景五：多字段分组 + 统计每组人数")
    void groupingByMultipleFieldsCounting() {
        record SexAgeKey(String sex, Integer age) {
        }

        Map<SexAgeKey, Long> result = StreamTestData.personList2().stream()
                .collect(Collectors.groupingBy(
                        p -> new SexAgeKey(p.getSex(), p.getAge()),
                        Collectors.counting()
                ));
        System.out.println("按性别+年龄分组，统计人数：" + result);
    }

    @Test
    @Order(9)
    @DisplayName("场景六：按性别分组 + 求每组年龄平均值")
    void groupingByAveragingAge() {
        Map<String, Double> result = StreamTestData.personList2().stream()
                .collect(Collectors.groupingBy(
                        Person::getSex,
                        Collectors.averagingInt(Person::getAge)
                ));
        System.out.println("按性别分组，求年龄平均值：" + result);
    }

    @Test
    @Order(10)
    @DisplayName("场景七：按性别分组 + 收集为 Set（去重）")
    void groupingByToSet() {
        Map<String, Set<String>> result = StreamTestData.personList2().stream()
                .collect(Collectors.groupingBy(
                        Person::getSex,
                        Collectors.mapping(Person::getName, Collectors.toSet())
                ));
        System.out.println("按性别分组，收集姓名为Set：" + result);
    }

    @Test
    @Order(11)
    @DisplayName("场景八：按性别分组 + 拼接姓名字符串")
    void groupingByJoiningNames() {
        Map<String, String> result = StreamTestData.personList2().stream()
                .collect(Collectors.groupingBy(
                        Person::getSex,
                        Collectors.mapping(Person::getName, Collectors.joining(", "))
                ));
        System.out.println("按性别分组，拼接姓名字符串：" + result);
    }

    @Test
    @Order(12)
    @DisplayName("分组 key 为复合 List（address, sex, age），下游收集为 List")
    void groupingByCompositeListKey() {
        Map<List<? extends Serializable>, List<Person>> map = Person.personList.stream()
                .collect(Collectors.groupingBy(
                        el -> Arrays.asList(
                                el.getAddress(),
                                el.getSex(),
                                el.getAge()
                        ),
                        Collectors.toList()
                ));

        System.out.println("map = " + map);
        System.out.println("collect3 = " + JSON.toJSONString(map));

        List<Person> personList1 = map.get(Arrays.asList("安徽", "男", 20));
        System.out.println("personList1 = " + personList1);
    }

    @Test
    @Order(13)
    @DisplayName("复合 key 分组并排序：sorted + groupingBy + LinkedHashMap 保留字典序")
    void groupingByCompositeKeySorted() {
        LinkedHashMap<List<? extends Serializable>, List<Person>> sortedMap = Person.personList.stream()
                .sorted(Comparator
                        .comparing(Person::getAddress)
                        .thenComparing(Person::getSex)
                        .thenComparing(Person::getAge))
                .collect(Collectors.groupingBy(
                        el -> Arrays.asList(
                                el.getAddress(),
                                el.getSex(),
                                el.getAge()
                        ),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        System.out.println("sortedMap = " + sortedMap);
        System.out.println("sortedMap json = " + JSON.toJSONString(sortedMap));

        List<List<? extends Serializable>> keyOrder = new ArrayList<>(sortedMap.keySet());
        System.out.println("分组 key 顺序 = " + keyOrder);

        assertEquals("上海", (Object) keyOrder.get(0).get(0));
        assertEquals("安徽", (Object) keyOrder.get(1).get(0));
        assertEquals("安徽", (Object) keyOrder.get(2).get(0));
        assertEquals("江苏", (Object) keyOrder.get(3).get(0));
    }

    @Test
    @Order(14)
    @DisplayName("分组顺序对比：HashMap 无序 vs LinkedHashMap 字典序")
    void groupingOrderDiff() {
        Map<List<? extends Serializable>, List<Person>> hashMap = Person.personList.stream()
                .collect(Collectors.groupingBy(
                        el -> Arrays.asList(el.getAddress(), el.getSex(), el.getAge()),
                        Collectors.toList()
                ));

        LinkedHashMap<List<? extends Serializable>, List<Person>> linkedMap = Person.personList.stream()
                .sorted(Comparator
                        .comparing(Person::getAddress)
                        .thenComparing(Person::getSex)
                        .thenComparing(Person::getAge))
                .collect(Collectors.groupingBy(
                        el -> Arrays.asList(el.getAddress(), el.getSex(), el.getAge()),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        System.out.println("HashMap      key 顺序 = " + hashMap.keySet());
        System.out.println("LinkedHashMap key 顺序 = " + linkedMap.keySet());

        List<List<? extends Serializable>> keys = new ArrayList<>(linkedMap.keySet());
        assertEquals("上海", (Object) keys.get(0).get(0));
        assertEquals("安徽", (Object) keys.get(1).get(0));
        assertEquals("安徽", (Object) keys.get(2).get(0));
        assertEquals("江苏", (Object) keys.get(3).get(0));
    }

    @Test
    @Order(15)
    @DisplayName("按日期月份分组，并对产量求和：groupingBy + reducing")
    void groupingByDateAndSumming() {
        Map<String, List<Staff>> collect = StreamTestData.staffList().stream().collect(
                Collectors.groupingBy(
                        o -> DateUtil.format(o.getDate(), "yyyy-MM")
                ));
        System.out.println("日期月分组 = " + collect);

        Map<String, BigDecimal> collect1 = StreamTestData.staffList().stream().collect(
                Collectors.groupingBy(
                        o -> DateUtil.format(o.getDate(), "yyyy-MM"),
                        Collectors.mapping(Staff::getYield, Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                        )));
        System.out.println("日期分组求和 = " + collect1);
    }

    @Test
    @Order(16)
    @DisplayName("分组求和与分组计数：mapToInt.sum / summingInt / groupingBy + counting")
    void groupingBySexSummingAge() {
        int sum = Person.personList.stream()
                .mapToInt(Person::getAge)
                .sum();
        System.out.println("sum = " + sum);

        int sum2 = Person.personList.stream()
                .collect(Collectors.summingInt(Person::getAge));
        System.out.println("sum2 = " + sum2);

        Map<String, Integer> collect = Person.personList.stream()
                .collect(Collectors.groupingBy(
                                Person::getSex,
                                Collectors.summingInt(Person::getAge)
                        )
                );
        System.out.println("分组求和 = " + collect);

        Map<String, Long> collect1 = Person.personList.stream()
                .collect(Collectors.groupingBy(
                                Person::getSex,
                                Collectors.counting()
                        )
                );
        System.out.println("分组求个数 = " + collect1);
    }

    @Test
    @Order(17)
    @DisplayName("partitioningBy 按年龄是否大于 18 分区：true/false 两个列表")
    void partitioningByAge() {
        Map<Boolean, List<Person>> collect = Person.personList.stream().collect(Collectors.partitioningBy(p -> p.getAge() > 18));
        System.out.println("collect = " + collect);
    }

    @Test
    @Order(18)
    @DisplayName("按 identity 分组计数：groupingBy + counting")
    void groupingByCountWords() {
        Stream<String> stream = Stream.of("apple", "apple", "pear", "banana");
        Map<String, Long> map = stream.collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        System.out.println(map);
    }

    @Test
    @Order(19)
    @DisplayName("按 name+sex 组合去重：TreeSet + collectingAndThen")
    void dedupByTreeSet() {
        List<Person> persons = new ArrayList();
        persons.add(Person.builder().id(1).name("jim").sex("0").build());
        persons.add(Person.builder().id(2).name("jim").sex("0").build());
        persons.add(Person.builder().id(3).name("jim").sex("1").build());

        List<Person> uniqueByNameAndSex = persons.stream().collect(Collectors.collectingAndThen(
                Collectors.toCollection(() -> new TreeSet<>(Comparator.comparing(o -> o.getName() + o.getSex()))),
                ArrayList::new));
        System.out.println("uniqueByNameAndSex = " + uniqueByNameAndSex);

        List<Person> uniqueByNameAndSex1 = persons.stream().collect(Collectors.collectingAndThen(
                Collectors.toCollection(() -> new TreeSet<>(Comparator.comparing(Person::getName).thenComparing(Person::getSex))),
                ArrayList::new));
        System.out.println("uniqueByNameAndSex1 = " + uniqueByNameAndSex1);
    }

    @Test
    @Order(20)
    @DisplayName("去重并按 age 排序保留特定地址优先：sorted + TreeSet 组合")
    void dedupSortedByPreferredAddress() {
        List<Person> list2 = List.of(
                Person.builder().id(1).name("jim").age(10).address("安徽").build(),
                Person.builder().id(2).name("tom").age(10).address("安徽").build(),
                Person.builder().id(3).name("lili").age(11).address("江苏").build(),
                Person.builder().id(4).name("moni").age(11).address("安徽").build(),
                Person.builder().id(5).name("luck").age(11).address(null).build()
        );

        List<Person> collect3 = list2.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(() -> new TreeSet<>(
                        Comparator.comparing(Person::getAge)
                )))
                .stream()
                .toList();
        System.out.println("多个属性去重 collect3 = " + collect3);

        List<Person> collect4 = list2.stream()
                .sorted(Comparator.comparing((Person person) -> {
                    // 把"安徽"排序最前面，TreeSet 会优先插入保留
                    if ("安徽".equals(person.getAddress())) {
                        return -1;
                    } else {
                        return 1;
                    }
                }).thenComparing(Comparator.nullsLast(Comparator.comparing(Person::getName))))
                .collect(Collectors.toCollection(() -> new TreeSet<>(Comparator.comparing(Person::getAge))))
                .stream()
                .toList();
        System.out.println("多个属性去重 collect4 = " + collect4);
    }

    @Test
    @Order(21)
    @DisplayName("按状态过滤后分组计数，并对 Map 按 value 倒序排序（DeviceModel）")
    void groupingByCountAndSort() {
        List<DeviceModel> list = new ArrayList<>();
        list.add(DeviceModel.builder().id("3").state("2").build());
        list.add(DeviceModel.builder().id("1").state("1").build());
        list.add(DeviceModel.builder().id("2").state("2").build());

        Map<String, Long> collect = list.stream().filter(val -> val.getState().equals("1"))
                .collect(Collectors.groupingBy(DeviceModel::getId, Collectors.counting()));
        System.out.println("collect = " + collect);

        List<Map.Entry<String, Long>> collect2 = collect.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .collect(Collectors.toList());
        System.out.println("map排序 = " + collect2);

        LinkedHashMap<String, List<DeviceModel>> collect3 = list.stream()
                .sorted(Comparator.comparing(DeviceModel::getId))
                .collect(Collectors.groupingBy(DeviceModel::getState, LinkedHashMap::new, Collectors.toList()));
        System.out.println("collect3 = " + JSON.toJSONString(collect3));
    }
}
