package com.github.axinger.callback;

import com.github.axinger.cllback.B;
import com.github.axinger.cllback.Caller;
import com.github.axinger.cllback.MyCallInterface;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

/**
 * 回调（Callback）合并测试。
 * <p>
 * 合并来源：
 * <ul>
 *     <li>{@code CallBackTest} —— 接口回调：{@link Caller} 持有 {@link MyCallInterface}，
 *         由 {@link B} 实现回调 method()。</li>
 * </ul>
 * <p>
 * 支撑类保持原样在 {@code com.github.axinger.cllback} 包（注意拼写 typo 保留不变）：
 * {@code B.java}、{@code Caller.java}、{@code MyCallInterface.java}。本文件通过 import 引用它们。
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class CallbackTests {

    /**
     * 来源：CallBackTest#test
     * 接口回调：Caller 设置回调实现 B，触发 call() → B.method()。
     */
    @Test
    @Order(1)
    @DisplayName("接口回调：Caller 设置实现类 B 并触发回调")
    public void interfaceCallback() {

        Caller call = new Caller();
        call.setCallfuc(new B());
        call.call();
    }
}
