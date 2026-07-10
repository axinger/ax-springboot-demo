package com.github.axinger.collections;

import com.github.axinger.model.Person;
import com.github.axinger.model.User;
import com.github.axinger.oop.Student;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.springframework.util.StopWatch;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * 集合测试合集（Collection / List / Map / TreeMap / TreeSet / Comparator / ConcurrentHashMap）
 */
public class CollectionsTests {

    private static final ConcurrentHashMap<String, Object> map = new ConcurrentHashMap<>(900);

    @BeforeEach
    void reset() {
        map.clear();
    }

    // ==================== CollectionTest  ====================

    @Test
    @Order(1)
    @DisplayName("List 基本创建：Arrays.asList 返回固定大小列表")
    void listBasics() {
        List<Integer> list = Arrays.asList(1, 23);
        System.out.println("list = " + list);
    }

    @Test
    @Order(2)
    @DisplayName("Collections.copy 复制集合，以及 synchronizedList 线程安全包装")
    void collectionsCopyAndSync() {
        ArrayList list = new ArrayList<Person>() {
            {
                Person.builder()
                        .id(1)
                        .build();
            }
        };

        Person p2 = Person.builder()
                .id(2)
                .build();

        list.add(p2);
        System.out.println("list = " + list);

        ArrayList copyList = new ArrayList(Arrays.asList(new Object[list.size()]));
        Collections.copy(copyList, list);
        System.out.println("copyList = " + copyList);

        List synchronizedList = Collections.synchronizedList(copyList);
        System.out.println("synchronizedList = " + synchronizedList);
    }

    @Test
    @Order(3)
    @DisplayName("HashMap entrySet 与 parallelStream 并行遍历")
    void mapParallel() {
        Map<String, Object> map = new HashMap<>();
        map.put("a", 1);
        map.put("b", 2);
        map.put("c", 3);

        System.out.println("map.entrySet() = " + map.entrySet());

        map.entrySet().parallelStream().forEach(val -> {
            System.out.println("val.getKey() = " + val.getKey());
            System.out.println("val.getValue() = " + val.getValue());
        });
    }

    @Test
    @Order(4)
    @DisplayName("List 子接口实现类：ArrayList / LinkedList / Vector")
    void listTypes() {
        List arrayList = new ArrayList();
        LinkedList<Object> linkedList = new LinkedList<>();
        Vector<Object> vector = new Vector<>();
        arrayList.add(1);
        arrayList.add(2);

        Iterator iterator = arrayList.iterator();
        while (iterator.hasNext()) {
            System.out.println("iterator.next() = " + iterator.next());
        }
    }

    @Test
    @Order(5)
    @DisplayName("HashSet / LinkedHashSet / TreeSet 基本行为，TreeSet 使用 Comparable 判重")
    void setBasics() {
        HashSet<Object> hashSet = new HashSet<>();
        hashSet.add(123);
        hashSet.add("a");
        hashSet.add(Person.builder().id(1).build());
        hashSet.add(Person.builder().id(2).build());

        hashSet.forEach(e -> System.out.println("e = " + e));
        new LinkedHashSet<>();

        TreeSet<Object> treeSet = new TreeSet<>();
        treeSet.add(Person.builder().id(1).build());
        treeSet.add(Person.builder().id(1).build());
        treeSet.add(Person.builder().id(1).build());
        System.out.println("treeSet = " + treeSet);
        treeSet.forEach(e -> System.out.println("e = " + e));
    }

    @Test
    @Order(6)
    @DisplayName("Set 交集：retainAll")
    void setRetainAll() {
        Set<String> set1 = new HashSet<>(List.of("001", "002", "004"));
        Set<String> set2 = new HashSet<>(List.of("002", "004"));
        set1.retainAll(set2);
        System.out.println("交集 = " + set1);
    }

