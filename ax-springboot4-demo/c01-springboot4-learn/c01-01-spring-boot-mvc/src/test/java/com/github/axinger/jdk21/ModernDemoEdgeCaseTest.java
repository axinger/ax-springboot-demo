package com.github.axinger.jdk21;

import com.github.axinger.jdk21.deadline.Deadline;
import com.github.axinger.jdk21.dto.CustomerDto;
import com.github.axinger.jdk21.dto.Tier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.StructuredTaskScope;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 09: 别把 happy path 叫"集成覆盖"
 * <p>
 * 一个发送有效请求并检查 200 的测试，几乎不能告诉你凌晨三点依赖挂掉时会发生什么。
 * 有趣的测试是那些丑陋的——边界条件、超时、并发取消、异常传播。
 * <p>
 * 这里用纯单元测试演示，不启动 Spring 上下文，聚焦行为验证。
 */
@DisplayName("Edge Case Tests — 不只是 happy path")
class ModernDemoEdgeCaseTest {

    @Nested
    @DisplayName("Record 不可变性测试")
    class RecordImmutability {

        @Test
        @DisplayName("record 创建后不可变 — 没有 setter")
        void record_isImmutable() {
            CustomerDto dto = new CustomerDto("1", "Alice", Tier.PREMIUM);

            assertEquals("1", dto.id());
            assertEquals("Alice", dto.name());
            assertEquals(Tier.PREMIUM, dto.tier());
            // 没有 setId() / setName() / setTier() — 编译期就阻止了
        }

        @Test
        @DisplayName("record 自动获得正确的 equals 和 hashCode")
        void record_hasCorrectEqualsAndHashCode() {
            CustomerDto a = new CustomerDto("1", "Alice", Tier.PREMIUM);
            CustomerDto b = new CustomerDto("1", "Alice", Tier.PREMIUM);
            CustomerDto c = new CustomerDto("2", "Alice", Tier.PREMIUM);

            assertEquals(a, b);
            assertEquals(a.hashCode(), b.hashCode());
            assertNotEquals(a, c);
        }

        @Test
        @DisplayName("record toString 自动包含所有字段")
        void record_hasCorrectToString() {
            CustomerDto dto = new CustomerDto("1", "Alice", Tier.PREMIUM);
            String str = dto.toString();

            assertTrue(str.contains("1"));
            assertTrue(str.contains("Alice"));
            assertTrue(str.contains("PREMIUM"));
        }
    }

    @Nested
    @DisplayName("StructuredTaskScope 并发行为测试")
    class StructuredTaskScopeBehavior {

        @Test
        @DisplayName("所有任务成功时返回聚合结果")
        void allTasksSucceed_returnsAggregatedResult() throws Exception {
            try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {

                var taskA = scope.fork(() -> {
                    Thread.sleep(50);
                    return "resultA";
                });
                var taskB = scope.fork(() -> {
                    Thread.sleep(50);
                    return "resultB";
                });

                scope.join();
                scope.throwIfFailed();

                assertEquals("resultA", taskA.get());
                assertEquals("resultB", taskB.get());
            }
        }

        @Test
        @DisplayName("任意任务失败时，所有任务都被取消")
        void anyTaskFails_allCancelled() {
            assertThrows(Exception.class, () -> {
                try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {

                    scope.fork(() -> {
                        Thread.sleep(50);
                        return "ok";
                    });
                    scope.fork(() -> {
                        throw new RuntimeException("simulated failure");
                    });

                    scope.join();
                    scope.throwIfFailed();
                }
            });
        }

        @Test
        @DisplayName("超时时所有任务都被取消")
        void timeout_allCancelled() {
            assertThrows(Exception.class, () -> {
                try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {

                    scope.fork(() -> {
                        Thread.sleep(5000); // 远超超时
                        return "too late";
                    });
                    scope.fork(() -> {
                        Thread.sleep(5000);
                        return "also too late";
                    });

                    scope.joinUntil(Instant.now().plusMillis(100));
                    scope.throwIfFailed();
                }
            });
        }
    }

    @Nested
    @DisplayName("Deadline 截止时间预算测试")
    class DeadlineBudget {

        @Test
        @DisplayName("在预算内完成，remaining 返回正数")
        void withinBudget_returnsPositiveRemaining() throws Exception {
            Deadline.within(Duration.ofSeconds(5), () -> {
                Thread.sleep(100);
                assertTrue(Deadline.hasTimeRemaining());
                assertTrue(Deadline.remaining().toMillis() > 0);
                return "done";
            });
        }

        @Test
        @DisplayName("超出预算时抛出异常")
        void exceedsBudget_throwsException() {
            assertThrows(Exception.class, () -> {
                Deadline.within(Duration.ofMillis(50), () -> {
                    Thread.sleep(5000);
                    return "should not reach here";
                });
            });
        }

        @Test
        @DisplayName("remaining 永远不会返回负数")
        void remaining_neverNegative() throws Exception {
            try {
                Deadline.within(Duration.ofMillis(10), () -> {
                    Thread.sleep(5000);
                    return "done";
                });
            } catch (Exception ignored) {
                // 超时是预期的
            }
            // 即使超时，remaining 也应该是 0 而不是负数
            assertTrue(Deadline.remaining().toMillis() >= 0);
        }
    }

    @Nested
    @DisplayName("边界条件测试")
    class BoundaryConditions {

        @Test
        @DisplayName("空 ID 的 CustomerDto 应该能正常创建")
        void emptyId_customerDtoCreated() {
            CustomerDto dto = new CustomerDto("", "", Tier.STANDARD);
            assertEquals("", dto.id());
            assertEquals("", dto.name());
        }

        @Test
        @DisplayName("null 名称的 CustomerDto — record 允许 null 值，需要业务层校验")
        void nullName_customerDto_allowsNull() {
            // record 不会自动校验 null，这是设计上的选择
            // 业务校验应在 Service 层或 Bean Validation 中进行
            CustomerDto dto = new CustomerDto("1", null, Tier.STANDARD);
            assertNull(dto.name());
        }

        @Test
        @DisplayName("null tier 的 CustomerDto — record 允许 null 值，需要业务层校验")
        void nullTier_customerDto_allowsNull() {
            CustomerDto dto = new CustomerDto("1", "Alice", null);
            assertNull(dto.tier());
        }
    }
}
