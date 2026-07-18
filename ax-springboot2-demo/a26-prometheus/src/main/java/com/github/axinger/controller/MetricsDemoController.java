package com.github.axinger.controller;

import com.github.axinger.service.metrics.MyChineseMetrics;
import io.micrometer.core.instrument.Timer.Sample;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 中文指标演示接口 - 直接产生清晰可读的中文 Prometheus 指标
 * 访问对应接口 → 查看 http://localhost:12601/actuator/prometheus 即可看到中文指标
 *
 * @author axinger
 */
@RestController
@RequestMapping("/test2")
public class MetricsDemoController {

    private final MyChineseMetrics myChineseMetrics;
    private final Random random = new Random();

    public MetricsDemoController(MyChineseMetrics myChineseMetrics) {
        this.myChineseMetrics = myChineseMetrics;
    }

    /**
     * 模拟用户下单 - 影响 3 个指标
     *   订单总数 +1
     *   订单金额分布 +金额
     *   库存数量 -1
     */
    @GetMapping("/order")
    public Map<String, Object> createOrder(@RequestParam(defaultValue = "199.0") double amount) {
        // 计时开始
        Sample sample = myChineseMetrics.startTimer();
        try {
            // 模拟接口处理耗时 (80-300ms 随机)
            ThreadLocalRandom.current().nextInt(80, 300);

            // 记录中文指标
            myChineseMetrics.incrementOrder();           // 订单总数 +1
            myChineseMetrics.recordOrderAmount(amount);  // 订单金额
            myChineseMetrics.decreaseStock(1);           // 库存 -1
            myChineseMetrics.incrementApiCall();         // 接口调用 +1

            Map<String, Object> result = new HashMap<>();
            result.put("msg", "下单成功");
            result.put("amount", amount);
            result.put("orderCount", "订单总数 +1");
            return result;
        } finally {
            myChineseMetrics.stopTimer(sample);          // 计时结束 (记录 接口响应耗时)
        }
    }

    /**
     * 模拟用户登录
     *   登录总次数 +1
     *   在线用户数 +1
     */
    @GetMapping("/login")
    public Map<String, Object> login() {
        myChineseMetrics.incrementLogin();               // 登录总次数 +1
        myChineseMetrics.userLogin();                    // 在线用户数 +1
        myChineseMetrics.incrementApiCall();             // 接口调用 +1

        Map<String, Object> result = new HashMap<>();
        result.put("msg", "登录成功");
        result.put("loginCount", "登录总次数 +1");
        result.put("onlineUsers", "在线用户数 +1");
        return result;
    }

    /**
     * 模拟用户登出
     *   在线用户数 -1
     */
    @GetMapping("/logout")
    public Map<String, Object> logout() {
        myChineseMetrics.userLogout();                   // 在线用户数 -1
        myChineseMetrics.incrementApiCall();             // 接口调用 +1

        Map<String, Object> result = new HashMap<>();
        result.put("msg", "登出成功");
        result.put("onlineUsers", "在线用户数 -1");
        return result;
    }

    /**
     * 模拟接口报错
     *   错误总次数 +1
     */
    @GetMapping("/error")
    public Map<String, Object> errorDemo() {
        myChineseMetrics.incrementError();               // 错误总次数 +1
        myChineseMetrics.incrementApiCall();             // 接口调用 +1

        Map<String, Object> result = new HashMap<>();
        result.put("msg", "模拟报错");
        result.put("errorCount", "错误总次数 +1");
        return result;
    }

    /**
     * 模拟库存变更
     *   库存数量 ±
     */
    @GetMapping("/stock")
    public Map<String, Object> stockChange(
            @RequestParam(defaultValue = "10") int count,
            @RequestParam(defaultValue = "true") boolean increase) {
        if (increase) {
            myChineseMetrics.increaseStock(count);       // 库存 +count
        } else {
            myChineseMetrics.decreaseStock(count);       // 库存 -count
        }
        myChineseMetrics.incrementApiCall();

        Map<String, Object> result = new HashMap<>();
        result.put("msg", increase ? "补货 " + count : "出库 " + count);
        return result;
    }

    /**
     * 模拟数据库查询 (记录耗时)
     *   数据库查询耗时
     */
    @GetMapping("/db")
    public Map<String, Object> dbQuery() {
        // 模拟数据库耗时 5-50ms
        long dbTime = ThreadLocalRandom.current().nextLong(5, 50);
        myChineseMetrics.recordDbTime(dbTime);
        myChineseMetrics.incrementApiCall();

        Map<String, Object> result = new HashMap<>();
        result.put("msg", "模拟 DB 查询");
        result.put("dbTime_ms", dbTime);
        return result;
    }

    /**
     * 一键批量演示 - 一口气产生各种指标
     */
    @GetMapping("/all")
    public Map<String, Object> allDemo() {
        // 5 笔订单
        for (int i = 0; i < 5; i++) {
            myChineseMetrics.incrementOrder();
            myChineseMetrics.recordOrderAmount(50 * (i + 1));
        }
        // 2 次登录
        myChineseMetrics.incrementLogin();
        myChineseMetrics.incrementLogin();
        myChineseMetrics.userLogin();
        myChineseMetrics.userLogin();
        // 1 次报错
        myChineseMetrics.incrementError();
        // 库存 -3
        myChineseMetrics.decreaseStock(3);
        // 接口调用 +8
        for (int i = 0; i < 8; i++) {
            myChineseMetrics.incrementApiCall();
        }
        // 数据库查询
        myChineseMetrics.recordDbTime(25);

        Map<String, Object> result = new HashMap<>();
        result.put("msg", "批量演示完成");
        result.put("操作", "订单+5, 登录+2, 报错+1, 库存-3, 接口调用+8");
        return result;
    }
}
