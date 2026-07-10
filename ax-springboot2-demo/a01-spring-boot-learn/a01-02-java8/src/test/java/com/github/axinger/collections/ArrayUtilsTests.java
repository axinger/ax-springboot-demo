package com.github.axinger.collections;

import com.github.axinger.model.Person;
import com.github.axinger.model.UserInfo;
import com.github.axinger.oop.Student;
import org.apache.commons.lang3.ArrayUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 数组与工具类测试合集（ArrayUtils / Arrays / Collections 工具类）
 */
public class ArrayUtilsTests {

    // ==================== ArrayUtilsTests（原有） ====================

    @Test
    @Order(1)
    @DisplayName("ArrayUtils.indexOf 获取元素索引")
    void arrayIndexOf() {
        char[] arr = {'a', 'b', 'c'};
        int i = ArrayUtils.indexOf(arr, 'b');
        System.out.println("b的索引是：" + i);
    }

    @Test
    @Order(2)
    @DisplayName("ArrayUtils.addAll 数组合并")
    void addAll() {
        int[] arr1 = {1, 2};
        int[] arr2 = {3, 4};
        int[] arr3 = ArrayUtils.addAll(arr1, arr2);
        System.out.println("arr3 = " + Arrays.toString(arr3));
    }

    @Test
    @Order(3)
    @DisplayName("ArrayUtils.reverse 数组反转")
    void reverse() {
        int[] arr = {1, 2, 3};
        ArrayUtils.reverse(arr);
        System.out.println(ArrayUtils.toString(arr));
    }

    @Test
    @Order(4)
    @DisplayName("ArrayUtils.subarray 数组截取（包头不包尾）")
    void subarray() {
        int[] arr1 = {1, 2, 3};
        int[] arr2 = ArrayUtils.subarray(arr1, 0, 2);
        System.out.println(ArrayUtils.toString(arr2));
    }

    @Test
    @Order(5)
    @DisplayName("Arrays.sort 数组排序")
    void arraysSort() {
        int[] arr = {3, 1, 2};
        Arrays.sort(arr);
        System.out.println(Arrays.toString(arr));
    }

    @Test
    @Order(6)
    @DisplayName("Arrays.fill 数组填充")
    void fill() {
        int[] arr = new int[3];
        Arrays.fill(arr, 1);
        System.out.println(Arrays.toString(arr));
    }

    @Test
    @Order(7)
    @DisplayName("Arrays.copyOfRange 数组复制（包头不包尾）")
    void copyOfRange() {
        int[] arr1 = {1, 2, 3};
        int[] arr2 = Arrays.copyOfRange(arr1, 0, 2);
        System.out.println(Arrays.toString(arr2));
    }

    @Test
    @Order(8)
    @DisplayName("Arrays.equals 数组比较")
    void arraysEquals() {
        int[] arr1 = {1, 2, 3};
        int[] arr2 = {1, 2, 4};
        System.out.println(Arrays.equals(arr1, arr2));
    }

    @Test
    @Order(9)
    @DisplayName("Collections.binarySearch 二分查找，负数表示未找到")
    void binarySearch() {
        List<Integer> sortedNumbers = Arrays.asList(1, 2, 3, 5, 8);
        int index = Collections.binarySearch(sortedNumbers, 3);
        System.out.println("数字3的索引: " + index);
        int notFoundIndex = Collections.binarySearch(sortedNumbers, 4);
        System.out.println("数字4的索引（负数表示未找到）: " + notFoundIndex);
    }

    @Test
    @Order(10)
    @DisplayName("Collections.synchronizedList 线程安全集合包装")
    void synchronizedList() {
        List<String> list = new ArrayList<>();
        List<String> synchronizedList = Collections.synchronizedList(list);
        synchronized (synchronizedList) {
            synchronizedList.add("Hello");
            synchronizedList.add("World");
        }
        System.out.println("synchronizedList = " + synchronizedList);
    }

    @Test
    @Order(11)
    @DisplayName("Collections.emptyList / singletonList / unmodifiableList 不可变集合")
    void unmodifiableCollections() {
        List<String> emptyList = Collections.emptyList();
        System.out.println("不可变空列表: " + emptyList);

        List<String> singletonList = Collections.singletonList("Only One");
        System.out.println("不可变单元素列表: " + singletonList);

        List<String> mutableList = new ArrayList<>(Arrays.asList("a", "b", "c"));
        List<String> unmodifiableList = Collections.unmodifiableList(mutableList);
        System.out.println("不可变列表: " + unmodifiableList);
    }

