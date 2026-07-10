package com.github.axinger.misc;

import com.github.axinger.model.Person;
import com.github.axinger.oop.Dog;
import lombok.SneakyThrows;
import me.tongfei.progressbar.ProgressBar;
import org.apache.commons.lang3.StringUtils;
import org.assertj.core.util.Arrays;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * 杂项合并测试。
 * 合并来源：工具类Test / 递归Tests / 队列Tests / 进度条Test / ObjectTest / OtherClassTest
 */
@SuppressWarnings("all")
public class MiscTests {

    // ===== 工具类Test 部分 =====

    @Test
    @Order(1)
    @DisplayName("Objects.requireNonNull/nonNull 空值检查（工具类#test）")
    void objectsNullChecks() {
        String str = "abc";
        String str1 = Objects.requireNonNull(str);
        System.out.println("str1 = " + str1);

        str = null;

        /// 默认值
        String jim = Objects.requireNonNullElse(str, "jim");
        System.out.println("jim = " + jim);
        ///  null 抛异常
        try {
            String str2 = Objects.requireNonNull(str, "不能为空");
            System.out.println("str2 = " + str2);
        } catch (NullPointerException e) {
            System.out.println("NullPointerException：不能为空");
        }
    }

    @Test
    @Order(2)
    @DisplayName("Objects.nonNull/isNull 判空（工具类#test2）")
    void objectsNullJudge() {
        String str = null;

        /// 默认值
        boolean b = Objects.nonNull(str);
        System.out.println("b = " + b);
        boolean b1 = Objects.isNull(str);
        System.out.println("b1 = " + b1);
    }

    @Test
    @Order(3)
    @DisplayName("Apache StringUtils 判空系列（工具类#test3）")
    void apacheStringUtilsChecks() {
        String str = null;
        boolean empty = StringUtils.isEmpty(str);
        boolean noneEmpty = StringUtils.isNoneEmpty(str);
        boolean notBlank = StringUtils.isNotBlank(str);
        boolean notEmpty = StringUtils.isNotEmpty(str);
        boolean alpha = StringUtils.isAlpha(str);
        boolean noneBlank = StringUtils.isNoneBlank(str);
        System.out.println("empty = " + empty);
        System.out.println("notEmpty = " + notEmpty);
        System.out.println("notBlank = " + notBlank);
        System.out.println("alpha = " + alpha);
        System.out.println("noneBlank = " + noneBlank);
        System.out.println("noneEmpty = " + noneEmpty);

        boolean anyEmpty = StringUtils.isAnyEmpty(str, "a", "b", "c");
        System.out.println("anyEmpty = " + anyEmpty);
        boolean noneEmpty1 = StringUtils.isNoneEmpty(str, "a", "b", "c");
        System.out.println("noneEmpty1 = " + noneEmpty1);

        boolean allEmpty = StringUtils.isAllEmpty(str, "a", "b", "c");
        System.out.println("allEmpty = " + allEmpty);


        boolean nullOrEmpty = Arrays.isNullOrEmpty(new String[]{"a", "b", "c"});
        System.out.println("nullOrEmpty = " + nullOrEmpty);


        // 定义一些要检查的对象
        String obj1 = "Hello";
        String obj2 = null;
        String obj3 = "World";

        // 将对象放入数组中
        Object[] objects = {obj1, obj2, obj3};

        // 检查是否存在任何对象为 null
        boolean anyNull = Arrays.asList(objects).stream().anyMatch(Objects::isNull);

        ///
        boolean isNullOrEmpty = Arrays.isNullOrEmpty(new String[]{"1", "2", null});
        System.out.println("isNullOrEmpty = " + isNullOrEmpty);
    }

    // ===== 递归Tests 部分 =====

    @Test
    @Order(4)
    @DisplayName("递归深拷贝 Map 与 List（递归#test）")
    void recursiveDeepClone() {
        Map<String, Object> map = new HashMap<>();
        map.put("1", "1");

        List<Map<String, Object>> list1 = new ArrayList<>();
        list1.add(getMap("list1-1", "aa"));
        list1.add(getMap("list1-2", "bb"));
        map.put("list1", list1);
        System.out.println("map = " + map);

        Map<String, Object> map2 = new HashMap<>();
        map.forEach((k, v) -> map2.put(k, getObject(v)));
        System.out.println("map2 = " + map2);
    }

    Map<String, Object> getMap(String key, Object value) {
        Map<String, Object> map = new HashMap<>();
        map.put(key, value);
        map.put(key + "a", value);
        return map;
    }

