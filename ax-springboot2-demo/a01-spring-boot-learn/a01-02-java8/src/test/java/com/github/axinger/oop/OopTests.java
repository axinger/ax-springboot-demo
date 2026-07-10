package com.github.axinger.oop;

import com.alibaba.fastjson2.JSONObject;
import com.github.axinger.lambda.AnimalAction;
import com.github.axinger.lambda.AnimalActionImpl;
import com.github.axinger.lambda.DogActionImpl;
import com.github.axinger.model.City;
import com.github.axinger.model.Person;
import com.github.axinger.model.User;
import com.github.axinger.testinterface.AbstractPersonImpl;
import lombok.Data;
import lombok.SneakyThrows;
import lombok.ToString;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 面向对象（OOP / 继承）合并测试。
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@SuppressWarnings("all")
public class OopTests {

    // ──────────────────────── 嵌套类型（来源：继承Tests） ────────────────────────

    @Retention(RetentionPolicy.RUNTIME)
    @interface InheritedAnimalFlag {
        String value();
    }

    interface InheritedAnimal {

        String CONFIG = "config";

        default String flag() {
            return "A";
        }

        String getFlag();

        default Class<?> show() {
            return this.getClass();
        }
    }

    interface InheritedAnimal3 {
        String DOG_FLAG = "DOG_FLAG";
    }

    @InheritedAnimalFlag(InheritedAnimal3.DOG_FLAG)
    @Data
    class InheritedDog implements InheritedAnimal {

        public static final String CONFIG = "DOG_FLAG";

        private String name;

        @Override
        public String flag() {
            return "B";
        }

        @Override
        public String getFlag() {
            return "B";
        }
    }

    @Data
    @ToString(callSuper = true)
    class InheritedCat {
        private String name;
    }

    void test2Helper(StaticPerson person) {
        person.name3 = "name3.........";
    }

    // ──────────────────────── 测试方法 ────────────────────────

    /** 来源：AbstractPersonTest#test1 —— 抽象类 + 接口实现 */
    @Test
    @Order(1)
    @DisplayName("抽象类与接口实现：AbstractPersonImpl 方法调用")
    public void abstractPersonImpl() {
        AbstractPersonImpl person = new AbstractPersonImpl();

        person.mothod1();
        person.name = "jim";
        System.out.println(" person.name2 = " + person.name2);

        person.mothod5();
        person.mothod6();
    }

    /** 来源：StaticTest#test1 —— static/final 变量区别 */
    @Test
    @Order(2)
    @DisplayName("static 与 final 变量修饰符")
    public void staticVsFinal() {

        // final 变量无法修改
//        Person.name = "";
        System.out.println("Person.name = " + StaticPerson.name);
        // static 变量可以被修改
        StaticPerson.name2 = "jim1";
        System.out.println("Person.name2 = " + StaticPerson.name2);

        // 局部变量,不能再次赋值
        final StaticPerson person = new StaticPerson();
        System.out.println("实例对象访问静态变量 person = " + person.name2);

        person.name2 = "jim2";

        final StaticPerson person1 = new StaticPerson();
        System.out.println("实例对象访问静态变量 person1 = " + person1.name2);

        person1.name3 = "name3";

        test2Helper(person1);
        System.out.println("引用传值 name3 = " + person1.name3);
    }

    /** 来源：StaticTest#test2 —— 标号跳出多重循环 */
    @Test
    @Order(3)
    @DisplayName("标号跳出多重嵌套 for 循环")
    public void labeledBreakNestedLoops() {
        // 在Java中，要想跳出多重循环，可以在外面的循环语句前定义一个标号
        ok:
        for (int i = 0; i < 10; i++) {
            for (int j = 0; j < 10; j++) {
                System.out.println("i=" + i + ",j=" + j);
                if (j == 5) {
                    System.out.println("break ok");
                    break ok;
                }
            }
        }
        System.out.println("跳出多层for");
    }

    /** 来源：AnimalActionTest#test1 —— Dog 泛型有界 */
    @Test
    @Order(4)
    @DisplayName("泛型有界 AnimalAction：Dog 实现")
    public void animalActionWithDog() {
        Dog dog = new Dog();

        AnimalAction<Dog> animalAction = new AnimalActionImpl<>();
        final Dog dog1 = animalAction.show(dog);
        System.out.println("dog1 = " + dog1);

        AnimalAction<Dog> animalAction2 = new DogActionImpl();
        final Dog dog2 = animalAction2.show2();
        System.out.println("dog2 = " + dog2);
    }

