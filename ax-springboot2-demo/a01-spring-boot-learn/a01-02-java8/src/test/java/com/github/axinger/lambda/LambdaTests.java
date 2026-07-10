package com.github.axinger.lambda;

import com.github.axinger.model.Person;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * 合并的 Lambda / 函数式接口 / 方法引用 / 构造器引用 测试用例。
 *
 * <p>合并来源：
 * <ul>
 *     <li>LambdaTest       — 自定义函数式接口的 6 种形式 + 内置函数式接口 + 方法引用</li>
 *     <li>LambdaFactoryTest — 构造器引用 / 方法引用 工厂</li>
 *     <li>ConsumerTests2    — Predicate 与 Consumer 配合使用（Lambda / 方法引用 / 传统实现）</li>
 * </ul>
 *
 * <p>每个测试方法都标注 {@link Test} + {@link Order} 顺序号 + {@link DisplayName} 中文描述。
 */
@DisplayName("Lambda 与函数式接口综合测试")
public class LambdaTests {

    // ======================================================================
    // 自定义函数式接口（原 LambdaTest 中局部接口，保留供对应方法使用）
    // ======================================================================

    @FunctionalInterface
    interface MyAction {
        void run();
    }

    @FunctionalInterface
    interface MyAction2 {
        void run(String name);
    }

    @FunctionalInterface
    interface MyAction3 {
        String run(String name);
    }

    @FunctionalInterface
    interface MyAction32 {
        String run(String name, Integer age);
    }

    @FunctionalInterface
    interface MyAction33 {
        String run(String name, Integer age);

        // 默认方法（接口中允许）
        default String run2(String name, Integer age) {
            return name + age;
        }
    }

    @FunctionalInterface
    interface MyAction44 {
        // 第一个参数当作被调用对象，第二个为真正参数（用于演示 "类调用实例方法" 的方法引用）
        String run(LambdaTests name, String title);
    }

    // ======================================================================
    // 原 LambdaTest 中的辅助方法（静态 / 实例）
    // ======================================================================

    static String actionFunc(String data) {
        System.out.println("data = " + data);
        return "aaa";
    }

    String actionFunc2(String data) {
        System.out.println("data = " + data);
        return "aaa";
    }

    boolean actionFunc3(LambdaTests data) {
        return false;
    }

    String actionFunc4(String data) {
        return "false";
    }

    void testFunc(int age, Consumer<String> consumer) {
        String rest = "我是..." + age;
        consumer.accept(rest);
    }

    void testFuncSupplier(int age, Supplier<String> supplier) {
        String s = supplier.get();
        System.out.println("s = " + s);
    }

    void testFuncFunction(int age, Function<String, String> function) {
        String rest = "我是..." + age;
        String s = function.apply(rest);
        System.out.println("s = " + s);
    }

    // ======================================================================
    // 原 LambdaTest 的 10 个测试方法
    // ======================================================================

    /**
     * 无参无返回值 + 方法引用（Comparator）演示
     */
    @Test
    @Order(1)
    @DisplayName("无参无返回值 Lambda 与方法引用")
    public void lambdaNoArgsNoReturn() {
        MyAction myAction = () -> System.out.println("true = " + true);
        myAction.run();

        /// 方法引用
        Comparator<Integer> comparator = Integer::compare;
        System.out.println(comparator.compare(10, 1));

        /// 方法引用
        Comparator<Integer> comparator2 = Integer::compare;
        System.out.println(comparator2.compare(10, 1));
    }

    /**
     * 无参无返回值：MyAction 与 Runnable
     */
    @Test
    @Order(2)
    @DisplayName("无参无返回值：MyAction 与 Runnable")
    public void lambdaNoArgsNoReturnRunnable() {
        /// 无参,无返回值
        MyAction myAction = () -> System.out.println("无参,无返回值 : ");
        myAction.run();

        Runnable runnable = () -> System.out.println("无参,无返回值 : Runnable");
        runnable.run();
    }

    /**
     * 有参无返回值：MyAction2 与 Consumer
     */
    @Test
    @Order(3)
    @DisplayName("有参无返回值：MyAction2 与 Consumer")
    public void lambdaWithArgNoReturn() {
        /// 有参,无返回值
        MyAction2 myAction2 = (name) -> System.out.println("有参,无返回值 : " + name);
        myAction2.run("AAA");

        Consumer<String> consumer = data -> System.out.println("有参,无返回值 : " + data);
        consumer.accept("Consumer");
    }