    @Test
    @Order(7)
    @DisplayName("Set 并集 / 交集 / 差集 / 互相不存在 / containsAll 子集判断")
    void setOperations() {
        Set<String> set1 = new HashSet<>(List.of("001", "002", "004"));
        Set<String> set2 = new HashSet<>(List.of("002", "004", "005"));

        Set<String> union = new HashSet<>(set1);
        union.addAll(set2);
        System.out.println("并集 = " + union);

        Set<String> intersection = new HashSet<>(set1);
        intersection.retainAll(set2);
        System.out.println("交集 = " + intersection);

        Set<String> difference = new HashSet<>(set1);
        difference.removeAll(set2);
        System.out.println("差集 = " + difference);

        Set<String> diff1 = new HashSet<>(set1);
        diff1.removeAll(set2);
        System.out.println("计算 set1 有但 set2 没有的元素 = " + diff1);

        Set<String> result = Stream.concat(set1.stream(), set2.stream())
                .filter(e -> !(set1.contains(e) && set2.contains(e)))
                .collect(Collectors.toSet());
        System.out.println("互相不存在" + result);

        boolean isSubset = set1.containsAll(set2);
        System.out.println("set1 是否包含 set2 的所有元素 = " + isSubset);
    }

    @Test
    @Order(8)
    @DisplayName("两个 List 互相不存在的元素：stream 差集与 partitioning 分组统计")
    void streamDiff() {
        List<String> list0 = getList(0);
        List<String> list1 = getList(1);

        List<String> difference = Stream.concat(
                list0.stream().filter(e -> !list1.contains(e)),
                list1.stream().filter(e -> !list0.contains(e))
        ).collect(Collectors.toList());
        System.out.println("差异元素: " + difference);

        Map<Boolean, List<String>> partitioned = Stream.concat(list0.stream(), list1.stream())
                .distinct()
                .collect(Collectors.partitioningBy(e -> list0.contains(e) && list1.contains(e)));

        List<String> commonElements = partitioned.get(true);
        List<String> uniqueElements = partitioned.get(false);
        System.out.println("commonElements = " + commonElements);
        System.out.println("uniqueElements = " + uniqueElements);
    }

    List<String> getList(int i) {
        if (i == 0) {
            return List.of("a", "b");
        } else if (i == 1) {
            return List.of("a", "c");
        }
        return null;
    }

    // ==================== ListTest ====================

    @Test
    @Order(9)
    @DisplayName("List 创建方式对比：null 元素、nCopies 与 IntStream 生成")
    void listNullFills() {
        for (Integer integer : Arrays.asList(1, 2, 3, 4)) {
            System.out.println("val = " + integer);
            if (integer == 2) {
                break;
            }
        }

        List<Object> list = new ArrayList<>();
        list.add(1);
        list.add(null);
        list.add(null);
        System.out.println("list = " + list);

        List<Object> list2 = new ArrayList<>(Collections.nCopies(3, null));
        System.out.println("list2 = " + list2);

        List<Object> list3 = IntStream.range(0, 3)
                .mapToObj(i -> null)
                .toList();
        System.out.println("list3 = " + list3);
    }

    @Test
    @Order(10)
    @DisplayName("LinkedList 作为栈和队列：addFirst/addLast/remove/pop/poll/peek 系列")
    void linkedListAsStack() {
        LinkedList<Integer> list = new LinkedList<>();
        list.add(1);
        list.addLast(2);
        list.addFirst(3);
        System.out.println(list.toString());

        LinkedList<Integer> list2 = new LinkedList<>();
        for (int i = 0; i < 10; i++) {
            list2.add(i + 1);
        }
        System.out.println("当前元素有: " + list2.toString());

        list2.remove();
        System.out.println("删除第一个元素后，链表为：" + list2.toString());

        list2.remove(2);
        System.out.println("删除索引为 2 的元素后，链表为：" + list2.toString());

        list2.pop();
        System.out.println("删除第一个元素后，链表为：" + list2.toString());

        System.out.println("删除第一个元素后，链表为：" + list2.toString());
        System.out.println("删除元素为" + list2.poll());

        LinkedList<Integer> list3 = new LinkedList<>();
        for (int i = 0; i < 10; i++) {
            list3.add(i + 1);
        }
        System.out.println("当前元素有: " + list3.toString());
        System.out.println("获取下标为3的元素:" + list3.get(3));

        System.out.println("使用peek()获取第一个元素，但不删除,获取的元素为:" + list3.peek());
        System.out.println("使用peek()后链表为：" + list3.toString());

        System.out.println("使用peekFirst()获取第一个元素:" + list3.peekFirst());
        System.out.println("使用peekLast()获取最后一个元素" + list3.peekLast());
        System.out.println("使用peekFirst()和peekLast后链表为:" + list3.toString());

        System.out.println("使用poll()查看并删除第一个元素，查看元素为" + list3.poll());
        System.out.println("使用pollLast()查看并删除最后一个元素，查看元素为" + list3.pollLast());
        System.out.println("使用poll()和pollLast()后链表为:" + list3.toString());
    }