    /** 来源：AnimalActionTest#test2 —— Cat 泛型有界 */
    @Test
    @Order(5)
    @DisplayName("泛型有界 AnimalAction：Cat 实现")
    public void animalActionWithCat() {
        Cat cat = new Cat();
        cat.setName("猫");
        AnimalAction<Cat> animalAction = new AnimalActionImpl<Cat>();
        cat = animalAction.show(cat);
        System.out.println("cat = " + cat.getName());

        final Cat cat1 = animalAction.show1(Cat.class);
        System.out.println("cat1 = " + cat1);
        cat1.setName("c1");
        System.out.println("cat1 = " + cat1);

        final Cat cat2 = animalAction.show2();
        System.out.println("cat2 = " + cat2);
    }

    /** 来源：继承Tests#func1/#test2 —— 运行时类型 */
    @Test
    @Order(6)
    @DisplayName("运行时类型：getClass 获取实际子类")
    public void runtimeGetType() {
        InheritedDog dog = new InheritedDog();
        Class<? extends InheritedAnimal> aClass = dog.getClass();
        System.out.println("aClass = " + aClass);
    }

    /** 来源：继承Tests#func2/#test3 —— JSON 多态解析 */
    @Test
    @Order(7)
    @DisplayName("JSON 多态解析：JSONObject.parseObject 到子类")
    public void jsonPolymorphicParse() {
        InheritedAnimal animal = JSONObject.parseObject("""
                {
                "name":"jim"
                }
                """, InheritedDog.class);

        System.out.println("json = " + animal);

        Class<?> show = animal.show();
        System.out.println("show = " + show);
    }

    /** 来源：继承Tests#func3/#test4 —— 泛型有界 + 反射 */
    @Test
    @Order(8)
    @DisplayName("泛型有界反射：<T extends Animal> 注解与字段反射")
    public void genericBoundedReflection() {
        func3(InheritedDog.class);
    }

    @SneakyThrows
    public <T extends InheritedAnimal> Class<?> func3(Class<T> aClass) {

        // 获取 CONFIG
        String config = InheritedAnimal.CONFIG;
        System.out.println("Animal.CONFIG = " + config);

        Field configField = aClass.getField("CONFIG");
        String config2 = (String) configField.get(null); // 静态字段传入null
        System.out.println("子CONFIG = " + config2);

        // 先获取 flag（在创建实例之前）
        InheritedAnimalFlag annotation = aClass.getAnnotation(InheritedAnimalFlag.class);
        if (annotation != null) {
            String flagValue = annotation.value();
            System.out.println("Flag value: " + flagValue);
        } else {
            System.out.println("No flag annotation found");
        }

        T animal = JSONObject.parseObject("""
                {
                "name":"jim"
                }
                """, aClass);

        System.out.println("func3 json = " + animal);
        Class<?> show = animal.show();
        System.out.println("func3 show = " + show);

        return show;
    }

    // ──────────────────────── Optional（来源：OptionalTests） ────────────────────────

    /** 来源：OptionalTests#test —— of(null).isEmpty → NPE */
    @Test
    @Order(9)
    @DisplayName("Optional.of(null).isEmpty 抛异常")
    public void optionalOfNullThrows() {
        String string = null;
        boolean empty = Optional.of(string).isEmpty();
        System.out.println("empty = " + empty);
    }

    /** 来源：OptionalTests#test1 —— filter/ifPresentOrElse/orElseThrow */
    @Test
    @Order(10)
    @DisplayName("Optional filter + ifPresentOrElse + orElseThrow")
    public void optionalFilterIfPresent() {
        String string = "123";
        Optional.ofNullable(string).filter(val -> val.length() > 2).ifPresentOrElse(val -> {
            System.out.println("val = " + val);
        }, () -> {
            System.out.println("长度没有2");
        });

        Optional.ofNullable(string)
                .filter(val -> val.length() > 2)
                .orElseThrow(() -> new RuntimeException("长度没有2"));
    }

    /** 来源：OptionalTests#test2 —— ofNullable(null).isEmpty */
    @Test
    @Order(11)
    @DisplayName("Optional.ofNullable(null).isEmpty 为 true")
    public void optionalOfNullableNullEmpty() {
        String string = null;
        boolean empty = Optional.ofNullable(string).isEmpty();
        System.out.println("empty = " + empty);
    }

