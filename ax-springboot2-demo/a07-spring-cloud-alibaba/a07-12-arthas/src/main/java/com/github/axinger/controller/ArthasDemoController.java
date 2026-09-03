package com.github.axinger.controller;

import com.github.axinger.service.OrderService;
import com.github.axinger.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Arthas 诊断演示控制器
 * <p>
 * 提供一系列端点，配合 Arthas 在线诊断命令使用。推荐排查场景：
 * </p>
 * <ul>
 *     <li>{@link #watchReturn} / {@link #watchParams} → {@code watch} 观察返回值、入参、异常</li>
 *     <li>{@link #traceCall} → {@code trace} 追踪调用链路与耗时</li>
 *     <li>{@link #slowQuery} → {@code trace} / {@code watch} 定位慢调用</li>
 *     <li>{@link #exceptionDemo} → {@code watch} 观察异常抛出</li>
 *     <li>{@link #threadBlockingDemo} → {@code thread} 分析线程阻塞</li>
 *     <li>{@link #cpuDemo} → {@code profiler} 生成火焰图</li>
 *     <li>{@link #memoryLeakDemo} → {@code heapdump} 分析内存泄漏</li>
 *     <li>{@link #ttDemo} → {@code tt} 时光隧道录制与回放</li>
 * </ul>
 *
 * @author xing
 * @see <a href="https://arthas.aliyun.com/doc/commands.html">Arthas 命令列表</a>
 */
@RestController
@RequestMapping("/arthas")
public class ArthasDemoController {

    private static final Logger log = LoggerFactory.getLogger(ArthasDemoController.class);

    @Autowired
    private UserService userService;

    @Autowired
    private OrderService orderService;

    // ==================== 基础演示 ====================

    /**
     * 基础返回值演示 - 用于 watch 命令观察返回值
     * <p>
     * Arthas 命令示例：
     * <pre>
     * watch com.github.axinger.controller.ArthasDemoController watchReturn '{params, returnObj, throwExp}' -x 2
     * </pre>
     */
    @GetMapping("/watchReturn")
    public Map<String, Object> watchReturn() {
        Map<String, Object> result = new HashMap<>();
        result.put("status", "success");
        result.put("timestamp", System.currentTimeMillis());
        result.put("data", "Hello Arthas!");
        return result;
    }

    /**
     * 参数观察演示 - 用于 watch 命令观察入参
     * <p>
     * Arthas 命令示例：
     * <pre>
     * watch com.github.axinger.controller.ArthasDemoController watchParams '{params, returnObj}' -x 2
     * </pre>
     *
     * @param name 名称
     * @param age  年龄
     */
    @GetMapping("/watchParams")
    public Map<String, Object> watchParams(@RequestParam String name, @RequestParam Integer age) {
        Map<String, Object> result = new HashMap<>();
        result.put("name", name);
        result.put("age", age);
        result.put("adult", age >= 18);
        return result;
    }

    // ==================== 调用链追踪 ====================

    /**
     * 多层调用链演示 - 用于 trace 命令追踪完整调用路径和耗时
     * <p>
     * 调用链：Controller → OrderService → UserService
     * <p>
     * Arthas 命令示例：
     * <pre>
     * trace com.github.axinger.controller.ArthasDemoController traceCall
     * trace com.github.axinger.service.OrderService createOrder
     * </pre>
     */
    @GetMapping("/traceCall")
    public Map<String, Object> traceCall(@RequestParam(defaultValue = "1") Long userId,
                                          @RequestParam(defaultValue = "iPhone") String product,
                                          @RequestParam(defaultValue = "2") Integer quantity,
                                          @RequestParam(defaultValue = "9999") BigDecimal price) {
        return orderService.createOrder(userId, product, quantity, price);
    }

    /**
     * 查询订单 - 演示异常场景
     * <p>
     * Arthas 命令示例：
     * <pre>
     * watch com.github.axinger.service.OrderService getOrder '{params, returnObj, throwExp}' -x 2 -e
     * </pre>
     */
    @GetMapping("/order/{orderId}")
    public Map<String, Object> getOrder(@PathVariable String orderId) {
        return orderService.getOrder(orderId);
    }

    // ==================== 慢调用 ====================

    /**
     * 慢查询演示 - 用于 trace 命令定位性能瓶颈
     * <p>
     * Arthas 命令示例：
     * <pre>
     * trace com.github.axinger.controller.ArthasDemoController slowQuery
     * # 耗时超过 100ms 才打印
     * trace com.github.axinger.service.OrderService slowQuery '#cost > 100'
     * </pre>
     */
    @GetMapping("/slowQuery")
    public List<Map<String, Object>> slowQuery() {
        return orderService.slowQuery();
    }

    // ==================== 异常演示 ====================

    /**
     * 异常抛出演示 - 用于 watch 命令观察异常
     * <p>
     * Arthas 命令示例：
     * <pre>
     * watch com.github.axinger.controller.ArthasDemoController exceptionDemo '{params, throwExp}' -x 2 -e
     * stack com.github.axinger.controller.ArthasDemoController exceptionDemo
     * </pre>
     */
    @GetMapping("/exceptionDemo")
    public Object exceptionDemo(@RequestParam(required = false) String input) {
        if (input == null || input.isEmpty()) {
            throw new IllegalArgumentException("参数 input 不能为空");
        }
        // 模拟计算异常
        int result = 100 / 0;
        return result;
    }

    // ==================== 线程分析 ====================

    /**
     * 线程阻塞演示 - 用于 thread 命令分析线程状态
     * <p>
     * 连续调用多次此接口，可观察到线程池线程处于 TIMED_WAITING 状态
     * <p>
     * Arthas 命令示例：
     * <pre>
     * # 查看最忙的前 3 个线程
     * thread -n 3
     * # 查看指定线程的栈
     * thread 1
     * # 查看阻塞其他线程的线程
     * thread -b
     * </pre>
     */
    @GetMapping("/threadBlocking")
    public String threadBlockingDemo() {
        try {
            // 模拟线程阻塞
            TimeUnit.SECONDS.sleep(5);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return "线程阻塞演示完成，线程: " + Thread.currentThread().getName();
    }

    // ==================== CPU / 性能分析 ====================

    /**
     * CPU 密集计算演示 - 用于 profiler 生成火焰图
     * <p>
     * Arthas 命令示例：
     * <pre>
     * # 开始 CPU 采样
     * profiler start
     * # 调用此接口多次后，停止采样并生成火焰图
     * profiler stop --format html
     * # 查看 profiler 状态
     * profiler status
     * </pre>
     */
    @GetMapping("/cpuDemo")
    public Map<String, Object> cpuDemo(@RequestParam(defaultValue = "1000000") Integer iterations) {
        long sum = 0;
        for (int i = 0; i < iterations; i++) {
            sum += Math.sqrt(i) * Math.sin(i);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("iterations", iterations);
        result.put("result", sum);
        result.put("thread", Thread.currentThread().getName());
        return result;
    }

    // ==================== 内存泄漏 ====================

    /**
     * 模拟内存泄漏的静态集合 - 用于 heapdump 分析
     * <p>
     * 每次调用向静态 List 添加大量数据，模拟内存泄漏场景
     */
    private static final List<byte[]> LEAK_LIST = new ArrayList<>();

    /**
     * 内存泄漏演示 - 用于 heapdump 分析内存占用
     * <p>
     * Arthas 命令示例：
     * <pre>
     * # 查看 JVM 内存状态
     * memory
     * # 查看堆内存详情
     * dashboard
     * # 导出 heap dump
     * heapdump /tmp/heap.hprof
     * # 查看占用内存最大的对象
     * memory
     * </pre>
     *
     * @param sizeMB 每次泄漏的内存大小（MB）
     */
    @GetMapping("/memoryLeak")
    public Map<String, Object> memoryLeakDemo(@RequestParam(defaultValue = "10") Integer sizeMB) {
        // 分配指定大小的内存，不会被 GC 回收（被静态集合持有）
        byte[] data = new byte[sizeMB * 1024 * 1024];
        Arrays.fill(data, (byte) 1);
        LEAK_LIST.add(data);

        Runtime runtime = Runtime.getRuntime();
        Map<String, Object> result = new HashMap<>();
        result.put("leakedMB", sizeMB);
        result.put("totalLeakedMB", LEAK_LIST.size() * sizeMB);
        result.put("freeMemoryMB", runtime.freeMemory() / 1024 / 1024);
        result.put("totalMemoryMB", runtime.totalMemory() / 1024 / 1024);
        result.put("maxMemoryMB", runtime.maxMemory() / 1024 / 1024);
        return result;
    }

    /**
     * 清理内存泄漏数据
     */
    @GetMapping("/memoryLeak/clear")
    public Map<String, Object> clearMemoryLeak() {
        int size = LEAK_LIST.size();
        LEAK_LIST.clear();
        System.gc();
        Map<String, Object> result = new HashMap<>();
        result.put("cleared", size + " 批内存数据");
        return result;
    }

    // ==================== 时光隧道 ====================

    /**
     * 时光隧道演示 - 用于 tt 命令录制和回放方法调用
     * <p>
     * Arthas 命令示例：
     * <pre>
     * # 开始录制（记录方法调用）
     * tt -t com.github.axinger.controller.ArthasDemoController ttDemo
     * # 多次调用接口后，查看录制列表
     * tt -l
     * # 查看指定记录的详情
     * tt -i 1000
     * # 回放指定记录
     * tt -i 1000 -p
     * # 指定次数回放
     * tt -i 1000 -p --replay-times 3
     * </pre>
     *
     * @param value 输入值
     */
    @GetMapping("/ttDemo")
    public Map<String, Object> ttDemo(@RequestParam(defaultValue = "test") String value) {
        Map<String, Object> result = new HashMap<>();
        result.put("input", value);
        result.put("processed", value.toUpperCase() + "_" + System.currentTimeMillis());
        result.put("thread", Thread.currentThread().getName());
        return result;
    }

    // ==================== OGNL 表达式 ====================

    /**
     * 获取 Spring 上下文中的 Bean - 用于 ognl 表达式探索
     * <p>
     * Arthas 命令示例：
     * <pre>
     * # 获取 Spring 上下文
     * ognl '@org.springframework.beans.factory.BeanFactoryUtils@beanNames'
     * # 调用静态方法获取 Bean
     * ognl '#bean=@com.github.axinger.A0712ArthasApplication@context.getBean(...), #bean'
     * </pre>
     */
    @GetMapping("/ognlDemo")
    public Map<String, Object> ognlDemo() {
        Map<String, Object> result = new HashMap<>();
        result.put("availableBeans", "使用 ognl 命令查看: ognl '@java.lang.System@getProperty(\"spring.application.name\")'");
        result.put("jvmInfo", System.getProperty("java.version"));
        result.put("startTime", System.getProperty("user.dir"));
        return result;
    }

    // ==================== 类加载器 ====================

    /**
     * 类加载器信息 - 用于 classloader 命令分析
     * <p>
     * Arthas 命令示例：
     * <pre>
     * # 查看类加载器层次
     * classloader -t
     * # 查看各类加载器加载的类数量
     * classloader -a
     * # 查看指定类的加载器
     * sc -d com.github.axinger.controller.ArthasDemoController
     * # 反编译指定类
     * jad com.github.axinger.controller.ArthasDemoController
     * </pre>
     */
    @GetMapping("/classloaderDemo")
    public Map<String, Object> classloaderDemo() {
        Map<String, Object> result = new HashMap<>();
        ClassLoader cl = this.getClass().getClassLoader();
        result.put("classLoader", cl.toString());
        result.put("parent", cl.getParent() != null ? cl.getParent().toString() : "null");

        // 加载一些类用于演示
        List<String> loadedClasses = new ArrayList<>();
        loadedClasses.add("org.springframework.web.bind.annotation.RestController");
        loadedClasses.add("org.springframework.stereotype.Service");
        loadedClasses.add("org.slf4j.Logger");

        for (String className : loadedClasses) {
            try {
                Class<?> clazz = Class.forName(className);
                result.put(className, "加载自: " + clazz.getClassLoader());
            } catch (ClassNotFoundException e) {
                result.put(className, "未找到");
            }
        }
        return result;
    }

    // ==================== 综合查询 ====================

    /**
     * 用户查询 - 演示 watch 观察集合返回值
     * <p>
     * Arthas 命令示例：
     * <pre>
     * watch com.github.axinger.service.UserService getUsers '{params, returnObj}' -x 3
     * </pre>
     */
    @GetMapping("/users")
    public Map<Long, Object> getUsers(@RequestParam List<Long> ids) {
        return userService.getUsers(ids);
    }

    /**
     * 健康检查 - 用于 dashboard 命令观察
     */
    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> result = new HashMap<>();
        result.put("status", "UP");
        result.put("timestamp", System.currentTimeMillis());
        result.put("activeThreads", Thread.activeCount());
        Runtime runtime = Runtime.getRuntime();
        result.put("freeMemoryMB", runtime.freeMemory() / 1024 / 1024);
        result.put("totalMemoryMB", runtime.totalMemory() / 1024 / 1024);
        return result;
    }
}