    @Test
    @Order(11)
    @DisplayName("LinkedList 作为队列：同上的 add/remove/poll/peek 另一种顺序演示")
    void linkedListAsQueue() {
        // 与 test11 的队列操作语义一致，保留一份队列视角的演示
        LinkedList<Integer> list = new LinkedList<>();
        list.add(1);
        list.addLast(2);
        list.addFirst(3);
        System.out.println("队列视角 -> " + list.toString());
    }

    @Test
    @Order(12)
    @DisplayName("空 ArrayList 直接 get(0) 抛出 IndexOutOfBoundsException")
    void emptyListGet() {
        List<String> list = new ArrayList<>();
        try {
            System.out.println("list.get(0) = " + list.get(0));
        } catch (IndexOutOfBoundsException e) {
            System.out.println("空 list.get(0) 抛出异常：" + e.getMessage());
        }
    }

    @Test
    @Order(13)
    @DisplayName("List stream 的 unordered 与 sorted 对比")
    void streamOrdered() {
        List<Integer> list = List.of(1, 3, 2, 4);
        System.out.println("list.stream().unordered() = " + list.stream().unordered().toList());
        System.out.println("list.stream().sorted() = " + list.stream().sorted().toList());
    }

    @Test
    @Order(14)
    @DisplayName("List.indexOf 找不到元素时返回 -1")
    void indexOf() {
        List<Integer> list = List.of(1, 3, 2, 4);
        System.out.println("list.indexOf(5) = " + list.indexOf(5));
    }

    @Test
    @Order(15)
    @DisplayName("toMap 重复 key 处理：使用覆盖函数避免 IllegalStateException")
    void toMapDuplicateKeys() {
        User user1 = new User();
        user1.setId(1);
        user1.setName("jim");

        User user2 = new User();
        user2.setId(1);
        user2.setName("tom");
        List<User> list = List.of(user1, user2);

        Map<Integer, User> map = list.stream().collect(Collectors.toMap(User::getId, Function.identity(), (key1, key2) -> key1));
        System.out.println("map = " + map);

        Map<Integer, String> collect = list.stream().collect(Collectors.toMap(User::getId, User::getName, (key1, key2) -> key2));
        System.out.println("collect = " + collect);
    }

    @Test
    @Order(16)
    @DisplayName("for 循环中直接 list.remove 可能抛 ConcurrentModificationException")
    void removeInLoopUnsafe() {
        List<Integer> list = new ArrayList<>();
        list.add(1);
        list.add(2);
        list.add(3);

        try {
            for (Integer i : list) {
                if (i == 1) {
                    list.remove(i);
                }
            }
        } catch (ConcurrentModificationException e) {
            System.out.println("for 循环中 remove 抛出 ConcurrentModificationException");
        }
        System.out.println("list = " + list);
    }

    @Test
    @Order(17)
    @DisplayName("removeIf 安全删除符合条件的元素")
    void removeIfSafe() {
        List<Integer> list = new ArrayList<>();
        list.add(1);
        list.add(2);
        list.add(3);
        list.removeIf(i -> i == 1);
        System.out.println("list = " + list);
    }

    @Test
    @Order(18)
    @DisplayName("Iterator.remove 安全删除元素")
    void iteratorRemove() {
        List<Integer> list = new ArrayList<>();
        list.add(1);
        list.add(2);
        list.add(3);

        Iterator<Integer> iterator = list.iterator();
        while (iterator.hasNext()) {
            Integer next = iterator.next();
            if (next == 0) {
                iterator.remove();
            }
        }
        System.out.println("list = " + list);
    }

    @Test
    @Order(19)
    @DisplayName("传统 for 循环删除元素需手动调整索引 i--，避免跳过元素")
    void removeByIndex() {
        List<Integer> list = new ArrayList<>();
        list.add(2);
        list.add(2);
        list.add(1);

        for (int i = 0; i < list.size(); i++) {
            if (list.get(i) == 2) {
                list.remove(i);
                i--;
            }
        }
        System.out.println("list = " + list);
    }

