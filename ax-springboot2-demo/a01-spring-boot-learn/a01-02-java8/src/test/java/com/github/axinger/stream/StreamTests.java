package com.github.axinger.stream;

import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson2.JSON;
import com.github.axinger.model.DeviceModel;
import com.github.axinger.model.FlowBean;
import com.github.axinger.model.Person;
import com.github.axinger.model.Staff;
import com.github.axinger.model.User;
import com.google.common.collect.Lists;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 合并的 Stream 测试类。
 * 数据来源：SteamIterableTests / StreamDistinctTests / StreamFilterMapTest / StreamFindTest /
 * StreamFlatMapTests / StreamListTests / AnyMatchTest / StreamSortedTests / StreamTest_joining /
 * StreamTest_max(*) / StreamTest_reduce / StreamTest_reducing / StreamTest_sorted /
 * StreamGroupingTests / StreamTest。
 * <p>
 * 所有方法统一使用 @Test + @Order（全局连续）+ @DisplayName（中文场景）。
 */
@SuppressWarnings("all")
public class StreamTests {

    // ========================================================================
    // 数据 helpers（统一数据源，所有方法共用）
    // ========================================================================

    /**
     * StreamGroupingTests 原始 personList() 实例方法 —— 4 条，仅 id/sex/age/address，name 为空。
     */
    private List<Person> personList() {
        List<Person> list = new ArrayList<>();
        list.add(Person.builder().id(2).sex("女").age(10).address("安徽").build());
        list.add(Person.builder().id(4).sex("女").age(12).address("江苏").build());
        list.add(Person.builder().id(1).sex("男").age(10).address("安徽").build());
        list.add(Person.builder().id(3).sex("女").age(11).address("安徽").build());
        return list;
    }

    /**
     * StreamGroupingTests 原始 personList2 —— 6 条，含 name，用于 @DisplayName 分组场景。
     */
    private List<Person> personList2() {
        return Arrays.asList(
                Person.builder().id(1).name("张三").sex("男").age(18).address("安徽").build(),
                Person.builder().id(2).name("李四").sex("男").age(20).address("安徽").build(),
                Person.builder().id(3).name("王五").sex("女").age(18).address("江苏").build(),
                Person.builder().id(4).name("赵六").sex("女").age(22).address("上海").build(),
                Person.builder().id(5).name("孙七").sex("男").age(18).address("安徽").build(),
                Person.builder().id(6).name("周八").sex("女").age(20).address("上海").build()
        );
    }

    private List<Staff> staffList() {
        List<Staff> staffList = new ArrayList<>();
        staffList.add(new Staff("张三", DateUtil.parse("2022-01-01", "yyyy-MM-dd"), new BigDecimal(10)));
        staffList.add(new Staff("张三", DateUtil.parse("2022-01-02", "yyyy-MM-dd"), new BigDecimal(14)));
        staffList.add(new Staff("张三", DateUtil.parse("2022-01-03", "yyyy-MM-dd"), new BigDecimal(11)));
        staffList.add(new Staff("张三", DateUtil.parse("2022-02-03", "yyyy-MM-dd"), new BigDecimal(10)));
        staffList.add(new Staff("张三", DateUtil.parse("2022-02-04", "yyyy-MM-dd"), new BigDecimal(10)));
        return staffList;
    }

    private static Stream<Character> fromStringToStream(String str) {
        List<Character> list = new ArrayList<>();
        for (Character c : str.toCharArray()) {
            list.add(c);
        }
        return list.stream();
    }

    // ========================================================================
    // 一、Iterable → Stream（原 SteamIterableTests）[1-2]
    // ========================================================================

    @Test
    @Order(1)
    @DisplayName("Iterable 转 Stream：通过 StreamSupport 转为大写和小写")
    void iterableToStream() {
        Iterable<String> iterable
                = Arrays.asList("Testing", "Iterable", "conversion", "to", "Stream");
        List<String> result = StreamSupport.stream(iterable.spliterator(), false)
                .map(String::toUpperCase)
                .toList();
        System.out.println("result = " + result);

        List<String> result2 = StreamSupport.stream(iterable.spliterator(), false)
                .map(String::toLowerCase)
                .toList();
        System.out.println("result2 = " + result2);
    }

    @Test
    @Order(2)
    @DisplayName("排序后按性别分组：sorted + groupingBy")
    void iterableGroupingBySex() {
        List<Person> persons = new ArrayList<>();
        persons.add(Person.builder().id(1).name("jim").sex("男").build());
        persons.add(Person.builder().id(2).name("jim").sex("女").build());
        persons.add(Person.builder().id(4).name("jim").sex("男").build());
        persons.add(Person.builder().id(3).name("jim").sex("女").build());
        persons.add(Person.builder().id(6).name("jim").sex("男").build());
        persons.add(Person.builder().id(4).name("jim").sex("女").build());

        List<Person> list = persons.stream().sorted(Comparator.comparing(Person::getId)).toList();
        System.out.println("list = " + list);

        Map<String, List<Person>> map1 = list.stream().collect(Collectors.groupingBy(Person::getSex));
        System.out.println("map1 = " + map1);
    }

    // ========================================================================
    // 二、去重 distinct（原 StreamDistinctTests）[3-6]
    // ========================================================================

    @Test
    @Order(3)
    @DisplayName("合并两个字符串流并去重：Stream.concat + distinct")
    void concatDistinctStrings() {
        String[] arr1 = {"a", "b", "c", "d"};
        String[] arr2 = {"d", "e", "f", "g"};
        Stream<String> stream1 = Stream.of(arr1);
        Stream<String> stream2 = Stream.of(arr2);
        List<String> newList = Stream.concat(stream1, stream2).distinct().toList();
        System.out.println("流合并去重 distinct：" + newList);
    }