    /** 来源：OptionalTests#test_1 —— isEmpty == !isPresent */
    @Test
    @Order(12)
    @DisplayName("Optional isEmpty 与 isPresent 互斥")
    public void optionalIsPresentVsIsEmpty() {
        // isEmpty == !isPresent
        //       String str = "";
        String str = null;
        System.out.println("Optional.ofNullable(str).isEmpty() = " + Optional.ofNullable(str).isEmpty());
        System.out.println("Optional.ofNullable(str).isEmpty() = " + Optional.ofNullable(str).isPresent());

        Optional<String> optional = Optional.ofNullable(str);
        System.out.println(optional.isEmpty());
    }

    /** 来源：OptionalTests#test_add —— orElse 处理 null 运算 */
    @Test
    @Order(13)
    @DisplayName("Optional orElse 处理 null 加法运算")
    public void optionalOrElseNullArithmetic() {

        Long a = null;
        Long b = 1L;

        Long aLong = Optional.ofNullable(a + b).orElse(1L);
        System.out.println("aLong = " + aLong);
    }

    /** 来源：OptionalTests#test_list —— map size filter ifPresent */
    @Test
    @Order(14)
    @DisplayName("Optional map(List::size) + filter + ifPresent")
    public void optionalMapListSizeFilter() {

        List<Integer> list = new ArrayList<>();
        {
            list.add(10);
        }
//        list.add("b");


        // 为指定的值创建一个Optional，如果指定的值为null，则返回一个空的Optional。
        /// 用stream试一试
        Optional.ofNullable(list).map(List::size).filter(val -> {
            System.out.println("filter val = " + val);
            return val > 0;
        }).ifPresent(val -> System.out.println("val = " + list.get(val - 1)));

        AtomicReference<Integer> value = new AtomicReference<>(0);
//        AtomicInteger value = new AtomicInteger();
        Optional.ofNullable(list).map(List::size).filter(val -> val > 0).ifPresent(val -> {
            value.set(list.get(0));
        });
        System.out.println("value = " + value.getClass());
        System.out.println("value = " + value.get());
    }

    /** 来源：OptionalTests#test_01 —— ofNullable/of, isPresent/get, map/flatMap 链 */
    @Test
    @Order(15)
    @DisplayName("Optional 完整链路：of/ofNullable, get/ifPresent, map 链式取值")
    public void optionalMapFlatMap() {

        User user = null;

        Optional<User> optional = Optional.ofNullable(user);

        System.out.println("isPresent = " + optional.isPresent());
        if (optional.isPresent()) {
            System.out.println("get = " + optional.get());
        }

        // 如果传入参数为null，则抛出NullPointerException 。
//        Optional.of(user).ifPresent(v ->{
//            System.out.println("optional of ifPresent get = " + v);
//        });

        // 为指定的值创建一个Optional，如果指定的值为null，则返回一个空的Optional。
        Optional.ofNullable(user).ifPresent(v -> {
            System.out.println("optional ofNullable ifPresent get = " + v);
        });


        User user2 = new User();


        Optional<User> optional2 = Optional.ofNullable(user2);
        System.out.println("optional2 isPresent = " + optional2.isPresent());

        if (optional2.isPresent()) {
            System.out.println("optional2 get = " + optional2.get());
        }

        Optional.ofNullable(user2).ifPresent(v -> {
            System.out.println("optional2 get = " + v);
        });

        Optional.of(user2).ifPresent(v -> {
            System.out.println("optional2 of ifPresent get = " + v);
        });


        Optional<String> optional3 = Optional.ofNullable(user2).map(User::getName);
        System.out.println("optional2 isPresent = " + optional3.isPresent());
        if (optional3.isPresent()) {
            // 报错
            System.out.println("optional3 get = " + optional3.get());
        }

        user2.setCity(new City());
        Optional<City> optional4 = Optional.ofNullable(user2).map(User::getCity);
        System.out.println("optional4 isPresent = " + optional4.isPresent());
        if (optional4.isPresent()) {
            System.out.println("optional4 get = " + optional4.get());
        }
        Optional.ofNullable(user2).map(User::getCity).ifPresent(v -> {
            System.out.println("optional4 ifPresent get = " + v);
        });

        Optional.of(user2).map(User::getCity).ifPresent(v -> {
            System.out.println("optional4 of ifPresent get = " + v);
        });


        Optional<String> optional5 = Optional.ofNullable(user2).map(User::getCity).map(City::getAddress);
        System.out.println("optional5 isPresent = " + optional5.isPresent());
        if (optional5.isPresent()) {
            System.out.println("optional5 get = " + optional5.get());
        }

        Optional<String> optional5_2 = Optional.of(Optional.ofNullable(user2).map(User::getCity).map(City::getAddress).orElse("jim"));

        System.out.println("optional5_2 isPresent = " + optional5_2.isPresent());
        System.out.println("optional5_2 get = " + optional5_2.get());
        if (optional5_2.isPresent()) {
            System.out.println("optional5_2 get = " + optional5_2.get());
        }


        user2.getCity().setAddress("大街上");

        Optional<String> optional6 = Optional.ofNullable(user2).map(User::getCity).map(City::getAddress);
        System.out.println("optional6 isPresent = " + optional6.isPresent());
        if (optional6.isPresent()) {
            System.out.println("optional6 get = " + optional6.get());
        }

        Optional.ofNullable(user2).map(User::getCity).map(City::getAddress).ifPresent(v -> {
            System.out.println("optional6 ifPresent get = " + v);
        });


        Map<String, Object> map = new HashMap<>(2);
        map.put("1", "1");
        map.put("2", "2");
        map.put("3", "3");
        System.out.println("map = " + map);
    }