    @Test
    @Order(12)
    @DisplayName("Collections.frequency 统计某元素出现次数")
    void frequency() {
        List<String> list = Arrays.asList("1", "2", "3", "1", "1", "2");
        int count = Collections.frequency(list, "1");
        System.out.println(count);
    }

    @Test
    @Order(13)
    @DisplayName("Stream groupingBy 实现频率统计（等价于 frequency）")
    void frequencyMap() {
        List<String> list = Arrays.asList("1", "2", "3", "1", "1", "2");
        Map<String, Long> frequencyMap = list.stream().collect(Collectors.groupingBy(s -> s, Collectors.counting()));
        for (Map.Entry<String, Long> entry : frequencyMap.entrySet()) {
            System.out.println("元素" + entry.getKey() + "出现次数：" + entry.getValue());
        }
    }

    @Test
    @Order(14)
    @DisplayName("commons ArrayUtils / Arrays / Collections 工具类混合测试小结")
    void utilsSummary() {
        // 占位：与 test14 同位置，仅打印工具类聚合引用
        System.out.println("ArrayUtils = " + ArrayUtils.class);
        System.out.println("Arrays = " + Arrays.class);
        System.out.println("Collections = " + Collections.class);
    }

    // ==================== ArraysTest ====================

    @Test
    @Order(15)
    @DisplayName("Arrays.toString 一维数组转字符串")
    void arrayToString() {
        int[] array = new int[]{1, 2, 3};
        System.out.println("array = " + array);
        System.out.println("Arrays.toString(array) = " + Arrays.toString(array));
    }

    @Test
    @Order(16)
    @DisplayName("Arrays.deepToString 多维数组转字符串")
    void deepToString() {
        int[][] deepArray = new int[][]{{1, 3}, {2, 4}};
        System.out.println(Arrays.toString(deepArray));
        System.out.println(Arrays.deepToString(deepArray));
    }

    @Test
    @Order(17)
    @DisplayName("匿名 DoubleBrace 初始化 List<Person>")
    void anonymousListInit() {
        List<Person> list = new ArrayList<>() {
            {
                add(Person.builder().id(1).build());
            }
        };

        Person p2 = Person.builder().id(2).build();
        list.add(p2);
        System.out.println("list = " + list);
    }

    @Test
    @Order(18)
    @DisplayName("泛型通配符边界：extends 上界 / super 下界")
    void genericsBounds() {
        List<? extends Person> list1 = null;
        List<? super Person> list2 = null;

        List<Student> list3 = null;
        List<Person> list4 = null;
        List<Object> list5 = null;
        list1 = list3;
        list1 = list4;

        list2 = list4;
        list2 = list5;

        System.out.println("泛型通配符边界测试通过");
    }

    @Test
    @Order(19)
    @DisplayName("Arrays.asList 返回不可变列表，add 抛 UnsupportedOperationException")
    void asListImmutable() {
        List<Integer> list = Arrays.asList(1, 2, 3);
        try {
            list.add(4);
        } catch (UnsupportedOperationException e) {
            System.out.println("Arrays.asList 返回的 list 不可变：add 抛 UnsupportedOperationException");
        }
        System.out.println("list = " + list);
    }

    @Test
    @Order(20)
    @DisplayName("Arrays.parallelPrefix 一维数组前缀和")
    void parallelPrefixSum() {
        int[] numbers = {1, 2, 3, 4, 5};
        Arrays.parallelPrefix(numbers, (left, right) -> left + right);
        System.out.println(Arrays.toString(numbers));
    }

    @Test
    @Order(21)
    @DisplayName("Arrays.parallelPrefix 一维数组前缀积")
    void parallelPrefixProduct() {
        int[] numbers = {1, 2, 3, 4, 5};
        Arrays.parallelPrefix(numbers, (a, b) -> a * b);
        System.out.println(Arrays.toString(numbers));
    }

    @Test
    @Order(22)
    @DisplayName("Arrays.parallelPrefix 字符串数组拼接前缀")
    void parallelPrefixString() {
        String[] strings = {"a", "b", "c", "d"};
        Arrays.parallelPrefix(strings, (s1, s2) -> s1 + s2);
        System.out.println(Arrays.toString(strings));
    }

