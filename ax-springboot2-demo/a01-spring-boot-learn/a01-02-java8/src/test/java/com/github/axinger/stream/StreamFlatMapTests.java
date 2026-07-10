package com.github.axinger.stream;

import com.github.axinger.model.Person;
import com.google.common.collect.Lists;
import org.junit.jupiter.api.*;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * flatMap 扁平化。
 * 方法来源于原 {@code StreamTests} 的 flatMap 章节。
 */
@SuppressWarnings("all")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class StreamFlatMapTests {

    // ========================================================================
    // 五、扁平化 flatMap
    // ========================================================================

    @Test
    @Order(1)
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
    @Order(2)
    @DisplayName("List<List<String>> 拍扁为一个 List")
    void flatMapListOfLists() {
        List<List<String>> list = Arrays.asList(Arrays.asList("小明", "小红"), Arrays.asList("升高", "体重"));
        List<String> list1 = list.stream().flatMap(Collection::stream).toList();
        System.out.println("list1 = " + list1);
    }

    @Test
    @Order(3)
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

    @Test
    @Order(4)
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
    @Order(5)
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
    @Order(6)
    @DisplayName("字符串拆成字符流：flatMap + fromStringToStream 辅助方法")
    void flatMapStringToCharStream() {
        List<String> list = Arrays.asList("aa", "bb", "cc", "dd");
        list.stream().flatMap(StreamTestData::fromStringToStream).forEach(System.out::println);
    }
}