    @Test
    @Order(4)
    @DisplayName("对象按多属性去重：TreeSet / toMap 多种实现")
    void dedupPersonByMultipleAttrs() {
        List<Person> list = new ArrayList<>();
        list.add(Person.builder().id(1).name("张三").build());
        list.add(Person.builder().id(2).name("李四").build());
        list.add(Person.builder().id(3).name("王五").build());
        list.add(Person.builder().id(4).name("赵六").build());
        list.add(Person.builder().id(4).name("孙七").build());

        // 单个属性去重
        ArrayList<Person> collect = list.stream()
                .collect(Collectors.collectingAndThen(
                        Collectors.toCollection(() -> new TreeSet<>(
                                Comparator.comparing(Person::getId))), ArrayList::new));
        System.out.println("TreeSet去重 = " + collect);

        // 多个属性去重
        List<Person> collect2 = list.stream()
                .collect(Collectors.collectingAndThen(
                        Collectors.toCollection(() -> new TreeSet<>(
                                Comparator.comparing(Person::getId)
                                        .thenComparing(Person::getName, Comparator.nullsLast(Comparator.naturalOrder()))
                        )), ArrayList::new));
        System.out.println("多个属性去重collect2 = " + collect2);

        List<Person> collect3 = list.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(() -> new TreeSet<>(
                        Comparator.comparing(Person::getId)
                                .thenComparing(Person::getName, Comparator.nullsLast(Comparator.naturalOrder()))
                )))
                .stream()
                .toList();
        System.out.println("多个属性去重collect3 = " + collect3);

