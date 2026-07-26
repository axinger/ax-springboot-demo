package com.github.axinger.controller;

import com.github.axinger.service.OrderService;
import com.github.axinger.service.PaymentService;
import com.github.axinger.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 日志演示 Controller - 展示通用日志和业务日志的使用
 *
 * @author xing
 */
@Slf4j
@RestController
@RequestMapping("/log")
public class LogDemoController {

    /**
     * 通用日志 - 输出到 console, info.log, warn.log, error.log, all.log
     */
    private static final Logger log = LoggerFactory.getLogger(LogDemoController.class);

    /**
     * 订单业务日志 - 输出到 order_info.log, order_warn.log, order_error.log
     */
    private static final Logger orderLog = LoggerFactory.getLogger("ORDER_LOG");

    /**
     * 支付业务日志 - 输出到 payment_info.log, payment_warn.log, payment_error.log
     */
    private static final Logger paymentLog = LoggerFactory.getLogger("PAYMENT_LOG");

    /**
     * 用户业务日志 - 输出到 user_info.log, user_error.log
     */
    private static final Logger userLog = LoggerFactory.getLogger("USER_LOG");

    @Autowired
    private OrderService orderService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private UserService userService;

    /**
     * 测试通用日志 - 各级别日志输出
     */
    @GetMapping("/common")
    public Map<String, Object> testCommonLog() {
        log.trace("TRACE 级别 - 最详细的调试信息");
        log.debug("DEBUG 级别 - 用于开发调试");
        log.info("INFO 级别 - 正常业务流程");
        log.warn("WARN 级别 - 警告信息");

        Map<String, Object> result = new HashMap<>();
        result.put("message", "通用日志测试完成");
        return result;
    }

    /**
     * 测试订单业务日志
     */
    @PostMapping("/order/create")
    public Map<String, Object> createOrder(@RequestParam String orderNo,
                                           @RequestParam String productName,
                                           @RequestParam Double amount) {
        orderLog.info("订单创建开始 | orderNo={} | productName={} | amount={}", orderNo, productName, amount);

        try {
            orderService.processOrder(orderNo, productName, amount);
            orderLog.info("订单创建成功 | orderNo={} | status=SUCCESS", orderNo);

            Map<String, Object> result = new HashMap<>();
            result.put("orderNo", orderNo);
            result.put("status", "SUCCESS");
            return result;
        } catch (Exception e) {
            orderLog.error("订单创建失败 | orderNo={} | error={}", orderNo, e.getMessage(), e);
            throw new RuntimeException("订单创建失败: " + e.getMessage());
        }
    }

    /**
     * 测试支付业务日志
     */
    @PostMapping("/payment/pay")
    public Map<String, Object> processPayment(@RequestParam String payNo,
                                              @RequestParam String orderNo,
                                              @RequestParam Double amount) {
        paymentLog.info("支付处理开始 | payNo={} | orderNo={} | amount={}", payNo, orderNo, amount);

        try {
            paymentService.processPayment(payNo, orderNo, amount);
            paymentLog.info("支付处理成功 | payNo={} | orderNo={}", payNo, orderNo);

            Map<String, Object> result = new HashMap<>();
            result.put("payNo", payNo);
            result.put("status", "SUCCESS");
            return result;
        } catch (Exception e) {
            paymentLog.error("支付处理失败 | payNo={} | error={}", payNo, e.getMessage(), e);
            throw new RuntimeException("支付失败: " + e.getMessage());
        }
    }

    /**
     * 完整业务流程
     */
    @PostMapping("/full-process")
    public Map<String, Object> fullProcess(@RequestParam String orderNo,
                                           @RequestParam String productName,
                                           @RequestParam Double amount) {
        log.info("开始完整业务流程 | orderNo={}", orderNo);

        orderLog.info("【业务流程】订单创建 | orderNo={}", orderNo);
        orderService.processOrder(orderNo, productName, amount);

        String payNo = "PAY" + System.currentTimeMillis();
        paymentLog.info("【业务流程】支付处理 | payNo={}", payNo);
        paymentService.processPayment(payNo, orderNo, amount);

        log.info("完整业务流程完成 | orderNo={} | payNo={}", orderNo, payNo);

        Map<String, Object> result = new HashMap<>();
        result.put("orderNo", orderNo);
        result.put("payNo", payNo);
        result.put("status", "COMPLETED");
        return result;
    }

    /**
     * 模拟订单异常
     */
    @PostMapping("/order/error")
    public Map<String, Object> simulateOrderError(@RequestParam String orderNo) {
        orderLog.info("订单处理开始 | orderNo={}", orderNo);
        orderLog.warn("订单库存预警 | orderNo={} | 库存不足", orderNo);
        orderLog.error("订单处理异常 | orderNo={} | error=库存不足", orderNo);

        Map<String, Object> result = new HashMap<>();
        result.put("orderNo", orderNo);
        result.put("status", "FAILED");
        result.put("error", "库存不足");
        return result;
    }

    /**
     * 测试用户业务日志
     */
    @GetMapping("/user/login")
    public Map<String, Object> testUserLog(@RequestParam String username) {
        userLog.info("用户登录请求 | username={}", username);
        userService.login(username);

        Map<String, Object> result = new HashMap<>();
        result.put("username", username);
        result.put("status", "LOGIN_SUCCESS");
        return result;
    }
}
