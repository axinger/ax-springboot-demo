package com.github.axinger.stream;

import com.github.axinger.model.Person;
import org.junit.jupiter.api.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * filter / map / peek 变换。
 * 方法来源于原 {@code StreamTests} 的 filter+map 章节。
 */
@SuppressWarnings("all")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class StreamFilterMapTests {

    // ========================================================================
    // 三、filter + map
    // ========================================================================

    @Test
    @Order(1)
    @DisplayName("过滤 age>20 并映射姓名：filter + map")
    void filterAgeMapName() {
        List<String> list = Person.personList.stream().filter(x -> x.getAge() > 20)
                .map(Person::getName)
                .toList();
        System.out.println("age>20的 姓名：" + list);
    }

    @Test
    @Order(2)
    @DisplayName("过滤 age>20 并遍历打印")
    void filterAndForEach() {
        Person.personList.stream().filter(x -> x.getAge() > 20).forEach(System.out::println);
    }

    @Test
    @Order(3)
    @DisplayName("使用 HashSet 作为地址白名单过滤 Person 列表")
    void filterByAddressSet() {
        Set<String> set = new HashSet<>(List.of("安徽"));
        List<Person> list1 = Person.personList.stream().filter(x -> set.contains(x.getAddress())).toList();
        System.out.println("list1 = " + list1);
    }

    @Test
    @Order(4)
    @DisplayName("使用 HashSet 判断是否存在安徽籍员工")
    void anyMatchByAddressSet() {
        Set<String> set = new HashSet<>(List.of("安徽"));
        boolean b = Person.personList.stream().anyMatch(x -> set.contains(x.getAddress()));
        System.out.println("b = " + b);
    }

    @Test
    @Order(5)
    @DisplayName("使用 HashSet 过滤安徽籍员工：filter + set.contains")
    void filterByAddressSet2() {
        Set<String> set = new HashSet<>(List.of("安徽"));
        List<Person> list = Person.personList.stream().filter(x -> set.contains(x.getAddress())).toList();
        System.out.println("list = " + list);
    }

    @Test
    @Order(6)
    @DisplayName("peek 直接修改对象属性，区别于 map：peek 无返回值")
    void peekMutatesNames() {
        List<Person> list1 = Person.personList
                .stream()
                .peek((val) -> val.setName("pek:" + val.getName()))
                .toList();
        System.out.println("list1 = " + list1);
    }

    @Test
    @Order(7)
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
}
