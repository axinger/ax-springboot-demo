package com.github.axinger.stream;

import com.github.axinger.model.FlowBean;
import com.github.axinger.model.Person;
import com.google.common.collect.Lists;
import org.junit.jupiter.api.*;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * reduce / max / joining / teeing / counting / summarizing / toMap / merge / limit / skip。
 * 方法来源于原 {@code StreamTests} 的 joining、max、reduce、reducing、统计、skip+limit 章节。
 */
@SuppressWarnings("all")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class StreamReductionTests {

    // ========================================================================
    // 八、joining / max / reduce / reducing / 统计
    // ========================================================================

    @Test
    @Order(1)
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
    @Order(2)
    @DisplayName("按字符串长度求最长元素：max(Comparator.comparing(String::length))")
    void maxByStringLength() {
        List<String> list = Arrays.asList("adnm", "admmt", "pot", "xbangd", "weoujgsd");
        Optional<String> max = list.stream().max(Comparator.comparing(String::length));
        System.out.println("最长的字符串：" + max.get());
    }

    @Test
    @Order(3)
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
    @Order(4)
    @DisplayName("Person 按年龄求最大年龄员工及其姓名：max(Comparator.comparingInt)")
    void maxPersonByAge() {
        final Optional<Person> optionalPerson = Person.personList.stream().max(Comparator.comparingInt(Person::getAge));
        System.out.println("员工年龄最大值员工：" + optionalPerson.get());

        final Optional<String> optional = Person.personList.stream().max(Comparator.comparingInt(Person::getAge)).map(Person::getName);
        System.out.println("员工年龄最大值的姓名 = " + optional.orElse(null));
    }

    @Test
    @Order(5)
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
    @Order(6)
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
    @Order(7)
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
    @Order(8)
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
    @Order(9)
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
    @Order(10)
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
    @Order(11)
    @DisplayName("collectingAndThen 统计总数：counting 等价于 count")
    void countingCollector() {
        Stream<String> stream = Stream.of("1", "2", "3", "4");
        Long result = stream.collect(Collectors.counting());
        System.out.println(result);
        System.out.println(Arrays.asList("1", "2", "3", "4").stream().count());
    }

    @Test
    @Order(12)
    @DisplayName("collectingAndThen 将结果转为不可变列表：unmodifiableList")
    void collectingAndThenUnmodifiable() {
        Stream<String> stream = Stream.of("d", "a", "c", "d");
        List<String> list = stream.collect(Collectors.collectingAndThen(Collectors.toList(), Collections::<String>unmodifiableList));
        System.out.println(list);
    }

    @Test
    @Order(13)
    @DisplayName("toMap 合并重复 key：按 id 去重冲突保留首个，value 取 Person 本身")
    void toMapMergeById() {
        Map<Integer, Person> map = Person.personList.stream()
                .collect(Collectors.toMap(Person::getId,
                        Function.identity(),
                        (k1, k2) -> k1));
        System.out.println("toMap = " + map);
    }

    @Test
    @Order(14)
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
    @Order(15)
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
    @Order(16)
    @DisplayName("Optional 判空后遍历空 list：orElse + stream")
    void optionalNullStream() {
        List listNull = null;
        Optional.ofNullable(listNull).orElse(new ArrayList<>()).stream()
                .forEach(val -> System.out.println("Optional 和 Stream val = " + val));
    }

    @Test
    @Order(17)
    @DisplayName("limit 超出长度不报错，只返回实际元素")
    void limitWithinSize() {
        final List<Integer> list = Lists.newArrayList(1, 2, 3);
        list.stream().limit(3).forEach(System.out::println);
    }

    @Test
    @Order(18)
    @DisplayName("limit 在空列表上的行为：forEach / collect 均为空")
    void limitOnEmptyList() {
        final List<Integer> list = Lists.newArrayList();
        list.stream().limit(1).forEach(val -> System.out.println("val = " + val));
        final List<Integer> collect = list.stream().limit(1).collect(Collectors.toList());
        System.out.println("collect = " + collect);
    }

    @Test
    @Order(19)
    @DisplayName("skip + limit 组合：跳过前 2 个再取 1 个")
    void skipAndLimit() {
        final List<Integer> list = Lists.newArrayList(1, 2);
        List<Integer> list1 = list.stream().skip(2).limit(1).toList();
        System.out.println("list1 = " + list1);
    }

    @Test
    @Order(20)
    @DisplayName("skip + limit 截取子序列：跳过 1 个取 3 个")
    void skipLimitRange() {
        List<Integer> list = Arrays.asList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
        List<Integer> list1 = list.stream()
                .skip(1)
                .limit(3)
                .toList();
        System.out.println("list1 = " + list1);
    }
}
