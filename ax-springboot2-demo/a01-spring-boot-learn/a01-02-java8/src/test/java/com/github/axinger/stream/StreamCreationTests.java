package com.github.axinger.stream;

import com.github.axinger.model.Person;
import org.junit.jupiter.api.*;

import java.io.Serializable;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Stream 创建 / 转换 / ofNullable / boxing / 去重 distinct。
 * 方法来源于原 {@code StreamTests} 的 iterable、distinct、ofNullable、array、boxing 章节。
 */
@SuppressWarnings("all")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class StreamCreationTests {

    // ========================================================================
    // 一、Iterable → Stream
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
    // 二、去重 distinct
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
    // 三、ofNullable
    // ========================================================================

    @Test
    @Order(7)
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
    @Order(8)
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

    // ========================================================================
    // 四、数组流 / boxing / mapToInt
    // ========================================================================

    @Test
    @Order(9)
    @DisplayName("数组流转 List：Arrays.stream / Stream.of 遍历对象数组")
    void streamArray() {
        Object[] objects = new Object[]{1, 2, 3};
        Arrays.stream(objects).forEach(e -> System.out.println(e));
        Stream.of(objects).forEach(e -> System.out.println(e));
    }

    @Test
    @Order(10)
    @DisplayName("boxed：int 流转 Integer 流，mapToInt + boxed + toList")
    void boxedIntStream() {
        List<Integer> integers = Stream.of("1", "2")
                .mapToInt(Integer::parseInt)
                .boxed()
                .toList();
        System.out.println("integers = " + integers);
    }

    @Test
    @Order(11)
    @DisplayName("mapToInt 求字符串长度之和：mapToInt(String::length).sum")
    void mapToIntSumLengths() {
        List<String> list2 = List.of("a", "bb", "ccc", "dddd");
        int sum = list2.stream().mapToInt(a -> a.length()).sum();
        System.out.println("sum = " + sum);
    }
}
