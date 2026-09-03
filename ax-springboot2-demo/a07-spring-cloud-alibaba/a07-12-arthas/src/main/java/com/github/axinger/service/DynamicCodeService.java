package com.github.axinger.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 动态代码修改演示服务
 * <p>
 * 本类的方法专门设计为可通过 Arthas 在运行时被修改（热更新）。
 * 核心工作流：
 * </p>
 * <ol>
 *     <li>{@code jad} 反编译，获取当前源码</li>
 *     <li>修改源码，写入磁盘</li>
 *     <li>{@code mc} 内存编译，生成字节码</li>
 *     <li>{@code redefine} 或 {@code retransform} 加载新字节码</li>
 * </ol>
 * <p>
 * <b>注意</b>：{@code redefine} 直接替换类定义，修改后不可恢复（除非重新 redefine 原始类）；
 * {@code retransform} 通过 Java Instrumentation 修改，可叠加多次，也可通过删除 retransform 记录恢复原始类。
 * </p>
 *
 * @author xing
 * @see <a href="https://arthas.aliyun.com/doc/redefine.html">redefine 文档</a>
 * @see <a href="https://arthas.aliyun.com/doc/retransform.html">retransform 文档</a>
 * @see <a href="https://arthas.aliyun.com/doc/mc.html">mc 文档</a>
 */
@Service
public class DynamicCodeService {

    private static final Logger log = LoggerFactory.getLogger(DynamicCodeService.class);

    // ==================== Demo 1: 修改返回值 ====================

    /**
     * 打招呼方法 - 原始版本返回简单问候
     * <p>
     * 可通过 redefine 修改为：添加时间戳、改变问候语、增加日志等
     * </p>
     * <p>
     * <b>方式一：手动编辑（vim）</b>
     * <pre>
     * # 步骤 1: 反编译获取源码
     * jad --source-only com.github.axinger.service.DynamicCodeService > /tmp/DynamicCodeService.java
     *
     * # 步骤 2: 手动编辑修改 greet 方法体
     * vim /tmp/DynamicCodeService.java
     * # 将: return "Hello, " + name + "!";
     * # 改为:
     * #   String timestamp = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
     * #   log.info("[热更新] greet 调用, name={}, time={}", name, timestamp);
     * #   return "Hello, " + name + "! 当前时间: " + timestamp;
     *
     * # 步骤 3: 内存编译
     * mc -d /tmp /tmp/DynamicCodeService.java
     *
     * # 步骤 4: 加载新字节码
     * redefine /tmp/com/github/axinger/service/DynamicCodeService.class
     *
     * # 步骤 5: 验证
     * curl "http://localhost:8080/dynamic/greet?name=Arthas"
     * </pre>
     * <p>
     * <b>方式二：sed 自动替换（无需打开编辑器）</b>
     * <pre>
     * # 步骤 1: 反编译
     * jad --source-only com.github.axinger.service.DynamicCodeService > /tmp/DynamicCodeService.java
     *
     * # 步骤 2: sed 替换（将单行返回改为多行，添加时间戳）
     * sed -i '/public String greet/,/^    }/c\
     *     public String greet(String name) {\
     *         String timestamp = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());\
     *         log.info("[热更新] greet 调用, name={}, time={}", name, timestamp);\
     *         return "Hello, " + name + "! 当前时间: " + timestamp;\
     *     }' /tmp/DynamicCodeService.java
     *
     * # 步骤 3: 编译
     * mc -d /tmp /tmp/DynamicCodeService.java
     *
     * # 步骤 4: 加载
     * redefine /tmp/com/github/axinger/service/DynamicCodeService.class
     *
     * # 步骤 5: 验证
     * curl "http://localhost:8080/dynamic/greet?name=Arthas"
     * </pre>
     * <p>
     * <b>方式三：retransform 方式（可恢复原始类）</b>
     * <pre>
     * # 步骤 1-3 同方式一或方式二
     *
     * # 步骤 4: 查看 classloader hash
     * sc -d com.github.axinger.service.DynamicCodeService
     *
     * # 步骤 5: 使用 retransform 加载（-c 后跟 classloader hash）
     * retransform -c 3d4e5f6d /tmp/com/github/axinger/service/DynamicCodeService.class
     *
     * # 步骤 6: 恢复原始类
     * retransform -l                          # 查看记录，获取 index
     * retransform --delete &lt;index&gt;             # 删除指定记录恢复原始
     * retransform --reset                     # 恢复所有 retransform 修改
     * </pre>
     */
    public String greet(String name) {
        return "Hello, " + name + "!";
    }

    // ==================== Demo 2: 修复计算 Bug ====================