    /**
     * 有参有返回值：MyAction3
     */
    @Test
    @Order(4)
    @DisplayName("有参有返回值：MyAction3")
    public void lambdaWithArgReturns() {
        /// 有参,有返回值
        MyAction3 myAction3 = (name) -> "有参,有返回值 : " + name;
        String run = myAction3.run("AAA");
        System.out.println("run = " + run);
    }

    /**
     * 多参有返回值：MyAction32 + Consumer / Supplier / Function 演示
     */
    @Test
    @Order(5)
    @DisplayName("多参有返回值：MyAction32 及内置接口演示")
    public void multiArgWithReturn() {
        /// 有多参,有返回值
        MyAction32 myAction3 = (name, age) -> {
            System.out.println("有多参,有返回值........");
            return "有参,有返回值 : " + " name = " + name + " age = " + age;
        };

        String run = myAction3.run("jim", 12);
        System.out.println("run = " + run);

        Consumer<String> consumer = data -> System.out.println("有参,无返回值 : " + data);
        consumer.accept("Consumer");

        Supplier<String> supplier = () -> "AAA";
        System.out.println("supplier.get() = " + supplier.get());

        Function<String, Integer> function = (data) -> {
            System.out.println("data = " + data);
            return 12;
        };
        System.out.println("function.apply = " + function.apply("jim"));
    }

    /**
     * 含默认方法的函数式接口：MyAction33
     */
    @Test
    @Order(6)
    @DisplayName("函数式接口含默认方法：MyAction33")
    public void functionalInterfaceWithDefaultMethod() {
        MyAction33 myAction3 = (name, age) -> {
            System.out.println("有多参,有返回值........");
            return "有参,有返回值 : " + " name = " + name + " age = " + age;
        };
        System.out.println("myAction3 = " + myAction3.run2("tom", 12));
    }

    /**
     * 系统提供的 4 个内置函数式接口：Consumer / Supplier / Function / Predicate
     */
    @Test
    @Order(7)
    @DisplayName("系统内置函数式接口：Consumer/Supplier/Function/Predicate")
    public void builtInFunctionalInterfaces() {
        Consumer<String> consumer = data -> System.out.println("有参,无返回值 : " + data);
        consumer.accept("Consumer");

        Supplier<String> supplier = () -> "AAA";
        System.out.println("supplier.get() = " + supplier.get());

        Function<String, Integer> function = (data) -> {
            System.out.println("data = " + data);
            return 12;
        };
        System.out.println("function.apply = " + function.apply("jim"));

        Predicate<String> predicate = (data) -> {
            System.out.println("data = " + data);
            return false;
        };
        System.out.println("predicate.test(\"jim\") = " + predicate.test("jim"));
    }

    /**
     * Consumer 作为方法参数传递
     */
    @Test
    @Order(8)
    @DisplayName("Consumer 作为方法参数传递")
    public void consumerAsMethodArg() {
        testFunc(10, (data) -> {
            System.out.println("data = " + data);
        });
    }

    /**
     * Supplier 作为方法参数传递
     */
    @Test
    @Order(9)
    @DisplayName("Supplier 作为方法参数传递")
    public void supplierAsMethodArg() {
        testFuncSupplier(10, () -> "我是jim");
    }

    /**
     * Function 作为方法参数传递
     */
    @Test
    @Order(10)
    @DisplayName("Function 作为方法参数传递")
    public void functionAsMethodArg() {
        testFuncFunction(10, (data) -> {
            System.out.println("data = " + data);
            return "信息 : " + data;
        });
    }

    /**
     * 方法引用 / 静态方法引用 / 实例方法引用 / 类调用实例方法 / 构造器引用 演示
     *
     * <ul>
     *     <li>类 调用 静态方法：LambdaTests::actionFunc</li>
     *     <li>实例 调用 实例方法：new LambdaTests()::actionFunc2</li>
     *     <li>类 调用 实例方法（第一个参数为对象）：LambdaTests::actionFunc3</li>
     *     <li>构造器引用样式：LambdaTests::actionFunc4（绑定为 MyAction44）</li>
     *     <li>String::equals / System.out::println</li>
     * </ul>
     */
    @Test
    @Order(11)
    @DisplayName("方法引用：静态/实例/类调用实例/构造器样式")
    public void methodReferences() {
        /// 类 调用 静态方法
        Function<String, String> function = LambdaTests::actionFunc;
        System.out.println("function.apply = " + function.apply("jim"));

        // 实例 调用 实例方法
        Function<String, String> function2 = new LambdaTests()::actionFunc2;
        System.out.println("function.apply = " + function2.apply("tom"));

        /// 类 调用 实例方法（<> 里面必须是参数）
        BiPredicate<LambdaTests, LambdaTests> biPredicate2 = LambdaTests::actionFunc3;

        /// 第一个参数是方法的对象
        MyAction44 myAction44 = LambdaTests::actionFunc4;
        String s44 = myAction44.run(new LambdaTests(), "jim");
        System.out.println("s44 = " + s44);

        BiPredicate<String, String> biPredicate = String::equals;
        System.out.println("biPredicate.test = " + biPredicate.test("A", "a"));
        System.out.println("biPredicate.test = " + biPredicate.test("A", "A"));

        MyAction2 myAction = System.out::println;
        myAction.run("哈哈哈.......");
    }

