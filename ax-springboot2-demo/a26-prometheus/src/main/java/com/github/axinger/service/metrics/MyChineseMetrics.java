package com.github.axinger.service.metrics;

import io.micrometer.core.instrument.*;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 中文指标 - 用于验证 Prometheus + Grafana 采集
 *
 * @author axinger
 */
@Component
public class MyChineseMetrics {

    // ==================== 计数器 (只增不减) ====================
    private final Counter orderCounter;       // 订单总数
    private final Counter apiCallCounter;     // 接口调用总次数
    private final Counter loginCounter;       // 登录总次数
    private final Counter errorCounter;       // 错误总次数

    // ==================== 仪表盘 (当前值,可升可降) ====================
    private final AtomicInteger onlineUsers;      // 在线用户数
    private final AtomicInteger stockCount;       // 库存数量
    private final AtomicInteger pendingOrders;    // 待处理订单数
    private final ConcurrentHashMap<String, AtomicInteger> statusMap = new ConcurrentHashMap<>();

    // ==================== 计时器 (耗时) ====================
    private final Timer apiTimer;             // 接口响应耗时
    private final Timer dbTimer;              // 数据库查询耗时

    // ==================== 分布摘要 (数值分布) ====================
    private final DistributionSummary orderAmountSummary;   // 订单金额分布
    private final DistributionSummary responseSizeSummary;   // 响应体大小分布

    private final MeterRegistry registry;

    public MyChineseMetrics(MeterRegistry registry) {
        this.registry = registry;

        /**
         * 注意: Prometheus 指标名(metric name)只能用 ASCII ([_a-zA-Z][_a-zA-Z0-9]*)，不能有中文。
         * 若把中文放进 builder(name)，Micrometer 的 PrometheusNamingConvention 会把每个非 ASCII 字符
         * 替换成 '_'，导致 "订单总数"、"登录总次数" 等多个纯中文名指标全部归一化成同一个名字 "m______"，
         * 触发 "already in use by another Collector" 错误。
         * 正确做法: 指标名用 ASCII，中文放到 description (变成 Prometheus 的 HELP) 和 tag 中。
         */

        // --- 计数器 ---
        this.orderCounter = Counter.builder("axinger_order_count_total")
                .description("订单总数 — 累计下单总数,只增不减")
                .tag("metric_type", "business")
                .tag("unit", "count")
                .register(registry);

        this.apiCallCounter = Counter.builder("axinger_api_call_count_total")
                .description("接口调用总次数 — 所有 HTTP 接口被调用的总次数")
                .tag("metric_type", "traffic")
                .tag("unit", "count")
                .register(registry);

        this.loginCounter = Counter.builder("axinger_login_count_total")
                .description("登录总次数 — 用户登录总次数")
                .tag("metric_type", "user")
                .tag("unit", "count")
                .register(registry);

        this.errorCounter = Counter.builder("axinger_error_count_total")
                .description("错误总次数 — 接口返回错误的累计次数")
                .tag("metric_type", "error")
                .tag("unit", "count")
                .register(registry);

        // --- 仪表盘 ---
        this.onlineUsers = new AtomicInteger(0);
        Gauge.builder("axinger_online_users", onlineUsers, AtomicInteger::get)
                .description("在线用户数 — 当前在线用户数量")
                .tag("metric_type", "user")
                .tag("unit", "people")
                .register(registry);

        this.stockCount = new AtomicInteger(1000);     // 初始库存 1000
        Gauge.builder("axinger_stock_count", stockCount, AtomicInteger::get)
                .description("库存数量 — 商品剩余库存数")
                .tag("metric_type", "inventory")
                .tag("unit", "items")
                .register(registry);

        this.pendingOrders = new AtomicInteger(0);
        Gauge.builder("axinger_pending_orders", pendingOrders, AtomicInteger::get)
                .description("待处理订单数 — 当前排队待处理的订单数")
                .tag("metric_type", "business")
                .tag("unit", "count")
                .register(registry);

        // --- 计时器 ---
        this.apiTimer = Timer.builder("axinger_api_response_duration_seconds")
                .description("接口响应耗时 — 接口处理耗时分布,P50/P95/P99")
                .tag("metric_type", "performance")
                .tag("unit", "seconds")
                .publishPercentiles(0.5, 0.95, 0.99)
                .publishPercentileHistogram()
                .register(registry);

        this.dbTimer = Timer.builder("axinger_db_query_duration_seconds")
                .description("数据库查询耗时 — 数据库 SQL 查询耗时分布")
                .tag("metric_type", "performance")
                .tag("unit", "seconds")
                .publishPercentiles(0.5, 0.95)
                .register(registry);

        // --- 分布摘要 ---
        this.orderAmountSummary = DistributionSummary.builder("axinger_order_amount_yuan")
                .description("订单金额分布 — 每笔订单的金额分布情况")
                .tag("metric_type", "business")
                .tag("unit", "yuan")
                .baseUnit("yuan")
                .publishPercentiles(0.5, 0.95)
                .register(registry);

        this.responseSizeSummary = DistributionSummary.builder("axinger_response_size_bytes")
                .description("响应体大小分布 — HTTP 响应体大小分布")
                .tag("metric_type", "performance")
                .tag("unit", "bytes")
                .baseUnit("bytes")
                .publishPercentiles(0.5, 0.95)
                .register(registry);
    }

    // ==================== 计数器方法 ====================

    /** 订单创建 +1 */
    public void incrementOrder() {
        orderCounter.increment();
    }

    /** 接口调用 +1 */
    public void incrementApiCall() {
        apiCallCounter.increment();
    }

    /** 登录 +1 */
    public void incrementLogin() {
        loginCounter.increment();
    }

    /** 错误 +1 */
    public void incrementError() {
        errorCounter.increment();
    }

    // ==================== 仪表盘方法 ====================

    /** 用户登录,在线人数 +1 */
    public void userLogin() {
        onlineUsers.incrementAndGet();
    }

    /** 用户登出,在线人数 -1 */
    public void userLogout() {
        onlineUsers.decrementAndGet();
    }

    /** 减少库存 */
    public void decreaseStock(int count) {
        stockCount.addAndGet(-count);
    }

    /** 增加库存 */
    public void increaseStock(int count) {
        stockCount.addAndGet(count);
    }

    /** 新增待处理订单 +1 */
    public void addPendingOrder() {
        pendingOrders.incrementAndGet();
    }

    /** 完成待处理订单 -1 */
    public void completePendingOrder() {
        pendingOrders.decrementAndGet();
    }

    // ==================== 计时器方法 ====================

    /** 记录接口耗时 */
    public void recordApiTime(Runnable task) {
        apiTimer.record(task);
    }

    /** 记录接口耗时 (毫秒) */
    public void recordApiTime(long millis) {
        apiTimer.record(millis, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    /** 记录数据库耗时 */
    public void recordDbTime(Runnable task) {
        dbTimer.record(task);
    }

    /** 记录数据库耗时 (毫秒) */
    public void recordDbTime(long millis) {
        dbTimer.record(millis, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    /** 获取 apiTimer 的 Sample (手动计时) */
    public Timer.Sample startTimer() {
        return Timer.start(registry);
    }

    /** 停止计时 */
    public void stopTimer(Timer.Sample sample) {
        sample.stop(apiTimer);
    }

    // ==================== 分布摘要方法 ====================

    /** 记录订单金额 */
    public void recordOrderAmount(double amount) {
        orderAmountSummary.record(amount);
    }

    /** 记录响应体大小 */
    public void recordResponseSize(long bytes) {
        responseSizeSummary.record(bytes);
    }
}