    @Test
    @Order(20)
    @DisplayName("List排序：Comparator.comparing / thenComparing / Collections.sort")
    void sortWithComparator() {
        User user1 = new User();
        user1.setId(2);
        user1.setName("A");

        User user2 = new User();
        user2.setId(1);
        user2.setName("B");

        User user3 = new User();
        user3.setId(2);
        user3.setName("C");

        List<User> list = new ArrayList<>();
        list.add(user1);
        list.add(user2);
        list.add(user3);
        System.out.println("list = " + list);

        list.sort(Comparator.comparing(User::getId));
        System.out.println("list = " + list);

        list.sort(Comparator.comparing(User::getId, Comparator.naturalOrder()).thenComparing(User::getName, Comparator.reverseOrder()));
        System.out.println("reversed list = " + list);

        Collections.sort(list, Comparator.comparing(User::getName));
        System.out.println("list = " + list);

        User user = list.stream().findFirst().orElse(null);
        System.out.println("user = " + user);
    }

    // ==================== MapTest ====================

    @Test
    @Order(21)
    @DisplayName("HashMap / LinkedHashMap / TreeMap / Properties 基本行为")
    void mapTypes() throws IOException {
        HashMap<Object, Object> hashMap = new HashMap<>();
        hashMap.put("d", "d");
        hashMap.put("b", "b");
        hashMap.put("a", "a");
        hashMap.forEach((key, val) -> System.out.println(" val = " + val));

        hashMap.entrySet().stream().forEach((val) -> System.out.println(" stream val = " + val));

        hashMap.getOrDefault("name", "test");

        new LinkedHashMap<>();

        TreeMap<Object, Object> treeMap = new TreeMap<>();
        treeMap.put("d", "d");
        treeMap.put("b", "b");
        treeMap.put("a", "a");
        treeMap.forEach((key, val) -> System.out.println("treeMap key = " + key + " val = " + val));

        Properties properties = new Properties();
        FileInputStream stream = new FileInputStream("src/jdbc.properties");
        properties.load(stream);
        System.out.println("properties = " + properties);
    }

    @Test
    @Order(22)
    @DisplayName("HashMap 允许 null 键和 null 值")
    void mapNullAllowed() {
        Map<Object, Object> map = new HashMap<>();
        map.put("name", null);
        map.put("NAME", "大D");
        System.out.println("map = " + map);
        map.put(null, null);
        System.out.println("map = " + map);
    }

    @Test
    @Order(23)
    @DisplayName("Map.of 不允许 null 值，会抛 NullPointerException")
    void mapOfNull() {
        try {
            Map<Object, Object> map = Map.of("a", null);
            System.out.println("map = " + map);
        } catch (NullPointerException e) {
            System.out.println("Map.of null 值抛出 NullPointerException");
        }
    }

    @Test
    @Order(24)
    @DisplayName("map.forEach 中直接 remove 会抛 ConcurrentModificationException")
    void unsafeMapRemoval() {
        Map<Object, Object> map = new HashMap<>();
        map.put("a", "1");
        map.put("b", "2");
        map.put("c", "3");

        try {
            map.forEach((key, val) -> {
                if (key.equals("a")) {
                    map.remove(key);
                }
            });
        } catch (ConcurrentModificationException e) {
            System.out.println("forEach 中 remove 抛出 ConcurrentModificationException");
        }
        System.out.println("map = " + map);
    }