    @Test
    @Order(23)
    @DisplayName("Arrays.parallelPrefix 指定范围前缀和（fromIndex 含，toIndex 不含）")
    void parallelPrefixRange() {
        int[] numbers = {1, 2, 3, 4, 5, 6, 7, 8};
        Arrays.parallelPrefix(numbers, 2, 6, (a, b) -> a + b);
        System.out.println(Arrays.toString(numbers));
    }

    // ==================== Collections工具类 ====================

    @Test
    @Order(24)
    @DisplayName("Collections sort / reverse / shuffle / swap / rotate")
    void sortShuffleSwapRotate() {
        List<Integer> list = Arrays.asList(1, 2, 3, 4);

        Collections.sort(list);
        System.out.println("自然排序 = " + list);

        Collections.sort(list, Comparator.reverseOrder());
        System.out.println("用自定义Comparator排序 = " + list);

        list.sort(Comparator.reverseOrder());
        System.out.println("用自定义Comparator排序 = " + list);

        Collections.reverse(list);
        System.out.println("反转List中元素的顺序 = " + list);

        Collections.shuffle(list);
        System.out.println("随机打乱List中元素的顺序 = " + list);

        Collections.swap(list, 0, 2);
        System.out.println("交换List中两个位置的元素 = " + list);

        Collections.rotate(list, 2);
        System.out.println("旋转List中的元素 = " + list);
    }

    @Test
    @Order(25)
    @DisplayName("Collections binarySearch / max / min / frequency / disjoint")
    void binarySearchAndExtremes() {
        List<String> list = Arrays.asList("A", "B", "C", "D");
        List<String> list2 = Arrays.asList("A", "B");

        int index = Collections.binarySearch(list, "C");
        System.out.println("二分查找= " + index);

        int index2 = Collections.binarySearch(list, "C", Comparator.reverseOrder());
        System.out.println("使用自定义Comparator的二分查找= " + index2);

        Object max = Collections.max(list);
        System.out.println("返回集合中的最大值（自然顺序）= " + max);

        Object max2 = Collections.max(list, Comparator.reverseOrder());
        System.out.println("使用自定义Comparator返回最大值= " + max2);

        Object min = Collections.min(list);
        System.out.println("返回集合中的最小值（自然顺序）= " + min);

        Object min2 = Collections.min(list, Comparator.nullsFirst(Comparator.reverseOrder()));
        System.out.println("使用自定义Comparator返回最小值= " + min2);

        int freq = Collections.frequency(list, "C");
        System.out.println("返回指定对象在集合中出现的次数= " + freq);

        boolean disjoint = Collections.disjoint(list, list2);
        System.out.println("检查两个集合是否有交集（至少一个共同元素）= " + disjoint);
    }

    @Test
    @Order(26)
    @DisplayName("Collections empty / singleton / unmodifiable / synchronized 系列")
    void emptySingletonUnmodifiableSync() {
        System.out.println("emptyList = " + Collections.emptyList());
        System.out.println("singletonList = " + Collections.singletonList("A"));
        List<String> mutable = new ArrayList<>(Arrays.asList("a", "b"));
        System.out.println("unmodifiableList = " + Collections.unmodifiableList(mutable));
        System.out.println("synchronizedList = " + Collections.synchronizedList(mutable));
    }

    @Test
    @Order(27)
    @DisplayName("Collections fill / replaceAll / copy / nCopies / addAll")
    void fillAndCopy() {
        List<String> list = Arrays.asList("A", "B", "C", "D");

        Collections.fill(list, "F");
        System.out.println("用指定对象替换List中的所有元素= " + list);

        Collections.replaceAll(list, "B", "C");
        System.out.println("用新值替换List中所有的旧值= " + list);

        List<String> list2 = new ArrayList<>(10);
        Collections.copy(list, list2);
        System.out.println("list2 = " + list2);

        List<String> nCopies = Collections.nCopies(3, "G");
        System.out.println("返回包含n个指定对象的不可变列表= " + nCopies);

        List<String> list3 = new ArrayList<>(10);
        Collections.addAll(list3, "A", "B");
        System.out.println("list3 = " + list3);
    }

    @Test
    @Order(28)
    @DisplayName("Collections.singletonMap 构建不可变单值 Map（替换原 Collections工具类.test5）")
    void singletonMap() {
        UserInfo userInfo = new UserInfo();
        userInfo.setUid(1L);
        userInfo.setUid2(2L);
        userInfo.setGender(1);
        Map<String, Object> context = Collections.singletonMap("user", userInfo);
        System.out.println("context = " + context);
    }
}