    // ======================================================================
    // 原 LambdaFactoryTest 的 2 个测试方法（构造器引用 / 方法引用工厂）
    // ======================================================================

    /**
     * 构造器引用作为工厂：Supplier 无参构造 + builder 全参构造
     */
    @Test
    @Order(12)
    @DisplayName("构造器引用工厂：Person::new / builder")
    public void constructorReference() {
        Supplier<Person> supplier = () -> Person.builder().build();
        System.out.println(supplier.get());

        Supplier<Person> supplier2 = Person::new;
        System.out.println("supplier2 = " + supplier2.get());
    }

    /**
     * 方法引用 + builder 作为工厂：Function 按姓名构造
     */
    @Test
    @Order(13)
    @DisplayName("方法引用工厂：builder 按姓名构造 Person")
    public void methodRefFactory() {
        Function<String, Person> function1 = name -> Person.builder().name(name).build();
        Person person1 = function1.apply("jim");
        System.out.println("person1 = " + person1);
    }

    // ======================================================================
    // 原 ConsumerTests2 内容（main 转为多个 @Test 方法）
    // ======================================================================

    /// 学费类：简单的根据成绩计算费用的类
    public static class Student {
        String name;
        Double grade;
        Double feeDiscount = 0.0;
        Double baseFee = 20000.0;

        public Student(String name, Double grade) {
            this.name = name;
            this.grade = grade;
        }

        public void printFee() {
            Double fee = baseFee - ((baseFee * feeDiscount) / 100);
            System.out.println(name + "'s fee after discount(" + feeDiscount + "): " + fee);
        }
    }

    /// 实现 Predicate：成绩 >= 8.0 则符合条件
    public static class MyPredicate implements Predicate<Student> {
        @Override
        public boolean test(Student t) {
            return t.grade >= 8.0;
        }
    }

    /// 实现 Consumer：设置折扣为 50.0
    public static class MyConsumer implements Consumer<Student> {
        @Override
        public void accept(Student t) {
            t.feeDiscount = 50.0;
        }
    }

    //（方式3）方法实现费率设置的处理
    public void mySetDiscount(Student student) {
        student.feeDiscount = 10.0;
    }

    //【2】Predicate和Consumer的使用：student如果在某个条件predicate.test()成立，就执行consumer.accept()
    public static void updateStudentFee(Student student, Predicate<Student> predicate, Consumer<Student> consumer) {
        if (predicate.test(student))
            consumer.accept(student);
    }

    /**
     * Predicate + Consumer：传统书写方式（实现接口的类）
     */
    @Test
    @Order(14)
    @DisplayName("Predicate+Consumer 传统接口实现方式")
    public void predicateConsumerTraditional() {
        //【测试1】传统的书写方式
        Predicate<Student> p = new MyPredicate();
        Consumer<Student> c = new MyConsumer();
        Student student1 = new Student("Rajat", 8.5);
        updateStudentFee(student1, p, c);
        student1.printFee();
    }

    /**
     * Predicate + Consumer：Lambda 表达式方式
     */
    @Test
    @Order(15)
    @DisplayName("Predicate+Consumer Lambda 表达式方式")
    public void predicateConsumerLambda() {
        //【测试2】lambada表达方式
        Student student2 = new Student("Ashok", 9.5);
        updateStudentFee(student2, student -> student.grade > 8.5, student -> student.feeDiscount = 30.0);
        student2.printFee();
    }

    /**
     * Predicate + Consumer：Method References 方式
     */
    @Test
    @Order(16)
    @DisplayName("Predicate+Consumer 方法引用方式")
    public void predicateConsumerMethodRef() {
        //【测试3】Method References方式
        Student student3 = new Student("Test", 9.0);
        LambdaTests test = new LambdaTests();
        updateStudentFee(student3, new MyPredicate(), test::mySetDiscount);
        student3.printFee();
    }

    // ======================================================================
    // 生命周期示例（符合 BeforeEach 导入要求，同时演示可观测行为）
    // ======================================================================

    @BeforeEach
    @DisplayName("每个测试前的准备")
    void setUp() {
        System.out.println("========== 开始执行 Lambda 测试 ==========");
    }
}