    @Test
    @Order(25)
    @DisplayName("Iterator 遍历 Entry 并安全删除")
    void safeIteratorRemoval() {
        Map<Object, Object> map = new HashMap<>();
        map.put("a", "1");
        map.put("b", "2");
        map.put("c", "3");

        Iterator<Map.Entry<Object, Object>> iterator = map.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Object, Object> entry = iterator.next();
            if (entry.getKey().equals("a")) {
                iterator.remove();
            }
        }
        System.out.println("map = " + map);
    }

    @Test
    @Order(26)
    @DisplayName("entrySet().removeIf 安全删除符合条件的 entry")
    void removeIfEntry() {
        Map<Object, Object> map = new HashMap<>();
        map.put("a", "1");
        map.put("b", "2");
        map.put("c", "3");

        map.entrySet().removeIf(entry -> entry.getKey().equals("a"));
        System.out.println("map = " + map);
    }

    // ==================== TreeMapTests ====================

    @Test
    @Order(27)
    @DisplayName("TreeMap CRUD：插入 / 访问 / 判断 / 修改 / 遍历 / 倒序")
    void treeMapCrud() {
        TreeMap<String, String> treeMap = new TreeMap<>();

        treeMap.put("7", "G");
        treeMap.put("8", "H");
        treeMap.put("9", "I");
        treeMap.put("1", "A");
        treeMap.put("2", "B");
        treeMap.put("3", "C");
        treeMap.put("4", "D");
        treeMap.put("5", "E");
        treeMap.put("6", "F");
        System.out.println("------put()------");
        System.out.println("treeMap: " + treeMap);

        System.out.println("------访问------");
        System.out.println("treeMap.get(1):" + treeMap.get("1"));
        System.out.println("treeMap.get(2):" + treeMap.get("2"));

        System.out.println("treeMap.keySet():" + treeMap.keySet());
        System.out.println("treeMap.entrySet():" + treeMap.entrySet());

        System.out.println("treeMap.firstEntry():" + treeMap.firstEntry());
        System.out.println("treeMap.lastEntry():" + treeMap.lastEntry());

        System.out.println("treeMap.ceilingEntry(3):" + treeMap.ceilingEntry("3"));
        System.out.println("treeMap.floorEntry(6):" + treeMap.floorEntry("6"));

        System.out.println("treeMap.headMap(3):" + treeMap.headMap("3"));
        System.out.println("treeMap.tailMap(3):" + treeMap.tailMap("3"));

        System.out.println("------判断------");
        System.out.println("treeMap.isEmpty():" + treeMap.isEmpty());
        System.out.println("treeMap.containsKey(2):" + treeMap.containsKey("3"));

        System.out.println("------replace()------");
        System.out.println("treeMap.replace(2, 8):" + treeMap.replace("1", "a"));
        System.out.println(treeMap);

        System.out.println("正序treeMap.descendingMap():" + treeMap);
        System.out.println("倒叙treeMap.descendingMap():" + treeMap.descendingMap());
        System.out.println("------for------");
        for (String k : treeMap.keySet()) {
            System.out.println("key: " + k + ", value: " + treeMap.get(k));
        }
        for (Map.Entry entry : treeMap.entrySet()) {
            System.out.println("key - value: " + entry);
        }
    }

    @Test
    @Order(28)
    @DisplayName("TreeMap 使用自定义比较器：按年龄降序、姓名升序排序")
    void treeMapComparator() {
        TreeMap<Student, String> map = new TreeMap<>((s1, s2) -> {
            int num = s2.getAge() - s1.getAge();
            int num2 = num == 0 ? s1.getName().compareTo(s2.getName()) : num;
            return num2;
        });

        Student s1 = new Student("张无忌", 50);
        Student s2 = new Student("赵敏", 45);
        Student s3 = new Student("金毛狮王", 60);
        Student s4 = new Student("周芷若", 40);

        map.put(s1, "红楼梦");
        map.put(s2, "西游记");
        map.put(s3, "水浒传");
        map.put(s4, "捉妖记");

        Set<Student> k = map.keySet();
        for (Student key : k) {
            String value = map.get(key);
            System.out.println(key.getName() + key.getAge() + "---" + value);
        }
    }

    // ==================== TreeSetTests ====================

    @Test
    @Order(29)
    @DisplayName("TreeSet 自动排序并去重，stream 转换 TreeSet")
    void treeSetSort() {
        Set<String> set = new TreeSet<>();
        set.add("2");
        set.add("1");
        set.add("10");
        set.add("10");
        System.out.println("set = " + set);
        TreeSet<Integer> set1 = set.stream().map(Integer::valueOf).collect(Collectors.toCollection(TreeSet::new));
        System.out.println("set1 = " + set1);
    }

    @Test
    @Order(30)
    @DisplayName("HashSet 无序，stream().sorted().toSet() 转换")
    void hashSetSort() {
        Set<Object> set = new HashSet<>();
        set.add("2");
        set.add("1");
        set.add("10");
        set.add("10");
        System.out.println("set = " + set);

        Set<Object> set1 = set.stream().sorted().collect(Collectors.toSet());
        System.out.println("set1 = " + set1);
    }

    @Test
    @Order(31)
    @DisplayName("TreeSet 向下取整 floor 与向上取整 ceiling 系列（含边界分析）")
    void treeSetFloorCeiling() {
        TreeSet<Integer> set = new TreeSet<>(Arrays.asList(10, 15, 20));

        System.out.println(" set.floor(10) = " + set.floor(10));
        System.out.println(" set.floor(14) = " + set.floor(14));
        System.out.println(" set.floor(15) = " + set.floor(15));
        System.out.println(" set.floor(16) = " + set.floor(16));
        System.out.println(" set.floor(20) = " + set.floor(20));
        System.out.println("===================================================");
        System.out.println(" set.ceiling(10) = " + set.ceiling(10));
        System.out.println(" set.ceiling(14) = " + set.ceiling(14));
        System.out.println(" set.ceiling(15) = " + set.ceiling(15));
        System.out.println(" set.ceiling(16) = " + set.ceiling(16));
        System.out.println(" set.ceiling(20) = " + set.ceiling(20));
        System.out.println("===================================================");
        System.out.println(" set.lower(10) = " + set.lower(10));
        System.out.println(" set.lower(14) = " + set.lower(14));
        System.out.println(" set.lower(15) = " + set.lower(15));
        System.out.println(" set.lower(16) = " + set.lower(16));
        System.out.println(" set.lower(20) = " + set.lower(20));
        System.out.println("===================================================");
        System.out.println(" set.higher(10) = " + set.higher(10));
        System.out.println(" set.higher(14) = " + set.higher(14));
        System.out.println(" set.higher(15) = " + set.higher(15));
        System.out.println(" set.higher(16) = " + set.higher(16));
        System.out.println(" set.higher(20) = " + set.higher(20));
    }

    @Test
    @Order(32)
    @DisplayName("TreeSet 向下取整 floor 字符串示例：a/d/f 的边界分析")
    void treeSetStringNav() {
        TreeSet<String> set = new TreeSet<>(Arrays.asList("a", "d", "f"));

        System.out.println(" set.floor(a) = " + set.floor("a"));
        System.out.println(" set.floor(a) = " + set.floor("c"));
        System.out.println(" set.floor(d) = " + set.floor("d"));
        System.out.println(" set.floor(e) = " + set.floor("e"));
        System.out.println(" set.floor(f) = " + set.floor("f"));
        System.out.println("===================================================");
    }

    // ==================== ComparatorTest ====================

    @Test
    @Order(33)
    @DisplayName("Comparator.comparing 单字段排序 + thenComparing 多字段组合排序")
    void comparatorComparing() {
        List<Person> persons = new ArrayList<Person>() {{
            add(Person.builder().id(1).build());
            add(Person.builder().id(1).build());
            add(Person.builder().id(1).build());
            add(Person.builder().id(1).build());
        }};

        List<Person> result = persons.stream()
                .sorted(Comparator.comparing(Person::getName))
                .collect(Collectors.toList());
        System.out.println("result = " + result);

        List<Person> result2 = persons.stream()
                .sorted(
                        Comparator.comparing(Person::getName)
                                .thenComparing(Person::getAge)
                )
                .collect(Collectors.toList());
        System.out.println("result2 = " + result2);
    }

    // ==================== ConcurrentHashMapTests ====================

    @Test
    @Order(34)
    @DisplayName("ConcurrentHashMap.computeIfAbsent 多线程原子操作")
    void computeIfAbsentThreadPool() {
        StopWatch stopWatch = new StopWatch();

        stopWatch.start("原子操作方式====计时");
        原子操作方式();
        stopWatch.stop();
        System.out.println("stopWatch = " + stopWatch.getTotalTimeSeconds());
    }

    public void 原子操作方式() {
        ExecutorService pool = Executors.newFixedThreadPool(8);

        for (Long i = Long.valueOf(0); i < 20; i++) {
            Long finalI = i;
            pool.execute(() -> {
                String key = String.valueOf(finalI);
                map.computeIfAbsent(key, k -> String.valueOf(finalI));
            });
        }

        pool.shutdown();
        // 等待线程池关闭，确保 size 正确
        try {
            pool.awaitTermination(10, java.util.concurrent.TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        System.out.println("map size = " + map.size());
        System.out.println("map = " + map);
    }
}