    Object getObject(Object obj) {
        if (obj instanceof String) {
            return obj + "c";
        }

        if (obj instanceof List<?> list) {
            // 同理修复 List 的原始类型警告
            List<Object> list2 = new ArrayList<>();
            list.forEach(k -> list2.add(getObject(k)));
            return list2;
        }

        if (obj instanceof Map<?, ?> map) {
            // 修复 Map 的原始类型警告
            Map<Object, Object> map1 = new HashMap<>();
            map.forEach((k, v) -> map1.put(k, getObject(v)));
            return map1;
        }

        return obj;
    }

    // ===== 队列Tests 部分 =====

    @Test
    @Order(5)
    @DisplayName("Queue add/offer/remove 操作（队列#test）")
    void queueAddOfferRemove() throws InterruptedException {
        //移除并返回队头元素
        Queue<Integer> queue = new LinkedList<>();
        boolean add = queue.add(1);
        queue.add(2);

        // add(E e): 将指定的元素插入到队列中。如果插入失败（例如队列已满），则抛出 IllegalStateException 异常。
        // offer(E e): 将指定的元素插入到队列中。如果插入失败，则返回 false，不会抛出异常。
        boolean offer = queue.offer(3);

        TimeUnit.SECONDS.sleep(1);

        // remove(): 移除并返回队列头部的元素。如果队列为空，则抛出 NoSuchElementException 异常。
        // poll(): 移除并返回队列头部的元素。如果队列为空，则返回 null，不会抛出异常。
        System.out.println("remove1 = " + queue.remove());
        System.out.println("queue1 = " + queue);

        TimeUnit.SECONDS.sleep(1);
        System.out.println("remove2 = " + queue.remove());
        System.out.println("queue2 = " + queue);
    }

    @Test
    @Order(6)
    @DisplayName("Queue peek 查看队头不移除（队列#test2）")
    void queuePeek() {
        // 查看队列头部元素，但不移除
        Queue<Integer> queue = new LinkedList<>();
        queue.add(1);
        queue.add(2);
        int peek = queue.peek();
        System.out.println("peek = " + peek);
        System.out.println("queue = " + queue);
    }

    @Test
    @Order(7)
    @DisplayName("Queue isEmpty 判空（队列#test3）")
    void queueIsEmpty() {
        //队列判空
        Queue<Integer> queue = new LinkedList<>();
        boolean isEmpty = queue.isEmpty();
        System.out.println("isEmpty = " + isEmpty);
    }

    @Test
    @Order(8)
    @DisplayName("PriorityQueue 自然顺序出队（队列#test4）")
    void priorityQueueNaturalOrder() {
        /// 根据元素的自然顺序或指定的比较器顺序对元素进行排序。
        PriorityQueue<Integer> pq = new PriorityQueue<>();
        pq.offer(3);
        pq.offer(1);
        pq.offer(2);
        System.out.println("pq = " + pq);

        System.out.println("优先级队列内容: " + pq);
        while (!pq.isEmpty()) {
            System.out.println(pq.poll());
        }
    }

    @SneakyThrows
    @Test
    @Order(9)
    @DisplayName("PriorityBlockingQueue 无界优先级阻塞队列（队列#test4_1）")
    void priorityBlockingQueue() {
        // 创建优先级阻塞队列
        PriorityBlockingQueue<Integer> queue = new PriorityBlockingQueue<>();

        // 添加元素 - 不会阻塞，因为队列无界
        queue.put(5);
        queue.put(1);
        queue.put(3);

        System.out.println("优先级队列内容: " + queue);
        while (!queue.isEmpty()) {
            System.out.println(queue.poll());
        }
    }

    @Test
    @Order(10)
    @DisplayName("PriorityBlockingQueue 按字符串长度降序（队列#test4_2）")
    void priorityBlockingQueueByLength() {
        // 使用自定义比较器
        PriorityBlockingQueue<String> queue = new PriorityBlockingQueue<>(
                11, // 初始容量
                (a, b) -> b.length() - a.length() // 按字符串长度降序
        );

        queue.put("c");
        queue.put("aaa");
        queue.put("bb");

        System.out.println("优先级队列内容: " + queue);
        while (!queue.isEmpty()) {
            System.out.println(queue.poll());
        }
    }

    @Test
    @Order(11)
    @DisplayName("PriorityBlockingQueue 按 Person 年龄逆序（队列#test4_3）")
    void priorityBlockingQueueByPersonAge() {
        // 使用自定义比较器
        PriorityBlockingQueue<Person> queue = new PriorityBlockingQueue<>(
                11, // 初始容量
                Comparator.comparingInt(Person::getAge).reversed() //逆序
        );

        queue.put(Person.builder().name("张三").age(10).build());
        queue.put(Person.builder().name("李四").age(11).build());
        queue.put(Person.builder().name("王五").age(10).build());

        System.out.println("优先级队列内容: " + queue);
        while (!queue.isEmpty()) {
            System.out.println(queue.poll());
        }
    }