    /**
     * 计算方法 - 原始版本执行加法
     * <p>
     * 假设这是一个 Bug：业务要求乘法，但开发误写为加法。
     * 可通过 redefine 在运行时修复，无需重启。
     * </p>
     * <p>
     * <b>方式一：手动编辑（vim）</b>
     * <pre>
     * # 步骤 1: 反编译
     * jad --source-only com.github.axinger.service.DynamicCodeService > /tmp/DynamicCodeService.java
     *
     * # 步骤 2: 手动编辑修改 calculate 方法体
     * vim /tmp/DynamicCodeService.java
     * # 将: return a + b;
     * # 改为: return a * b;
     *
     * # 步骤 3: 编译
     * mc -d /tmp /tmp/DynamicCodeService.java
     *
     * # 步骤 4: 加载
     * redefine /tmp/com/github/axinger/service/DynamicCodeService.class
     *
     * # 步骤 5: 验证（6*7 应返回 42，而非 13）
     * curl "http://localhost:8080/dynamic/calculate?a=6&b=7"
     * </pre>
     * <p>
     * <b>方式二：sed 自动替换</b>
     * <pre>
     * # 步骤 1: 反编译
     * jad --source-only com.github.axinger.service.DynamicCodeService > /tmp/DynamicCodeService.java
     *
     * # 步骤 2: sed 替换（加法 → 乘法）
     * sed -i 's/return a + b;/return a * b;/' /tmp/DynamicCodeService.java
     *
     * # 步骤 3: 编译
     * mc -d /tmp /tmp/DynamicCodeService.java
     *
     * # 步骤 4: 加载
     * redefine /tmp/com/github/axinger/service/DynamicCodeService.class
     *
     * # 步骤 5: 验证
     * curl "http://localhost:8080/dynamic/calculate?a=6&b=7"
     * </pre>
     * <p>
     * <b>方式三：使用预置补丁（最方便，无需手动修改）</b>
     * <pre>
     * # 直接使用项目 patches/ 目录中的预置补丁
     * mc -d /tmp /tmp/CalculatePatch.java
     * redefine /tmp/com/github/axinger/service/DynamicCodeService.class
     *
     * # 验证
     * curl "http://localhost:8080/dynamic/calculate?a=6&b=7"
     * </pre>
     */
    public int calculate(int a, int b) {
        return a + b;
    }

    // ==================== Demo 3: 增加日志 ====================

    /**
     * 订单处理方法 - 原始版本无日志
     * <p>
     * 可通过 redefine 添加详细日志，排查线上问题
     * </p>
     * <p>
     * <b>方式一：手动编辑（vim）</b>
     * <pre>
     * # 步骤 1: 反编译
     * jad --source-only com.github.axinger.service.DynamicCodeService > /tmp/DynamicCodeService.java
     *
     * # 步骤 2: 手动编辑，在 processOrder 方法中添加日志
     * vim /tmp/DynamicCodeService.java
     * # 在方法入口添加:
     * #   log.info("[热更新] 开始处理订单, orderId={}, amount={}", orderId, amount);
     * # 在 return 前添加:
     * #   result.put("processedAt", new java.util.Date().toString());
     * #   log.info("[热更新] 订单处理完成, result={}", result);
     *
     * # 步骤 3: 编译
     * mc -d /tmp /tmp/DynamicCodeService.java
     *
     * # 步骤 4: 加载
     * redefine /tmp/com/github/axinger/service/DynamicCodeService.class
     *
     * # 步骤 5: 验证（观察控制台日志输出）
     * curl "http://localhost:8080/dynamic/processOrder?orderId=ORD-001&amount=199.99"
     * </pre>
     * <p>
     * <b>方式二：sed 自动替换</b>
     * <pre>
     * # 步骤 1: 反编译
     * jad --source-only com.github.axinger.service.DynamicCodeService > /tmp/DynamicCodeService.java
     *
     * # 步骤 2: sed 在方法入口插入日志
     * sed -i '/public Map.*processOrder/a\        log.info("[热更新] 开始处理订单, orderId={}, amount={}", orderId, amount);' /tmp/DynamicCodeService.java
     *
     * # 步骤 3: sed 在 return 前插入日志
     * sed -i '/return result;/i\        result.put("processedAt", new java.util.Date().toString());\n        log.info("[热更新] 订单处理完成, result={}", result);' /tmp/DynamicCodeService.java
     *
     * # 步骤 4: 编译
     * mc -d /tmp /tmp/DynamicCodeService.java
     *
     * # 步骤 5: 加载
     * redefine /tmp/com/github/axinger/service/DynamicCodeService.class
     *
     * # 步骤 6: 验证
     * curl "http://localhost:8080/dynamic/processOrder?orderId=ORD-001&amount=199.99"
     * </pre>
     * <p>
     * <b>方式三：使用预置补丁</b>
     * <pre>
     * # 使用 AllInOnePatch.java（包含所有方法的日志增强）
     * mc -d /tmp /tmp/AllInOnePatch.java
     * redefine /tmp/com/github/axinger/service/DynamicCodeService.class
     *
     * # 验证
     * curl "http://localhost:8080/dynamic/processOrder?orderId=ORD-001&amount=199.99"
     * </pre>
     */
    public Map<String, Object> processOrder(String orderId, Double amount) {
        Map<String, Object> result = new HashMap<>();
        result.put("orderId", orderId);
        result.put("amount", amount);
        result.put("status", "PROCESSED");
        return result;
    }

    // ==================== Demo 4: 修改业务逻辑 ====================

