package com.github.axinger.stream;

import cn.hutool.core.collection.ListUtil;
import com.github.axinger.model.Person;
import com.github.axinger.model.User;
import com.google.common.collect.Lists;
import org.junit.jupiter.api.*;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * sorted / reverse / comparator / index。
 * 方法来源于原 {@code StreamTests} 的 sorted 章节。
 */
@SuppressWarnings("all")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class StreamSortTests {

    // ========================================================================
    // 八、sorted 多重排序
    // ========================================================================

    @Test
    @Order(1)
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
    @Order(2)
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

    @Test
    @Order(3)
    @DisplayName("null 安全排序：age 置 null，使用 nullsLast 排序")
    void sortWithNullsLast() {
        List<Person> personedList = StreamTestData.personList();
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
    @Order(4)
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
    @Order(5)
    @DisplayName("自然顺序排序：sorted() 打印")
    void sortNaturalOrder() {
        List list = Arrays.asList(1, 2, 4, 3, -1);
        list.stream().sorted().forEach(System.out::println);
    }

    @Test
    @Order(6)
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
    @Order(7)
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
    @Order(8)
    @DisplayName("parallelStream 倒序排序：sorted(Comparator.reverseOrder())")
    void reverseOrderParallel() {
        final List<Integer> list1 = Lists.newArrayList(1, 3, 2, 4);
        final List<Integer> list2 = list1.parallelStream().sorted(Comparator.reverseOrder()).collect(Collectors.toList());
        System.out.println("倒序 = " + list2);
    }
}