    @Test
    @Order(12)
    @DisplayName("Deque 双端队列 addFirst/addLast（队列#test5）")
    void dequeDoubleEnded() {
        /// 支持从两端操作的队列，例如 ArrayDeque。
        Deque<Integer> deque = new ArrayDeque<>();
        deque.addFirst(1);
        deque.addLast(2);

        System.out.println("双端队列内容: " + deque);
    }

    // ===== 进度条Test 部分 =====

    @Test
    @Order(13)
    @DisplayName("控制台彩色进度条（进度条#showColoredProgressBar）")
    void progressBarColored() {
        int total = 100;
        for (int i = 0; i <= total; i++) {
            printColoredProgressBar(i, total);
            try {
                Thread.sleep(50); // 模拟处理时间
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    private void printColoredProgressBar(int current, int total) {
        int width = 50; // 进度条宽度
        float percent = (float) current / total;
        int progress = (int) (width * percent);

        // ANSI颜色代码
        String green = "[32m";
        String yellow = "[33m";
        String reset = "[0m";

        StringBuilder sb = new StringBuilder("\r[");
        for (int i = 0; i < width; i++) {
            if (i < progress) {
                sb.append(green).append("█");
            } else if (i == progress) {
                sb.append(yellow).append("▶");
            } else {
                sb.append(reset).append(" ");
            }
        }
        sb.append(reset).append("] ");
        sb.append(String.format("%.1f", percent * 100)).append("% ");
        sb.append(current).append("/").append(total);

        System.out.print(sb.toString());

        if (current == total) {
            System.out.println();
        }
    }

    @SneakyThrows
    @Test
    @Order(14)
    @DisplayName("ProgressBar 库实现进度条（进度条#showProgressWithLibrary）")
    void progressBarWithLibrary() {
        CompletableFuture.runAsync(() -> {
            try (ProgressBar pb = new ProgressBar("处理进度:", 100)) {
                for (int i = 0; i < 102; i++) {
                    pb.step();
                    Thread.sleep(50); // 模拟处理时间
                }
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        });

        System.out.println("==================");

        TimeUnit.SECONDS.sleep(10);
    }

    // ===== ObjectTest 部分 =====

    @Test
    @Order(15)
    @DisplayName("空字符串对象（ObjectTest#test4）")
    void emptyStringObject() {
        String str = "";
    }

    /// java是值引用
    @Test
    @Order(16)
    @DisplayName("Java 值传递：对象/String/Map 引用（ObjectTest#test5）")
    void passByValueObjectStringMap() {
        Person person = new Person();
        person.setName("jim");
        person.setAge(10);
        System.out.println("person = " + person);

        String name = "jim";
        System.out.println("name = " + name);
        test6(person);
        test7(name);
        test8(person);
        System.out.println("==============================================");
        System.out.println("person2 = " + person);
        System.out.println("name = " + name);
    }

    // 可以修改原对象的值
    void test6(Person person) {
        person.setName("tom");
    }

    // 无法修改原String的值
    void test7(String name) {
        name = "tom";
        System.out.println("test7 name = " + name);
    }

    void test8(Person person) {
        String name = person.getName();
        name = "lili"; //不能修改

        Object tip = person.getParams().get("tip");
        tip = "456"; //不能修改

        Dog dog = (Dog) person.getParams().get("dog");
        dog.setName("lucy"); //可以修改
    }

    @Test
    @Order(17)
    @DisplayName("Java 值传递：嵌套 Map 与 Dog（ObjectTest#test51）")
    void passByValueNestedMapAndDog() {
        Person person = new Person();
        person.setName("jim");
        person.setAge(10);

        Map<String, Object> params = new HashMap<>();
        params.put("tip", "123");

        Dog dog = new Dog();
        dog.setName("golf");
        params.put("dog", dog);
        person.setParams(params);
        System.out.println("person = " + person);

        test8(person);
        System.out.println("==============================================");
        System.out.println("person2 = " + person);
    }

    @Test
    @Order(18)
    @DisplayName("Map 迭代中安全删除元素（ObjectTest#test52）")
    void mapSafeRemoval() {
        Map<String, Object> params = new HashMap<>();
        params.put("1", "A");
        params.put("2", "B");

        /// 能删除
        params.keySet().removeIf(key -> key != "1");                  //删除符合条件的Entry

        System.out.println("params = " + params);
    }

    // ===== OtherClassTest 部分 =====

    @Test
    @Order(19)
    @DisplayName("System.getProperty 读取系统属性（OtherClassTest#test1）")
    void systemGetProperty() {
        System.out.println(System.getProperty("user.home"));
        System.out.println(System.getProperty("java.home"));
    }
}
