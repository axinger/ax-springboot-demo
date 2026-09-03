package com.github.axinger.controller;

import com.github.axinger.service.DynamicCodeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 动态代码修改演示控制器
 * <p>
 * 通过调用本控制器的端点，观察 {@link DynamicCodeService} 方法在 Arthas 热更新前后的行为变化。
 * 配合 Arthas 的 {@code jad} / {@code mc} / {@code redefine} / {@code retransform} 命令使用。
 * </p>
 *
 * @author xing
 */
@RestController
@RequestMapping("/dynamic")
public class DynamicCodeDemoController {

    @Autowired
    private DynamicCodeService dynamicCodeService;

    /**
     * Demo 1: 观察 greet 方法热更新前后变化
     * <p>
     * 原始行为：返回 "Hello, {name}!"
     * <p>
     * Arthas 热更新工作流：
     * <pre>
     * # 1. 反编译获取源码
     * jad com.github.axinger.service.DynamicCodeService
     *
     * # 2. 修改源码（添加日志和时间戳），保存到 /tmp/GreetPatch.java
     *
     * # 3. 内存编译
     * mc -d /tmp /tmp/GreetPatch.java
     *
     * # 4. 加载新字节码（二选一）
     * redefine /tmp/GreetPatch.class
     * retransform /tmp/GreetPatch.class
     * </pre>
     */
    @GetMapping("/greet")
    public Map<String, Object> greet(@RequestParam(defaultValue = "Arthas") String name) {
        String result = dynamicCodeService.greet(name);
        Map<String, Object> response = new HashMap<>();
        response.put("method", "greet");
        response.put("input", name);
        response.put("output", result);
        response.put("tip", "使用 redefine 修改此方法后再次调用，观察输出变化");
        return response;
    }

    /**
     * Demo 2: 观察 calculate 方法热更新修复 Bug
     * <p>
     * 原始行为：返回 a + b（加法，这是 Bug）
     * <p>
     * 热更新目标：修改为 a * b（乘法，正确逻辑）
     * <p>
     * Arthas 热更新工作流：
     * <pre>
     * # 1. 反编译
     * jad com.github.axinger.service.DynamicCodeService
     *
     * # 2. 修改 calculate 方法体：return a * b;
     *
     * # 3. 编译并加载
     * mc -d /tmp /tmp/CalculatePatch.java
     * redefine /tmp/CalculatePatch.class
     * </pre>
     */
    @GetMapping("/calculate")
    public Map<String, Object> calculate(@RequestParam(defaultValue = "6") int a,
                                          @RequestParam(defaultValue = "7") int b) {
        int result = dynamicCodeService.calculate(a, b);
        Map<String, Object> response = new HashMap<>();
        response.put("method", "calculate");
        response.put("input", a + ", " + b);
        response.put("output", result);
        response.put("expectedIfBugFixed", a + " * " + b + " = " + (a * b));
        response.put("currentBug", a + " + " + b + " = " + (a + b));
        response.put("tip", "热更新后应从加法变为乘法");
        return response;
    }

    /**
     * Demo 3: 观察 processOrder 方法热更新添加日志
     * <p>
     * 原始行为：直接返回结果，无日志
     * <p>
     * 热更新目标：添加详细日志输出
     */
    @GetMapping("/processOrder")
    public Map<String, Object> processOrder(@RequestParam(defaultValue = "ORD-001") String orderId,
                                            @RequestParam(defaultValue = "199.99") Double amount) {
        Map<String, Object> result = dynamicCodeService.processOrder(orderId, amount);
        result.put("tip", "热更新后应能在控制台看到新增的日志输出");
        return result;
    }

    /**
     * Demo 4: 观察 calculateDiscount 方法热更新修改折扣策略
     * <p>
     * 原始行为：无折扣，返回原价
     * <p>
     * 热更新目标：添加折扣逻辑（如 8 折）
     */
    @GetMapping("/discount")
    public Map<String, Object> discount(@RequestParam(defaultValue = "100.0") double price) {
        double finalPrice = dynamicCodeService.calculateDiscount(price);
        Map<String, Object> response = new HashMap<>();
        response.put("method", "calculateDiscount");
        response.put("originalPrice", price);
        response.put("finalPrice", finalPrice);
        response.put("discount", (price - finalPrice) / price * 100 + "%");
        response.put("tip", "热更新后可动态调整折扣比例");
        return response;
    }

    /**
     * Demo 5: 观察 transform 方法热更新修复空指针
     * <p>
     * 原始行为：传入 null 会抛 NullPointerException
     * <p>
     * 热更新目标：添加空值检查，返回友好提示
     */
    @GetMapping("/transform")
    public Map<String, Object> transform(@RequestParam(required = false) String input) {
        Map<String, Object> response = new HashMap<>();
        response.put("method", "transform");
        response.put("input", input);
        try {
            String result = dynamicCodeService.transform(input);
            response.put("output", result);
        } catch (Exception e) {
            response.put("error", e.getClass().getSimpleName() + ": " + e.getMessage());
            response.put("tip", "热更新添加空值检查后，传入 null 不再报错");
        }
        return response;
    }

    /**
     * 综合对比 - 一次调用所有方法，方便热更新前后对比
     */
    @GetMapping("/all")
    public Map<String, Object> all() {
        Map<String, Object> result = new HashMap<>();
        result.put("greet", dynamicCodeService.greet("World"));
        result.put("calculate(6,7)", dynamicCodeService.calculate(6, 7));
        result.put("processOrder", dynamicCodeService.processOrder("ORD-001", 199.99));
        result.put("discount(100)", dynamicCodeService.calculateDiscount(100.0));
        result.put("transform", dynamicCodeService.transform("test"));
        return result;
    }
}