    /** 来源：OptionalTests#tes1 —— orElse */
    @Test
    @Order(16)
    @DisplayName("Optional orElse 返回默认值")
    public void optionalOrElse() {

        Person person = null;

        Optional<Person> person1 = Optional.ofNullable(person);

        System.out.println("person1.orElse = " + person1.orElse(new Person()).getName());

        boolean present = person1.isPresent();
        if (present) {
            System.out.println("get = " + person1.get());
        }
    }

    /** 来源：OptionalTests#tes_optional_stream —— stream + flatMap */
    @Test
    @Order(17)
    @DisplayName("Optional stream() 与 flatMap 求和")
    public void optionalStreamFlatMap() {

        Person person = null;

        {
            person = new Person();
            person.setAge(10);
        }
        double sum = Optional.ofNullable(person)
                .stream()
                .mapToDouble(Person::getAge)
                .sum();
        System.out.println("sum = " + sum);


        List<Person> personList = null;
        {
            personList = new ArrayList<>();
            personList.add(person);
        }

        Double sum1 = Optional.ofNullable(personList)
                .stream()
                .flatMap(value -> value.stream())
                .mapToDouble(Person::getAge)
                .sum();
        System.out.println("sum1 = " + sum1);
    }

    /** 来源：OptionalTests#test_get_1 —— orElse / orElseGet */
    @Test
    @Order(18)
    @DisplayName("Optional orElse 与 orElseGet 对比")
    public void optionalOrElseGet() {
        String val = null;

        final String orElse = Optional.ofNullable(val).orElse("jim");

        final String orElseGet = Optional.ofNullable(val).orElseGet(() -> {
            System.out.println("orElseGet========");
            return "jim";
        });

        System.out.println("orElse = " + orElse);
        System.out.println("orElseGet = " + orElseGet);
    }

    /** 来源：OptionalTests#test_orElseThrow_1 —— orElseThrow（null 抛异常） */
    @Test
    @Order(19)
    @DisplayName("Optional orElseThrow：null 时抛出异常")
    public void optionalOrElseThrowNull() throws Exception {
        Person person = null;
        Optional.ofNullable(person).orElseThrow(() -> new Exception("null值,就抛异常"));

        Optional.ofNullable(person).ifPresent(val -> {
            System.out.println("val = " + val);
        });
    }

    /** 来源：OptionalTests#test_orElseThrow —— orElseThrow（非 null 不抛） */
    @Test
    @Order(20)
    @DisplayName("Optional orElseThrow：非 null 时不抛异常")
    public void optionalOrElseThrowNonNull() throws Exception {
        Person person = Person.builder().name("nam").build();
        Optional.ofNullable(person).orElseThrow(() -> new Exception("null值,就抛异常"));

        Optional.ofNullable(person).ifPresent(val -> {
            System.out.println("val = " + val);
        });
    }
}
