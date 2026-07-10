package com.github.axinger.stream;

import com.alibaba.fastjson2.JSON;
import com.github.axinger.Person;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class StreamGroupingTests {


    public List<Person> personList() {
        List<Person> list = new ArrayList<>();

        list.add(Person.builder()
                .id(2)
                .sex("女")
                .age(10)
                .address("安徽")
                .build());
        list.add(Person.builder()
                .id(4)
                .sex("女")
                .age(12)
                .address("江苏")
                .build());

        list.add(Person.builder()
                .id(1)
                .sex("男")
                .age(10)
                .address("安徽")
                .build());
        list.add(Person.builder()
                .id(3)
                .sex("女")
                .age(11)
                .address("安徽")
                .build());

        return list;
    }

    @Test
    void test_groupingBy() {


        // 分组转list
        Collection<List<Person>> listCollection = personList().stream().collect(Collectors.groupingBy(Person::getSex)).values();
        System.out.println("分组转list = " + listCollection);

        // 分组后排序
        Map<String, List<Person>> sortedGroupedPeople = personList().stream()
                .collect(Collectors.groupingBy(Person::getSex))
                .entrySet()
                .stream()
                .sorted(Map.Entry.comparingByKey())
                .collect(Collectors.toMap(Map.Entry::getKey,
                        Map.Entry::getValue,
                        (oldValue, newValue) -> oldValue,
                        LinkedHashMap::new));

        System.out.println("分组后排序 = " + listCollection);


        // 将员工按薪资是否高于2组
        Map<Boolean, List<Person>> part = personList().stream().collect(Collectors.partitioningBy(x -> x.getAge() > 2));
        // 将员工按性别分组
        Map<String, List<Person>> group = personList().stream().collect(Collectors.groupingBy(Person::getSex));

        // 将员工先按性别分组，再按地区分组
        // 多重分组
        Map<String, Map<String, List<Person>>> group2 = personList().stream().collect(Collectors.groupingBy(Person::getSex, Collectors.groupingBy(Person::getAddress)));
        System.out.println("员工按薪资是否大于8000分组情况：" + part);
        System.out.println("员工按性别分组情况：" + group);
        System.out.println("员工按性别、地区：" + group2);


        // 分组求和--summingInt
        Map<String, Integer> collect = personList().stream()
                .collect(Collectors.groupingBy(
                                Person::getSex,
                                Collectors.summingInt(Person::getAge)
                        )
                );
        System.out.println("分组求和 = " + collect);

        // 分组个数
        Map<String, Long> collect1 = personList().stream()
                .collect(Collectors.groupingBy(
                                Person::getSex,
                                Collectors.counting()
                        )
                );
        System.out.println("分组个数 = " + collect1);

//        .sorted(Comparator.comparing(Person::getAge).reversed())
//                .map(Person::getName).collect(Collectors.toList())
        // map排序成list
        List<Map.Entry<String, Long>> collect2 = collect1.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()).collect(Collectors.toList());

        System.out.println("map排序 = " + collect2);


        List<Map.Entry<String, Long>> collect3 = collect1.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(1)
                .collect(Collectors.toList());

        System.out.println("map排序top = " + collect3);


        // 多种排序 先按工资再按年龄升序排序
        //避免null
        List<String> newList3 = personList().stream()
                .sorted(Comparator.comparing(Person::getAge, Comparator.nullsLast(Comparator.naturalOrder())) // 判断null
                        .thenComparing(Person::getAge, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(Person::getName)
                .toList();
        System.out.println("newList3 = " + newList3);
    }

    @Test
    void test_groupingBy2() {

        // 分组转list
        Collection<List<Person>> listCollection = personList().stream().collect(Collectors.groupingBy(Person::getSex)).values();
        System.out.println("分组转list = " + listCollection);

        // 分组后排序
        Map<Integer, List<Person>> sortedGroupedPeople = personList().stream()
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
    void test3() {

        List<Person> personedList = personList();
        System.out.println("personList() = " + personedList);
        personedList.get(0).setAge(null);
        System.out.println("personList setAge = " + personedList);

        // 多种排序 先按工资再按年龄升序排序
        //避免null
        List<Person> newList3 = personedList.stream()
                .sorted(Comparator.comparing(Person::getAge, Comparator.nullsLast(Comparator.naturalOrder())) // 属性值为null的,也可以排序,按照顺序排序
                        .thenComparing(Person::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        System.out.println("newList3 = " + newList3);
    }


    static List<Person> personList;
    static List<Person> personList2;

    @BeforeEach
    public void beforeAll() {
        personList = new ArrayList<>() {{
            add(Person.builder().id(1).name("张三").sex("男").age(20).address("安徽").build());
            add(Person.builder().id(2).name("李四").sex("男").age(21).address("安徽").build());
            add(Person.builder().id(3).name("王五").sex("男").age(20).address("江苏").build());
            add(Person.builder().id(4).name("赵六").sex("女").age(24).address("上海").build());
        }};

        personList2 = Arrays.asList(
                Person.builder().id(1).name("张三").sex("男").age(18).address("安徽").build(),
                Person.builder().id(2).name("李四").sex("男").age(20).address("安徽").build(),
                Person.builder().id(3).name("王五").sex("女").age(18).address("江苏").build(),
                Person.builder().id(4).name("赵六").sex("女").age(22).address("上海").build(),
                Person.builder().id(5).name("孙七").sex("男").age(18).address("安徽").build(),
                Person.builder().id(6).name("周八").sex("女").age(20).address("上海").build()
        );
    }

    @Test
    void test_分组list() {
        Map<String, List<String>> collect = personList.stream()
                .collect(Collectors.groupingBy(Person::getSex,
                        Collectors.mapping(Person::getName, Collectors.toList())
                ));
        //{女=[赵六], 男=[张三, 李四, 王五]}
        System.out.println("collect = " + collect);


        personList.stream()
                .collect(Collectors.groupingBy(Person::getSex,
                        Collectors.mapping(Person::getName, Collectors.toList())
                ));

        //排序后分组
        LinkedHashMap<String, List<Person>> collect3 = personList.stream()
                .sorted(Comparator.comparing(Person::getAge))
                .collect(Collectors.groupingBy(Person::getSex, LinkedHashMap::new, Collectors.toList()));
        System.out.println("collect3 = " + JSON.toJSONString(collect3));
    }


    @Test
    @Order(1)
    @DisplayName("场景一：按单字段分组，收集姓名为List")
    void testGroupBySingleField() {
        Map<String, List<String>> result = personList2.stream()
                .collect(Collectors.groupingBy(
                        Person::getSex,
                        Collectors.mapping(Person::getName, Collectors.toList())
                ));
        System.out.println("按性别分组，收集姓名：" + result);
        // 输出：{男=[张三, 李四, 孙七], 女=[王五, 赵六, 周八]}
    }

    @Test
    @Order(2)
    @DisplayName("场景二：按多字段联合分组（sex + age）")
    void testGroupByMultipleFields() {
        record SexAgeKey(String sex, Integer age) {
        }

        Map<SexAgeKey, List<Person>> map = personList2.stream()
                .collect(Collectors.groupingBy(
                        p -> new SexAgeKey(p.getSex(), p.getAge())
                ));
        System.out.println("按性别+年龄联合分组：" + map);


        record Key2(String address, String sex, Integer age) {
        }

        Map<Key2, List<Person>> map2 = personList2.stream()
                .collect(Collectors.groupingBy(
                        p -> new Key2(p.getAddress(), p.getSex(), p.getAge())
                ));
        System.out.println("地区+性别+年龄联合分组：" + map2);
        System.out.println("地区+性别+年龄联合分组：" + JSON.toJSONString(map2));

        List<Person> list3 = map2.get(new Key2("安徽", "男", 20));
        System.out.println("map2.get(new Key2(\"安徽\", \"男\", 18)) = " + list3);


        Map<String, List<Person>> map3 = personList2.stream()
                .collect(Collectors.groupingBy(
                        p -> p.getAddress() + "_" + p.getSex() + "_" + p.getAge()
                ));
        System.out.println("地区+性别+年龄联合分组map3：" + map3);
        System.out.println("地区+性别+年龄联合分组map3：" + JSON.toJSONString(map3));
    }

    @Test
    @Order(3)
    @DisplayName("场景三：嵌套分组（先按性别，再按年龄）")
    void testNestedGrouping() {
        Map<String, Map<Integer, List<Person>>> result = personList2.stream()
                .collect(Collectors.groupingBy(
                        Person::getSex,
                        Collectors.groupingBy(Person::getAge)
                ));
        System.out.println("嵌套分组：" + result);
        // 输出：{男={18=[Person1, Person5], 20=[Person2]}, 女={18=[Person3], 20=[Person6], 22=[Person4]}}
    }

    @Test
    @Order(4)
    @DisplayName("场景四：多字段分组 + 只收集姓名字段")
    void testGroupByMultipleFieldsMappingName() {
        record SexAgeKey(String sex, Integer age) {
        }

        Map<SexAgeKey, List<String>> result = personList2.stream()
                .collect(Collectors.groupingBy(
                        p -> new SexAgeKey(p.getSex(), p.getAge()),
                        Collectors.mapping(Person::getName, Collectors.toList())
                ));
        System.out.println("按性别+年龄分组，收集姓名：" + result);
    }

    @Test
    @Order(5)
    @DisplayName("场景五：多字段分组 + 统计每组人数")
    void testGroupByMultipleFieldsCounting() {
        record SexAgeKey(String sex, Integer age) {
        }

        Map<SexAgeKey, Long> result = personList2.stream()
                .collect(Collectors.groupingBy(
                        p -> new SexAgeKey(p.getSex(), p.getAge()),
                        Collectors.counting()
                ));
        System.out.println("按性别+年龄分组，统计人数：" + result);
    }

    @Test
    @Order(6)
    @DisplayName("场景六：按性别分组 + 求每组年龄平均值")
    void testGroupBySexAveragingAge() {
        Map<String, Double> result = personList2.stream()
                .collect(Collectors.groupingBy(
                        Person::getSex,
                        Collectors.averagingInt(Person::getAge)
                ));
        System.out.println("按性别分组，求年龄平均值：" + result);
        // 输出：{男=18.666666666666668, 女=20.0}
    }

    @Test
    @Order(7)
    @DisplayName("场景七：按性别分组 + 收集为Set（去重）")
    void testGroupBySexToSet() {
        Map<String, Set<String>> result = personList2.stream()
                .collect(Collectors.groupingBy(
                        Person::getSex,
                        Collectors.mapping(Person::getName, Collectors.toSet())
                ));
        System.out.println("按性别分组，收集姓名为Set：" + result);
    }

    @Test
    @Order(8)
    @DisplayName("场景八：按性别分组 + 拼接姓名字符串")
    void testGroupBySexJoiningNames() {
        Map<String, String> result = personList2.stream()
                .collect(Collectors.groupingBy(
                        Person::getSex,
                        Collectors.mapping(Person::getName, Collectors.joining(", "))
                ));
        System.out.println("按性别分组，拼接姓名字符串：" + result);
        // 输出：{男=张三, 李四, 孙七, 女=王五, 赵六, 周八}
    }


    @Test
    void test_分组list2() {

        Map<List<? extends Serializable>, List<Person>> map = personList.stream()
                .collect(Collectors.groupingBy(
                        el -> Arrays.asList(
                                el.getAddress(),
                                el.getSex(),
                                el.getAge()
                        ),
                        Collectors.toList() // 补全的下游收集器
                ));


        System.out.println("map = " + map);
        System.out.println("collect3 = " + JSON.toJSONString(map));


        List<Person> personList1 = map.get(Arrays.asList("安徽", "男", 20));
        System.out.println("personList1 = " + personList1);


    }

    @Test
    void test32() {
        List<Person> collect = personList.stream()
                .sorted(Comparator
                        .comparing(Person::getAddress)
                        .thenComparing(Person::getSex)
                        .thenComparing(Person::getAge))
                .toList();

        System.out.println("collect = " + collect);
    }

    /**
     * 对标 test_分组list 的「先 sorted + groupingBy + LinkedHashMap::new」模式，
     * 将其从"单字段排序 + 单字段分组"扩展为"复合排序 + 复合分组"：
     * <pre>
     *   sorted(address → sex → age)          // 1. 按分组维度逐字段排序
     *   groupingBy(复合 key, LinkedHashMap)   // 2. 组按字典序保留
     * </pre>
     * <p>
     * 与 test_分组list2（无 sorted + 无 LinkedHashMap）的区别：
     * test_分组list2 的分组顺序 = 流遇到顺序（不可预测）；
     * 本方法的分组顺序 = 复合 key (address, sex, age) 的字典序。
     * <p>
     * 验证数据（@BeforeAll personList）：
     * 张三→(安徽,男,20), 李四→(安徽,男,21), 王五→(江苏,男,20), 赵六→(上海,女,24)；
     * 按 Unicode codepoint 排序后：上(U+4E0A) &lt; 安(U+5B89) &lt; 江(U+6C5F)。
     * 期望分组顺序：上海/女/24 → 安徽/男/20 → 安徽/男/21 → 江苏/男/20（按 Unicode codepoint 排序）。
     */
    @Test
    void test_分组list2_sorted() {

        LinkedHashMap<List<? extends Serializable>, List<Person>> sortedMap = personList.stream()
                // 1. 按分组维度逐字段排序 —— 保证 LinkedHashMap 插入顺序 = 字典序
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
                        LinkedHashMap::new,          // 2. 保留排序后的遇到顺序
                        Collectors.toList()
                ));

        System.out.println("sortedMap = " + sortedMap);
        System.out.println("sortedMap json = " + JSON.toJSONString(sortedMap));

        // 验证：LinkedHashMap 的 key 应按 (address, sex, age) 字典序
        List<List<? extends Serializable>> keyOrder = new ArrayList<>(sortedMap.keySet());
        System.out.println("分组 key 顺序 = " + keyOrder);

        // 中文按 Unicode codepoint 排序：上(U+4E0A) < 安(U+5B89) < 江(U+6C5F)
        // 期望分组顺序：上海/女/24 → 安徽/男/20 → 安徽/男/21 → 江苏/男/20
        // 注意：需转为 Object 避免通配符捕获导致 assertEquals 重载解析失败（JUnit 5.9.1 无 assertEquals(String,String)）
        assertEquals("上海", (Object) keyOrder.get(0).get(0));
        assertEquals("安徽", (Object) keyOrder.get(1).get(0));
        assertEquals("安徽", (Object) keyOrder.get(2).get(0));
        assertEquals("江苏", (Object) keyOrder.get(3).get(0));
    }

    /**
     * 对比：test_分组list2（HashMap，无序）vs test_分组list2_sorted（LinkedHashMap，有序）。
     * 明确展示两种实现的分组顺序差异。
     */
    @Test
    void test_分组list2_order_diff() {

        // 方式1：HashMap —— 分组顺序不可预测
        Map<List<? extends Serializable>, List<Person>> hashMap = personList.stream()
                .collect(Collectors.groupingBy(
                        el -> Arrays.asList(el.getAddress(), el.getSex(), el.getAge()),
                        Collectors.toList()
                ));

        // 方式2：sorted + LinkedHashMap —— 分组 key 按字典序
        LinkedHashMap<List<? extends Serializable>, List<Person>> linkedMap = personList.stream()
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

        // LinkedHashMap 的 key 顺序是确定性的字典序
        // Unicode 排序：上 < 安 < 江，因此 上海 排在 安徽 前面
        List<List<? extends Serializable>> keys = new ArrayList<>(linkedMap.keySet());
        assertEquals("上海", (Object) keys.get(0).get(0));
        assertEquals("安徽", (Object) keys.get(1).get(0));
        assertEquals("安徽", (Object) keys.get(2).get(0));
        assertEquals("江苏", (Object) keys.get(3).get(0));
    }
}