        List<Person> uniquePeople = list.stream()
                .collect(Collectors.toMap(Person::getId,
                        p -> p,
                        (existing, replacement) -> existing))
                .values()
                .stream()
                .toList();
        System.out.println("toMap去重 = " + uniquePeople);
    }

    @Test
    @Order(5)
    @DisplayName("流合并去重 + limit/skip：concat + distinct + limit + skip")
    void concatDistinctLimitSkip() {
        String[] arr1 = {"a", "b", "c", "d"};
        String[] arr2 = {"d", "e", "f", "g"};

        Stream<String> stream1 = Stream.of(arr1);
        Stream<String> stream2 = Stream.of(arr2);
        List<String> newList = Stream.concat(stream1, stream2).distinct().collect(Collectors.toList());
        System.out.println("流合并去重 distinct：" + newList);

        List<Integer> collect = Stream.iterate(1, x -> x + 2).limit(10).collect(Collectors.toList());
        System.out.println("limit：" + collect);

        List<Integer> collect1 = Stream.iterate(1, x -> x + 1).limit(10).collect(Collectors.toList());
        System.out.println("limit collect1：" + collect1);

        List<Integer> collect2 = Stream.iterate(1, x -> x + 2).skip(3).limit(5).collect(Collectors.toList());
        System.out.println("skip：" + collect2);
    }

    @Test
    @Order(6)
    @DisplayName("Map 按 name 去重，冲突时保留 id 最大的记录")
    void dedupMapByName() {
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(Map.of("id", 1, "name", "张三"));
        list.add(Map.of("id", 2, "name", "李四"));
        list.add(Map.of("id", 3, "name", "王五"));
        list.add(Map.of("id", 4, "name", "王五"));

        List<Map<String, Object>> list1 = list.stream()
                .collect(Collectors.toMap(
                        value -> value.get("name"),
                        Function.identity(),
                        (existing, replacement) -> {
                            int existingId = (Integer) existing.get("id");
                            int replacementId = (Integer) replacement.get("id");
                            return existingId > replacementId ? existing : replacement;
                        }
                ))
                .values()
                .stream().toList();
        System.out.println("list1 = " + list1);
    }

    // ========================================================================
    // 三、filter + map（原 StreamFilterMapTest）[7-10]
    // ========================================================================

    @Test
    @Order(7)
    @DisplayName("过滤 age>20 并映射姓名：filter + map")
    void filterAgeMapName() {
        List<String> list = Person.personList.stream().filter(x -> x.getAge() > 20)
                .map(Person::getName)
                .toList();
        System.out.println("age>20的 姓名：" + list);
    }

    @Test
    @Order(8)
    @DisplayName("过滤 age>20 并遍历打印")
    void filterAndForEach() {
        Person.personList.stream().filter(x -> x.getAge() > 20).forEach(System.out::println);
    }

    @Test
    @Order(9)
    @DisplayName("使用 HashSet 作为地址白名单过滤 Person 列表")
    void filterByAddressSet() {
        Set<String> set = new HashSet<>(List.of("安徽"));
        List<Person> list1 = Person.personList.stream().filter(x -> set.contains(x.getAddress())).toList();
        System.out.println("list1 = " + list1);
    }

    @Test
    @Order(10)
    @DisplayName("使用 HashSet 判断是否存在安徽籍员工")
    void anyMatchByAddressSet() {
        Set<String> set = new HashSet<>(List.of("安徽"));
        boolean b = Person.personList.stream().anyMatch(x -> set.contains(x.getAddress()));
        System.out.println("b = " + b);
    }

    // ========================================================================
    // 四、查找 findFirst（原 StreamFindTest）[11]
    // ========================================================================

    @Test
    @Order(11)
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

    // ========================================================================
    // 五、扁平化 flatMap（原 StreamFlatMapTests）[12-14]
    // ========================================================================

    @Test
    @Order(12)
    @DisplayName("字符串拆成字符流：flatMap + split")
    void flatMapStringToChars() {
        List<String> list = Arrays.asList("Hello", "World");
        List<String> listNew = list.stream().flatMap(s -> {
            String[] split = s.split("");
            return Arrays.stream(split);
        }).toList();
        System.out.println("处理前的集合：" + list);
        System.out.println("处理后的集合：" + listNew);
    }

    @Test
    @Order(13)
    @DisplayName("List<List<String>> 拍扁为一个 List")
    void flatMapListOfLists() {
        List<List<String>> list = Arrays.asList(Arrays.asList("小明", "小红"), Arrays.asList("升高", "体重"));
        List<String> list1 = list.stream().flatMap(Collection::stream).toList();
        System.out.println("list1 = " + list1);
    }

    @Test
    @Order(14)
    @DisplayName("Map 的多个 List value 拍扁为 List 和 Set")
    void flatMapMapValues() {
        Map<String, List<String>> map = new HashMap<>() {{
            put("姓名", Arrays.asList("小明", "小红", "小明"));
            put("属性", Arrays.asList("升高", "体重"));
        }};
        List<String> list1 = map.entrySet().stream().flatMap(val -> val.getValue().stream()).toList();
        System.out.println("list1 = " + list1);

        Set<String> set = map.entrySet().stream().flatMap(val -> val.getValue().stream()).collect(Collectors.toSet());
        System.out.println("set = " + set);
    }

    // ========================================================================
    // 六、ofNullable 列表 + findFirst/findAny（原 StreamListTests + AnyMatchTest#1-2）[15-17]
    // ========================================================================

    @Test
    @Order(15)
    @DisplayName("Stream.ofNullable 遍历可空列表 + Optional 遍历")
    void ofNullableListForEach() {
        List<String> list = Arrays.asList("a", "b", "c");
        Stream.ofNullable(list).forEach(val -> System.out.println("val = " + val));
        if (list.size() > 2) {
            list = null;
        }
        for (String s : Optional.ofNullable(list).orElse(new ArrayList<>())) {
            System.out.println("s = " + s);
        }
    }

    @Test
    @Order(16)
    @DisplayName("过滤 age>20 取第一条：findFirst")
    void findFirstAfterFilter() {
        Optional<Person> p = Person.personList.stream().filter(x -> x.getAge() > 20).findFirst();
        System.out.println("p = " + p);
    }

    @Test
    @Order(17)
    @DisplayName("过滤 age>20 取任意一条（并行流）：findAny")
    void findAnyAfterFilter() {
        Optional<Person> p = Person.personList.stream().filter(x -> x.getAge() > 20).findAny();
        System.out.println("p = " + p);
    }

    // ========================================================================
    // 七、匹配 allMatch / anyMatch / noneMatch（原 AnyMatchTest#3-8）[18-23]
    // ========================================================================

    @Test
    @Order(18)
    @DisplayName("全部 age>20 是否成立：allMatch")
    void allMatchAge() {
        boolean b = Person.personList.stream().allMatch(val -> val.getAge() > 20);
        System.out.println("b = " + b);
    }

    @Test
    @Order(19)
    @DisplayName("是否存在 age>20：anyMatch")
    void anyMatchAge() {
        boolean b = Person.personList.stream().anyMatch(val -> val.getAge() > 20);
        System.out.println("b = " + b);
    }

    @Test
    @Order(20)
    @DisplayName("是否全部 age 都不大于 20：noneMatch")
    void noneMatchAge() {
        boolean b = Person.personList.stream().noneMatch(val -> val.getAge() > 20);
        System.out.println("b = " + b);
    }

    @Test
    @Order(21)
    @DisplayName("使用 HashSet 判断是否存在安徽籍员工：anyMatch + set.contains")
    void anyMatchByAddressSet2() {
        Set<String> set = new HashSet<>(List.of("安徽"));
        boolean b = Person.personList.stream().anyMatch(x -> set.contains(x.getAddress()));
        System.out.println("b = " + b);
    }

    @Test
    @Order(22)
    @DisplayName("使用 HashSet 过滤安徽籍员工：filter + set.contains")
    void filterByAddressSet2() {
        Set<String> set = new HashSet<>(List.of("安徽"));
        List<Person> list = Person.personList.stream().filter(x -> set.contains(x.getAddress())).toList();
        System.out.println("list = " + list);
    }

    @Test
    @Order(23)
    @DisplayName("使用 HashSet 过滤安徽籍员工取任意一条：filter + findAny")
    void findAnyByAddressSet() {
        Set<String> set = new HashSet<>(List.of("安徽"));
        Optional<Person> list = Person.personList.stream().filter(x -> set.contains(x.getAddress())).findAny();
        System.out.println("list = " + list);
    }

    // ========================================================================
    // 八、sorted 多重排序 / joining / max / reduce / reducing（原 StreamSortedTests + joining + max*）[24-34]
    // ========================================================================

    @Test
    @Order(24)
    @DisplayName("User 多重排序：area 逆序(nullsFirst) + id 正序，含 null 元素")
    void sortedWithNullsComparator() {
        List<User> list = List.of(
                User.builder().id(1).name("jim").area("安徽").build(),
                User.builder().id(2).name("tom").area("安徽").build(),
                User.builder().id(3).name("jim").build()
        );
        List<User> list1 = list.stream()
                .sorted(
                        Comparator.comparing(User::getArea, Comparator.nullsFirst(String::compareTo))
                                .reversed()
                                .thenComparing(User::getId)
                )
                .toList();
        System.out.println("list 无 null ,但对比的 key 可能null = " + list1);

        User build3 = null;
        List<User> list2 = new ArrayList<>(Collections.singletonList(build3));
        list2.addAll(list1);
        System.out.println("list2 = " + list2);

        List<User> list3 = list2.stream()
                .sorted(
                        Comparator.nullsFirst(
                                Comparator.comparing(User::getArea, Comparator.nullsFirst(String::compareTo))
                                        .reversed()
                                        .thenComparing(User::getId)
                        )
                )
                .toList();
        System.out.println("list 可能有 null ,同时对比的 key 可能null = " + list3);
    }

    @Test
    @Order(25)
    @DisplayName("拼接姓名：joining 无分隔符 / 自定义分隔符 / 头尾缀")
    void collectJoiningNames() {
        String names = Person.personList.stream().map(Person::getName).collect(Collectors.joining(","));
        System.out.println("所有员工的姓名：" + names);

        String string = Person.personList.stream().map(Person::getName).collect(Collectors.joining("-"));
        System.out.println("拼接后的字符串：" + string);

        List<String> list = Arrays.asList("A", "B", "C");
        String string2 = list.stream().collect(Collectors.joining("-", "头", "尾"));
        System.out.println("拼接后的字符串：" + string2);
    }

    @Test
    @Order(26)
    @DisplayName("按字符串长度求最长元素：max(Comparator.comparing(String::length))")
    void maxByStringLength() {
        List<String> list = Arrays.asList("adnm", "admmt", "pot", "xbangd", "weoujgsd");
        Optional<String> max = list.stream().max(Comparator.comparing(String::length));
        System.out.println("最长的字符串：" + max.get());
    }

    @Test
    @Order(27)
    @DisplayName("Integer 自然排序与自定义 Comparator 求最大值")
    void maxIntegerNaturalAndCustom() {
        List<Integer> list = Arrays.asList(7, 6, 9, 4, 11, 6);
        Optional<Integer> max = list.stream().max(Integer::compareTo);
        System.out.println("自然排序的最大值：" + max.get());

        Optional<Integer> max2 = list.stream().max(new Comparator<Integer>() {
            @Override
            public int compare(Integer o1, Integer o2) {
                return o1.compareTo(o2);
            }
        });
        System.out.println("自定义排序的最大值：" + max2.get());
    }

    @Test
    @Order(28)
    @DisplayName("Person 按年龄求最大年龄员工及其姓名：max(Comparator.comparingInt)")
    void maxPersonByAge() {
        final Optional<Person> optionalPerson = Person.personList.stream().max(Comparator.comparingInt(Person::getAge));
        System.out.println("员工年龄最大值员工：" + optionalPerson.get());

        final Optional<String> optional = Person.personList.stream().max(Comparator.comparingInt(Person::getAge)).map(Person::getName);
        System.out.println("员工年龄最大值的姓名 = " + optional.orElse(null));
    }

    @Test
    @Order(29)
    @DisplayName("reduce 求和 / 求积 / max 多种写法：reduce + Comparator")
    void reduceSumAndProduct() {
        List<Integer> list = Arrays.asList(0, 1, 3, 2, 8, 11, 4);
        Optional<Integer> sum = list.stream().reduce((x, y) -> x + y);
        Optional<Integer> sum2 = list.stream().reduce(Integer::sum);
        Integer sum3 = list.stream().reduce(0, Integer::sum);

        final Integer sum4 = list.stream().collect(Collectors.summingInt(value -> value));
        System.out.println("list求和：" + sum.get() + "," + sum2.get() + "," + sum3 + " Collectors方式求和 sum4 = " + sum4);

        Optional<Integer> product = list.stream().reduce((x, y) -> x * y);
        System.out.println("list求积：" + product.get());

        Optional<Integer> max = list.stream().reduce((x, y) -> x > y ? x : y);
        Optional<Integer> max1 = list.stream().max(Integer::max);
        Optional<Integer> max2 = list.stream().max(Comparator.naturalOrder());
        System.out.println("降序,查找最小 = " + list.stream().max(Comparator.reverseOrder()));
        Integer max3 = list.stream().reduce(1, Integer::max);
        System.out.println("最大值：" + max.get() + ",max1错误用法 = " + max1.get() + ",max2 = " + max2 + ",max3 = " + max3);

        List<Integer> list1 = Arrays.asList(1, 2, 3, 4, 5, 6);
        System.out.println("最大值 max 正确用法,所以需要用排序方法：" + list1.stream().max((a, b) -> {
            if (a > b) {
                return 1;
            } else return -1;
        }).get());

        int a = Stream.of(2, 1, 4, 5, 3).max((v, k) -> {
            System.out.println("v = " + v);
            System.out.println("k = " + k);
            int result = Integer.max(v, k);
            System.out.println("result = " + result);
            return result;
        }).get();
        System.out.println(a);
    }

    @Test
    @Order(30)
    @DisplayName("reducing 自定义归约：扣税薪资总和 / String::join")
    void reducingCustom() {
        List<Person> localList = new ArrayList<>();
        localList.add(Person.builder().id(1).name("jim").age(1).build());
        localList.add(Person.builder().id(1).name("tom").age(1).build());
        localList.add(Person.builder().id(1).name("jack").age(1).build());

        Integer sum = localList.stream().map(Person::getAge).reduce(0, (i, j) -> (i + j + 1));
        System.out.println("员工扣税薪资总和：" + sum);

        Optional<Integer> sum2 = localList.stream().map(val -> val.getAge() + 1).reduce(Integer::sum);
        System.out.println("员工薪资总和：" + sum2.get());

        int sum1 = localList.stream().map(val -> val.getAge() + 1).mapToInt(Integer::valueOf).sum();
        System.out.println("sum1 = " + sum1);

        Optional<String> reduce = localList.stream().map(val -> val.getName()).reduce(String::join);
        System.out.println("String::join = " + reduce);
    }

    @Test
    @Order(31)
    @DisplayName("Person 排序多种写法：正序 / 逆序 / nullsLast / 自定义降序")
    void sortedPersonByNameVariants() {
        List<Person> localList = new ArrayList<>();
        localList.add(Person.builder().id(1).build());
        localList.add(Person.builder().id(1).build());
        localList.add(Person.builder().id(1).build());
        localList.add(Person.builder().id(1).build());
        localList.add(Person.builder().id(1).build());

        List<String> newList = localList.stream().sorted(Comparator.comparing(Person::getAge)).map(Person::getName)
                .collect(Collectors.toList());
        List<String> newList2 = localList.stream().sorted(Comparator.comparing(Person::getAge).reversed())
                .map(Person::getName).collect(Collectors.toList());
        List<String> newList3 = localList.stream()
                .sorted(Comparator.comparing(Person::getAge, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Person::getAge, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(Person::getName)
                .collect(Collectors.toList());
        List<String> newList4 = localList.stream().sorted((p1, p2) -> {
            if (p1.getAge() == p2.getAge()) {
                return p2.getAge() - p1.getAge();
            } else {
                return p2.getAge() - p1.getAge();
            }
        }).map(Person::getName).collect(Collectors.toList());

        System.out.println("按工资升序排序：" + newList);
        System.out.println("按工资降序排序：" + newList2);
        System.out.println("先按工资再按年龄升序排序：" + newList3);
        System.out.println("先按工资再按年龄自定义降序排序：" + newList4);
    }

    // ========================================================================
    // 九、分组 groupingBy / partitioningBy（原 StreamGroupingTests）[32-47]
    // ========================================================================

    @Test
    @Order(32)
    @DisplayName("综合：分组 / 分区 / 求和 / 计数 / map排序 / top")
    void groupingByFieldSummingSorting() {
        Collection<List<Person>> listCollection = personList().stream().collect(Collectors.groupingBy(Person::getSex)).values();
        System.out.println("分组转list = " + listCollection);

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

        Map<Boolean, List<Person>> part = personList().stream().collect(Collectors.partitioningBy(x -> x.getAge() > 2));
        Map<String, List<Person>> group = personList().stream().collect(Collectors.groupingBy(Person::getSex));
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
        List<String> newList3 = personList().stream()
                .sorted(Comparator.comparing(Person::getAge, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Person::getAge, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(Person::getName)
                .toList();
        System.out.println("newList3 = " + newList3);
    }

    @Test
    @Order(33)
    @DisplayName("先排序再按 age 分组，结果转 LinkedHashMap 保留顺序")
    void groupingAfterSort() {
        Collection<List<Person>> listCollection = personList().stream().collect(Collectors.groupingBy(Person::getSex)).values();
        System.out.println("分组转list = " + listCollection);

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
    @Order(34)
    @DisplayName("null 安全排序：age 置 null，使用 nullsLast 排序")
    void sortWithNullsLast() {
        List<Person> personedList = personList();
        System.out.println("personList() = " + personedList);
        personedList.get(0).setAge(null);
        System.out.println("personList setAge = " + personedList);

        List<Person> newList3 = personedList.stream()
                .sorted(Comparator.comparing(Person::getAge, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Person::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        System.out.println("newList3 = " + newList3);
    }

    @Test
    @Order(35)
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
    @Order(36)
    @DisplayName("场景一：按单字段分组，收集姓名为 List")
    void groupingBySingleField() {
        Map<String, List<String>> result = personList2().stream()
                .collect(Collectors.groupingBy(
                        Person::getSex,
                        Collectors.mapping(Person::getName, Collectors.toList())
                ));
        System.out.println("按性别分组，收集姓名：" + result);
    }

    @Test
    @Order(37)
    @DisplayName("场景二：按多字段联合分组（sex + age），使用 record 作 key")
    void groupingByMultipleFields() {
        record SexAgeKey(String sex, Integer age) {
        }

        Map<SexAgeKey, List<Person>> map = personList2().stream()
                .collect(Collectors.groupingBy(
                        p -> new SexAgeKey(p.getSex(), p.getAge())
                ));
        System.out.println("按性别+年龄联合分组：" + map);

        record Key2(String address, String sex, Integer age) {
        }

        Map<Key2, List<Person>> map2 = personList2().stream()
                .collect(Collectors.groupingBy(
                        p -> new Key2(p.getAddress(), p.getSex(), p.getAge())
                ));
        System.out.println("地区+性别+年龄联合分组：" + map2);
        System.out.println("地区+性别+年龄联合分组：" + JSON.toJSONString(map2));

        List<Person> list3 = map2.get(new Key2("安徽", "男", 20));
        System.out.println("map2.get(new Key2(\"安徽\", \"男\", 20)) = " + list3);

        Map<String, List<Person>> map3 = personList2().stream()
                .collect(Collectors.groupingBy(
                        p -> p.getAddress() + "_" + p.getSex() + "_" + p.getAge()
                ));
        System.out.println("地区+性别+年龄联合分组map3：" + map3);
        System.out.println("地区+性别+年龄联合分组map3：" + JSON.toJSONString(map3));
    }

    @Test
    @Order(38)
    @DisplayName("场景三：嵌套分组（先按性别，再按年龄）")
    void nestedGrouping() {
        Map<String, Map<Integer, List<Person>>> result = personList2().stream()
                .collect(Collectors.groupingBy(
                        Person::getSex,
                        Collectors.groupingBy(Person::getAge)
                ));
        System.out.println("嵌套分组：" + result);
    }

    @Test
    @Order(39)
    @DisplayName("场景四：多字段分组 + 只收集姓名字段")
    void groupingByMultipleFieldsMappingName() {
        record SexAgeKey(String sex, Integer age) {
        }

        Map<SexAgeKey, List<String>> result = personList2().stream()
                .collect(Collectors.groupingBy(
                        p -> new SexAgeKey(p.getSex(), p.getAge()),
                        Collectors.mapping(Person::getName, Collectors.toList())
                ));
        System.out.println("按性别+年龄分组，收集姓名：" + result);
    }

    @Test
    @Order(40)
    @DisplayName("场景五：多字段分组 + 统计每组人数")
    void groupingByMultipleFieldsCounting() {
        record SexAgeKey(String sex, Integer age) {
        }

        Map<SexAgeKey, Long> result = personList2().stream()
                .collect(Collectors.groupingBy(
                        p -> new SexAgeKey(p.getSex(), p.getAge()),
                        Collectors.counting()
                ));
        System.out.println("按性别+年龄分组，统计人数：" + result);
    }

    @Test
    @Order(41)
    @DisplayName("场景六：按性别分组 + 求每组年龄平均值")
    void groupingByAveragingAge() {
        Map<String, Double> result = personList2().stream()
                .collect(Collectors.groupingBy(
                        Person::getSex,
                        Collectors.averagingInt(Person::getAge)
                ));
        System.out.println("按性别分组，求年龄平均值：" + result);
    }

    @Test
    @Order(42)
    @DisplayName("场景七：按性别分组 + 收集为 Set（去重）")
    void groupingByToSet() {
        Map<String, Set<String>> result = personList2().stream()
                .collect(Collectors.groupingBy(
                        Person::getSex,
                        Collectors.mapping(Person::getName, Collectors.toSet())
                ));
        System.out.println("按性别分组，收集姓名为Set：" + result);
    }

    @Test
    @Order(43)
    @DisplayName("场景八：按性别分组 + 拼接姓名字符串")
    void groupingByJoiningNames() {
        Map<String, String> result = personList2().stream()
                .collect(Collectors.groupingBy(
                        Person::getSex,
                        Collectors.mapping(Person::getName, Collectors.joining(", "))
                ));
        System.out.println("按性别分组，拼接姓名字符串：" + result);
    }

    @Test
    @Order(44)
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
    @Order(45)
    @DisplayName("多字段排序：address → sex → age，复合排序")
    void sortByAddressSexAge() {
        List<Person> collect = Person.personList.stream()
                .sorted(Comparator
                        .comparing(Person::getAddress)
                        .thenComparing(Person::getSex)
                        .thenComparing(Person::getAge))
                .toList();
        System.out.println("collect = " + collect);
    }

    @Test
    @Order(46)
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
    @Order(47)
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

    // ========================================================================
    // 十、StreamTest 剩余方法（groupingBy / partitioningBy / reduce / flatMap / peek / toMap 等）[48-82]
    // ========================================================================

    @Test
    @Order(48)
    @DisplayName("Stream.ofNullable 对流式空值处理：count / map / ifPresentOrElse")
    void ofNullableStream() {
        List<String> list = null;
        long count = Stream.ofNullable(list).count();
        System.out.println("count = " + count);

        List<Integer> list1 = Stream.ofNullable(list).map(List::size).toList();
        System.out.println("list1 = " + list1);

        Stream.ofNullable(list).findFirst().ifPresentOrElse(val -> {
            System.out.println("val = " + val);
        }, () -> {
            System.out.println("null值");
        });

        Optional<String> element = Optional.ofNullable(list)
                .flatMap(l -> l.size() > 2 ? Optional.ofNullable(l.get(2)) : Optional.empty());
        System.out.println("element = " + element);

        list = List.of("a", "b");
        Optional.ofNullable(list)
                .map(l -> {
                    System.out.println("l = " + l);
                    return l.size() > 1 ? l.get(1) : null;
                }).ifPresentOrElse(val -> {
                    System.out.println("val = " + val);
                }, () -> {
                    System.out.println("index2: null值");
                });
    }

    @Test
    @Order(49)
    @DisplayName("mapToInt 求字符串长度之和：mapToInt(String::length).sum")
    void mapToIntSumLengths() {
        List<String> list2 = List.of("a", "bb", "ccc", "dddd");
        int sum = list2.stream().mapToInt(a -> a.length()).sum();
        System.out.println("sum = " + sum);
    }

    @Test
    @Order(50)
    @DisplayName("按日期月份分组，并对产量求和：groupingBy + reducing")
    void groupingByDateAndSumming() {
        Map<String, List<Staff>> collect = staffList().stream().collect(
                Collectors.groupingBy(
                        o -> DateUtil.format(o.getDate(), "yyyy-MM")
                ));
        System.out.println("日期月分组 = " + collect);

        Map<String, BigDecimal> collect1 = staffList().stream().collect(
                Collectors.groupingBy(
                        o -> DateUtil.format(o.getDate(), "yyyy-MM"),
                        Collectors.mapping(Staff::getYield, Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                        )));
        System.out.println("日期分组求和 = " + collect1);
    }

    @Test
    @Order(51)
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
    @Order(52)
    @DisplayName("boxed：int 流转 Integer 流，mapToInt + boxed + toList")
    void boxedIntStream() {
        List<Integer> integers = Stream.of("1", "2")
                .mapToInt(Integer::parseInt)
                .boxed()
                .toList();
        System.out.println("integers = " + integers);
    }

    @Test
    @Order(53)
    @DisplayName("peek 直接修改对象属性，区别于 map：peek 无返回值")
    void peekMutatesNames() {
        List<Person> list1 = Person.personList
                .stream()
                .peek((val) -> val.setName("pek:" + val.getName()))
                .toList();
        System.out.println("list1 = " + list1);
    }

    @Test
    @Order(54)
    @DisplayName("按状态过滤后分组计数，并对 Map 按 value 倒序排序")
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

    @Test
    @Order(55)
    @DisplayName("统计：count / average / max / sum / IntSummaryStatistics")
    void summingAverageMaxStats() {
        long count = Person.personList.size();
        System.out.println("count = " + count);

        Double average = Person.personList.stream().collect(Collectors.averagingDouble(Person::getAge));
        System.out.println("average = " + average);

        Person.personList.stream().map(Person::getAge).max(Integer::compare).ifPresent(val -> System.out.println("max = " + val));

        Integer sum = Person.personList.stream().mapToInt(Person::getAge).sum();
        System.out.println("sum = " + sum);

        IntSummaryStatistics collect1 = Person.personList.stream().collect(Collectors.summarizingInt(Person::getAge));
        System.out.println("collect1.getCount() = " + collect1.getCount());
        System.out.println("collect1.getSum() = " + collect1.getSum());
        System.out.println("collect1.getMax() = " + collect1.getMax());
        System.out.println("collect1.getMin() = " + collect1.getMin());
        System.out.println("collect1.getAverage() = " + collect1.getAverage());
    }

    @Test
    @Order(56)
    @DisplayName("自定义收集器求和字符串，以及 FlowBean 的 accumulate/combine 合并")
    void collectCustomAccumulator() {
        String concat = Stream.of("a", "2").collect(StringBuilder::new, StringBuilder::append,
                        StringBuilder::append)
                .toString();
        System.out.println("concat = " + concat);

        List<FlowBean> list = List.of(
                FlowBean.builder().upFlow(10).downFlow(11).build(),
                FlowBean.builder().upFlow(20).downFlow(21).build()
        );
        FlowBean outV = list.stream().collect(FlowBean::new, FlowBean::accumulate, FlowBean::combine);
        System.out.println("outV = " + outV);
    }

    @Test
    @Order(57)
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
    @Order(58)
    @DisplayName("IntStream 计算相邻元素之差，以及差值求和")
    void diffOfConsecutive() {
        List<Integer> nums = Arrays.asList(1, 2, 3, 4, 5);
        List<Integer> list = IntStream.range(0, nums.size() - 1)
                .map(i -> nums.get(i + 1) - nums.get(i))
                .boxed()
                .toList();
        System.out.println("list = " + list);

        Integer collect = IntStream.range(0, nums.size() - 1)
                .map(i -> nums.get(i + 1) - nums.get(i))
                .boxed()
                .collect(Collectors.summingInt(Integer::intValue));
        System.out.println("collect = " + collect);
    }

    @Test
    @Order(59)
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
    @Order(60)
    @DisplayName("Optional 判空后遍历空 list：orElse + stream")
    void optionalNullStream() {
        List listNull = null;
        Optional.ofNullable(listNull).orElse(new ArrayList<>()).stream()
                .forEach(val -> System.out.println("Optional 和 Stream val = " + val));
    }

    @Test
    @Order(61)
    @DisplayName("两个 Map List 按 id 匹配合并 age 字段：forEach + filter + findFirst")
    void mergeMapListsById() {
        List<Map<Object, Object>> list1 = Lists.newArrayList(new HashMap() {{
            put("id", "1");
            put("name", "jim");
            put("age", "");
        }}, new HashMap() {{
            put("id", "2");
            put("name", "tom");
            put("age", "");
        }});

        List<Map<Object, Object>> list2 = Lists.newArrayList(new HashMap() {{
            put("id", "1");
            put("age", "10");
        }}, new HashMap() {{
            put("id", "2");
            put("age", "12");
        }});

        list1.stream().forEach(m -> {
            final Object age = list2.stream().filter(m2 -> Objects.equals(m.get("id"), m2.get("id")))
                    .findFirst().map(val -> val.get("age")).orElse("");
            m.put("age", age);
        });
        System.out.println("list1 = " + list1);
    }

    @Test
    @Order(62)
    @DisplayName("limit 超出长度不报错，只返回实际元素")
    void limitWithinSize() {
        final List<Integer> list = Lists.newArrayList(1, 2, 3);
        list.stream().limit(3).forEach(System.out::println);
    }

    @Test
    @Order(63)
    @DisplayName("limit 在空列表上的行为：forEach / collect 均为空")
    void limitOnEmptyList() {
        final List<Integer> list = Lists.newArrayList();
        list.stream().limit(1).forEach(val -> System.out.println("val = " + val));
        final List<Integer> collect = list.stream().limit(1).collect(Collectors.toList());
        System.out.println("collect = " + collect);
    }

    @Test
    @Order(64)
    @DisplayName("skip + limit 组合：跳过前 2 个再取 1 个")
    void skipAndLimit() {
        final List<Integer> list = Lists.newArrayList(1, 2);
        List<Integer> list1 = list.stream().skip(2).limit(1).toList();
        System.out.println("list1 = " + list1);
    }

    @Test
    @Order(65)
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

    @Test
    @Order(66)
    @DisplayName("parallelStream 倒序排序：sorted(Comparator.reverseOrder())")
    void reverseOrderParallel() {
        final List<Integer> list1 = Lists.newArrayList(1, 3, 2, 4);
        final List<Integer> list2 = list1.parallelStream().sorted(Comparator.reverseOrder()).collect(Collectors.toList());
        System.out.println("倒序 = " + list2);
    }

    @Test
    @Order(67)
    @DisplayName("索引映射：indexOf / IntStream.rangeClosed / descendingIterator / ListUtil.reverseNew")
    void indexesAndReverse() {
        final List<Integer> list1 = Lists.newArrayList(1, 3, 2, 4);

        List<Integer> list = list1.stream().map(val -> list1.indexOf(val)).toList();
        System.out.println("list = " + list);

        List<Integer> list2 = IntStream.rangeClosed(0, list1.size() - 1).mapToObj(i -> {
            System.out.println("i = " + i);
            return i;
        }).toList();
        System.out.println("list2 = " + list2);

        Stream.of("1", "2", "20", "3")
                .collect(Collectors.toCollection(ArrayDeque::new))
                .descendingIterator()
                .forEachRemaining(System.out::println);

        List<Integer> reverse = ListUtil.reverseNew(list1);
        System.out.println("reverse = " + reverse);
        System.out.println("list1 = " + list1);
    }

    @Test
    @Order(68)
    @DisplayName("list 嵌套 flatMap 取 map values，拍扁并转 double（含 null 安全）")
    void flatMapMapValuesToDouble() {
        String name = null;
        final Map<String, Object> map = new HashMap() {{
            put("name", name);
            put("age", 10);
        }};
        System.out.println("map = " + map);
        final ArrayList<Map<String, Object>> list = Lists.newArrayList(map);

        final List<Object> collect = list.stream().flatMap(el ->
                Optional.ofNullable(el).map(Map::values).orElse(new ArrayList<>()).stream()
        ).collect(Collectors.toList());
        System.out.println("collect = " + collect);

        final List<Double> collect2 = list.parallelStream()
                .flatMap(el -> Optional.ofNullable(el).map(Map::values).orElse(new ArrayList<>()).stream())
                .map(el -> Double.parseDouble(Optional.ofNullable(el).orElse(0).toString()))
                .collect(Collectors.toList());
        System.out.println("collect2 = " + collect2);
    }

    @Test
    @Order(69)
    @DisplayName("数组流转 List：Arrays.stream / Stream.of 遍历对象数组")
    void streamArray() {
        Object[] objects = new Object[]{1, 2, 3};
        Arrays.stream(objects).forEach(e -> System.out.println(e));
        Stream.of(objects).forEach(e -> System.out.println(e));
    }

    @Test
    @Order(70)
    @DisplayName("List<List<Person>> 拍扁为一个 Person 流：flatMap")
    void flatMapListOfPersonLists() {
        List<Person> list = new ArrayList<Person>() {{
            add(Person.builder().id(1).build());
            add(Person.builder().id(1).build());
            add(Person.builder().id(1).build());
            add(Person.builder().id(1).build());
        }};

        List<Person> list2 = new ArrayList<Person>() {{
            add(Person.builder().id(1).build());
            add(Person.builder().id(1).build());
            add(Person.builder().id(1).build());
            add(Person.builder().id(1).build());
        }};

        List<List<Person>> list3 = new ArrayList<>();
        list3.add(list);
        list3.add(list2);

        list3.stream().flatMap(e -> e.stream()).forEach(e ->
                System.out.println("flatMap 拍扁 e = " + e));
    }

    @Test
    @Order(71)
    @DisplayName("字符串拆成字符流：flatMap + fromStringToStream 辅助方法")
    void flatMapStringToCharStream() {
        List<String> list = Arrays.asList("aa", "bb", "cc", "dd");
        list.stream().flatMap(StreamTests::fromStringToStream).forEach(System.out::println);
    }

    @Test
    @Order(72)
    @DisplayName("自然顺序排序：sorted() 打印")
    void sortNaturalOrder() {
        List list = Arrays.asList(1, 2, 4, 3, -1);
        list.stream().sorted().forEach(System.out::println);
    }

    @Test
    @Order(73)
    @DisplayName("Person 多字段排序：按 age / name / name+age 复合排序")
    void sortPersonByAgeNameMulti() {
        List<Person> persons = new ArrayList<Person>() {{
            add(Person.builder().id(1).age(18).build());
            add(Person.builder().id(1).age(17).build());
            add(Person.builder().id(1).age(16).build());
            add(Person.builder().id(1).age(20).build());
        }};

        List<Person> result0 = persons.stream().sorted(Comparator.comparing(Person::getAge)).collect(Collectors.toList());
        System.out.println("getAge = " + result0);

        List<Person> result = persons.stream().sorted(Comparator.comparing(Person::getName)).collect(Collectors.toList());
        System.out.println("getName = " + result);

        List<Person> result2 = persons.stream().sorted(Comparator.comparing(Person::getName).thenComparing(Person::getAge)).collect(Collectors.toList());
        System.out.println("result2 = " + result2);
    }

    @Test
    @Order(74)
    @DisplayName("partitioningBy 按年龄是否大于 18 分区：true/false 两个列表")
    void partitioningByAge() {
        Map<Boolean, List<Person>> collect = Person.personList.stream().collect(Collectors.partitioningBy(p -> p.getAge() > 18));
        System.out.println("collect = " + collect);
    }

    @Test
    @Order(75)
    @DisplayName("reduce 多种求和：带初始值 / 无初始值返回 Optional / mapToInt.sum")
    void reduceSumVariants() {
        List<Integer> list = Arrays.asList(1, 2, 3, 4, 5);

        Integer reduce1 = list.stream().reduce(1, (e1, e2) -> {
            System.out.println("reduce 1 : e1 = " + e1 + " e2 = " + e1);
            return e1 + e2;
        });
        System.out.println("reduce1 = " + reduce1);

        Optional<Integer> reduce2 = list.stream().reduce((e1, e2) -> {
            System.out.println("reduce 1 : e1 = " + e1 + " e2 = " + e1);
            return e1 + e2;
        });
        System.out.println("reduce2 = " + reduce2);

        Integer reduceSum = list.stream().reduce(Integer::sum).get();
        System.out.println("reduceSum = " + reduceSum);

        Integer reduceSum0 = list.stream().reduce(0, Integer::sum);
        System.out.println("reduceSum0 = " + reduceSum0);

        Integer reduceSum1 = list.stream().reduce(2, Integer::sum);
        System.out.println("reduceSum1 = " + reduceSum1);

        Integer mapToIntSum = list.stream().mapToInt(Integer::valueOf).sum();
        System.out.println("mapToIntSum = " + mapToIntSum);
    }

    @Test
    @Order(76)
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
    @Order(77)
    @DisplayName("collectingAndThen 将结果转为不可变列表：unmodifiableList")
    void collectingAndThenUnmodifiable() {
        Stream<String> stream = Stream.of("d", "a", "c", "d");
        List<String> list = stream.collect(Collectors.collectingAndThen(Collectors.toList(), Collections::<String>unmodifiableList));
        System.out.println(list);
    }

    @Test
    @Order(78)
    @DisplayName("collectingAndThen 统计总数：counting 等价于 count")
    void countingCollector() {
        Stream<String> stream = Stream.of("1", "2", "3", "4");
        Long result = stream.collect(Collectors.counting());
        System.out.println(result);
        System.out.println(Arrays.asList("1", "2", "3", "4").stream().count());
    }

    @Test
    @Order(79)
    @DisplayName("按 identity 分组计数：groupingBy + counting")
    void groupingByCountWords() {
        Stream<String> stream = Stream.of("apple", "apple", "pear", "banana");
        Map<String, Long> map = stream.collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        System.out.println(map);
    }

    @Test
    @Order(80)
    @DisplayName("Map 排序 / 改 value：按 key 升序，map 改变 value 值")
    void mapSortAndTransform() {
        Map<String, Object> map = new LinkedHashMap();
        map.put("3", "c");
        map.put("1", "a");
        map.put("2", "b");

        System.out.println("map = " + map);

        Map<String, Object> sorted = map.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (oldVal, newVal) -> oldVal, LinkedHashMap::new));
        System.out.println("升序按值排序后的map: " + sorted);

        Map<String, Object> collect = map.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, value -> value.getValue() + "aaa"));
        System.out.println("map改变value值 = " + collect);

        Map<String, Object> collect2 = map.entrySet().stream().map(val -> {
            val.setValue(val.getValue() + "ccc");
            return val;
        }).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        System.out.println("map改变value值 = " + collect2);
    }

    @Test
    @Order(81)
    @DisplayName("toMap 合并重复 key：按 id 去重冲突保留首个，value 取 Person 本身")
    void toMapMergeById() {
        Map<Integer, Person> map = Person.personList.stream()
                .collect(Collectors.toMap(Person::getId,
                        Function.identity(),
                        (k1, k2) -> k1));
        System.out.println("toMap = " + map);
    }

    @Test
    @Order(82)
    @DisplayName("teeing 同时求最小和最大年龄员工，合并为一个 Map")
    void teeingMinMax() {
        Map<String, Person> map = Person.personList.stream()
                .collect(Collectors.teeing(
                        Collectors.minBy(Comparator.comparing(Person::getAge)),
                        Collectors.maxBy(Comparator.comparing(Person::getAge)),
                        (min, max) -> Map.of(
                                "max", max.get(),
                                "min", min.get()
                        )
                ));
        System.out.println("teeing map = " + map);
    }

    @Test
    @Order(83)
    @DisplayName("skip + limit 截取子序列：跳过 1 个取 3 个")
    void skipLimitRange() {
        List<Integer> list = Arrays.asList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
        List<Integer> list1 = list.stream()
                .skip(1)
                .limit(3)
                .toList();
        System.out.println("list1 = " + list1);
    }

    @Test
    @Order(84)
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
}