    /**
     * 折扣计算 - 原始版本无折扣
     * <p>
     * 可通过 redefine 动态调整折扣策略
     * </p>
     * <p>
     * <b>方式一：手动编辑（vim）</b>
     * <pre>
     * # 步骤 1: 反编译
     * jad --source-only com.github.axinger.service.DynamicCodeService > /tmp/DynamicCodeService.java
     *
     * # 步骤 2: 手动编辑修改 calculateDiscount 方法体
     * vim /tmp/DynamicCodeService.java
     * # 将: return price;
     * # 改为:
     * #   double discountRate = 0.8;
     * #   double finalPrice = price * discountRate;
     * #   log.info("[热更新] 折扣: 原价={}, 折扣率={}, 最终价={}", price, discountRate, finalPrice);
     * #   return finalPrice;
     *
     * # 步骤 3: 编译
     * mc -d /tmp /tmp/DynamicCodeService.java
     *
     * # 步骤 4: 加载
     * redefine /tmp/com/github/axinger/service/DynamicCodeService.class
     *
     * # 步骤 5: 验证（100 元应返回 80.0）
     * curl "http://localhost:8080/dynamic/discount?price=100"
     * </pre>
     * <p>
     * <b>方式二：sed 自动替换</b>
     * <pre>
     * # 步骤 1: 反编译
     * jad --source-only com.github.axinger.service.DynamicCodeService > /tmp/DynamicCodeService.java
     *
     * # 步骤 2: sed 替换（无折扣 → 8 折）
     * sed -i '/public double calculateDiscount/,/^    }/c\
     *     public double calculateDiscount(double price) {\
     *         double discountRate = 0.8;\
     *         double finalPrice = price * discountRate;\
     *         log.info("[热更新] 折扣: 原价={}, 折扣率={}, 最终价={}", price, discountRate, finalPrice);\
     *         return finalPrice;\
     *     }' /tmp/DynamicCodeService.java
     *
     * # 步骤 3: 编译
     * mc -d /tmp /tmp/DynamicCodeService.java
     *
     * # 步骤 4: 加载
     * redefine /tmp/com/github/axinger/service/DynamicCodeService.class
     *
     * # 步骤 5: 验证
     * curl "http://localhost:8080/dynamic/discount?price=100"
     * </pre>
     * <p>
     * <b>方式三：使用预置补丁</b>
     * <pre>
     * mc -d /tmp /tmp/DiscountPatch.java
     * redefine /tmp/com/github/axinger/service/DynamicCodeService.class
     *
     * # 验证
     * curl "http://localhost:8080/dynamic/discount?price=100"
     * </pre>
     */
    public double calculateDiscount(double price) {
        // 原始逻辑：无折扣
        return price;
    }

    // ==================== Demo 5: 模拟线上 Bug ====================

    /**
     * 数据转换方法 - 原始版本有 Bug（空指针风险）
     * <p>
     * 可通过 redefine 添加空值检查
     * </p>
     * <p>
     * <b>方式一：手动编辑（vim）</b>
     * <pre>
     * # 步骤 1: 反编译
     * jad --source-only com.github.axinger.service.DynamicCodeService > /tmp/DynamicCodeService.java
     *
     * # 步骤 2: 手动编辑，在 transform 方法开头添加空值检查
     * vim /tmp/DynamicCodeService.java
     * # 在方法体最前面添加:
     * #   if (input == null || input.isEmpty()) {
     * #       log.warn("[热更新] transform 收到空输入，返回默认值");
     * #       return "DEFAULT_0";
     * #   }
     *
     * # 步骤 3: 编译
     * mc -d /tmp /tmp/DynamicCodeService.java
     *
     * # 步骤 4: 加载
     * redefine /tmp/com/github/axinger/service/DynamicCodeService.class
     *
     * # 步骤 5: 验证（不传 input 参数，应返回 DEFAULT_0 而非报错）
     * curl "http://localhost:8080/dynamic/transform"
     * </pre>
     * <p>
     * <b>方式二：sed 自动替换</b>
     * <pre>
     * # 步骤 1: 反编译
     * jad --source-only com.github.axinger.service.DynamicCodeService > /tmp/DynamicCodeService.java
     *
     * # 步骤 2: sed 在方法开头插入空值检查
     * sed -i '/public String transform/a\        if (input == null || input.isEmpty()) {\n            log.warn("[热更新] transform 收到空输入，返回默认值");\n            return "DEFAULT_0";\n        }' /tmp/DynamicCodeService.java
     *
     * # 步骤 3: 编译
     * mc -d /tmp /tmp/DynamicCodeService.java
     *
     * # 步骤 4: 加载
     * redefine /tmp/com/github/axinger/service/DynamicCodeService.class
     *
     * # 步骤 5: 验证
     * curl "http://localhost:8080/dynamic/transform"
     * </pre>
     * <p>
     * <b>方式三：使用预置补丁</b>
     * <pre>
     * mc -d /tmp /tmp/TransformPatch.java
     * redefine /tmp/com/github/axinger/service/DynamicCodeService.class
     *
     * # 验证
     * curl "http://localhost:8080/dynamic/transform"
     * </pre>
     */
    public String transform(String input) {
        return input.toUpperCase() + "_" + input.length();
    }
}
