package com.github.axinger.service.manual;

import com.github.axinger.domain.Person;
import com.github.axinger.domain.SysAnimalEntity;
import com.github.axinger.mapper.PersonMapper;
import com.github.axinger.mapper.SysAnimalMapper;
import com.github.axinger.service.PersonService;
import com.github.axinger.service.SysAnimalService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StopWatch;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 多线程 SQL 场景演示服务
 *
 * 专注于<b>数据库 SQL 级别</b>的多线程并发场景演示，
 * 展示 MySQL InnoDB 行锁、死锁检测、悲观锁等机制。
 *
 * 演示场景总览：
 * 1. concurrentUpdateSameRow - 并发更新同一行（行锁竞争）
 * 2. deadlockDemo             - 死锁演示（MySQL 自动检测回滚）
 * 3. pessimisticLockDemo      - SELECT FOR UPDATE 悲观锁
 * 4. pessimisticLockMultiThreadDemo - 多线程同锁一行（串行等待）
 * 5. readWriteConcurrent      - 读写并发（MVCC 快照读不加锁）
 * 6. mixedReadWrite           - 批量读写混合（3写+3读+4混合）
 * 7. countDownLatchDemo       - CountDownLatch 同步并发启动
 * 8. lockWaitTimeoutDemo      - 锁等待超时（innodb_lock_wait_timeout）
 */
@Slf4j
@Service
public class MultiThreadSqlDemoService {

    @Autowired
    private Executor executor;

    @Autowired
    private PersonService personService;

    @Autowired
    private SysAnimalService sysAnimalService;

    @Autowired
    private PersonMapper personMapper;

    @Autowired
    private SysAnimalMapper sysAnimalMapper;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    // ========================================================================
    // 场景 1：并发更新同一行 — 行锁竞争
    // ========================================================================

    /**
     * 多个线程同时 UPDATE t_person 表中<b>同一行</b>的 age 字段。
     *
     * 原理：InnoDB 行锁竞争。
     * 同一行只能由一个事务持有排他锁（X Lock），其他事务的 UPDATE 会被阻塞等待。
     * 第一个获取锁的线程先执行提交释放锁，后续线程依次获取锁并执行。
     *
     * 预期：5 个线程串行执行，总耗时约 5 秒（每个线程休眠 1 秒 + UPDATE），
     * 最终的 age 值由最后获得锁的线程决定。
     */
    public void concurrentUpdateSameRow(Long rowId) {
        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        List<CompletableFuture<String>> futures = new ArrayList<>();
        AtomicInteger counter = new AtomicInteger(0);

        for (int i = 0; i < 5; i++) {
            final int threadNum = i;
            final int newValue = 100 + i;
            futures.add(CompletableFuture.supplyAsync(() -> transactionTemplate.execute(status -> {
                try {
                    // 模拟业务逻辑处理
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                // UPDATE 尝试获取行锁，如被占用则阻塞等待
                int affected = personMapper.updateAgeById(rowId, newValue);
                log.info(">> [线程{}] 更新 id={} age={}, 影响={}", threadNum, rowId, newValue, affected);
                return "线程" + threadNum + "完成age=" + newValue;
            }), executor));
        }

        futures.forEach(f -> {
            try { log.info(">> 结果：{}", f.get(60, TimeUnit.SECONDS)); }
            catch (Exception e) { log.error(">> 线程异常：{}", e.getMessage()); }
        });

        stopWatch.stop();
        log.info(">> 并发更新同一行总耗时={}秒", stopWatch.getTotalTimeSeconds());

        Person result = personMapper.selectById(rowId);
        log.info(">> 最终结果：{}", result);
    }

    // ========================================================================
    // 场景 2：死锁演示
    // ========================================================================

    /**
     * 死锁演示：经典交叉锁顺序导致循环等待。
     *
     * 死锁产生的四个必要条件：
     * 1. 互斥：资源只能由一个事务占用
     * 2. 持有并等待：事务已持有锁同时等待其他锁
     * 3. 不可抢占：锁只能由持有者释放
     * 4. 循环等待：事务间形成等待环路
     *
     * 时序：
     *   线程A: BEGIN -> UPDATE id=1 -> (等待2秒) -> UPDATE id=2 (等待锁2...)
     *   线程B: BEGIN -> UPDATE id=2 -> (等待2秒) -> UPDATE id=1 (等待锁1...)
     *   两个线程各自持有对方需要的锁 -> 循环等待 -> 死锁！
     *
     * MySQL 应对：InnoDB 等待图自动检测死锁，选择代价较小的事务回滚。
     */
    public void deadlockDemo() {
        log.info("=== 死锁演示开始 ===");

        CompletableFuture<String> futureA = CompletableFuture.supplyAsync(() -> transactionTemplate.execute(status -> {
            try {
                log.info(">> [线程A] 开始事务，先锁 id=1");
                personMapper.updateAgeById(1L, 111);
                log.info(">> [线程A] 已锁 id=1, age=111");
                Thread.sleep(2000); // 等线程B获取 id=2 的锁
                log.info(">> [线程A] 尝试锁 id=2...");
                personMapper.updateAgeById(2L, 222);
                log.info(">> [线程A] 提交！");
                return "线程A提交成功";
            } catch (Exception e) {
                log.error(">> [线程A] 异常：{}", e.getMessage());
                return "线程A失败：" + e.getMessage();
            }
        }), executor);

        CompletableFuture<String> futureB = CompletableFuture.supplyAsync(() -> transactionTemplate.execute(status -> {
            try {
                log.info(">> [线程B] 开始事务，先锁 id=2（与A相反）");
                personMapper.updateAgeById(2L, 333);
                log.info(">> [线程B] 已锁 id=2, age=333");
                Thread.sleep(2000);
                log.info(">> [线程B] 尝试锁 id=1...");
                personMapper.updateAgeById(1L, 444);
                log.info(">> [线程B] 提交！");
                return "线程B提交成功";
            } catch (Exception e) {
                log.error(">> [线程B] 异常：{}", e.getMessage());
                return "线程B失败：" + e.getMessage();
            }
        }), executor);

        try {
            log.info(">> 线程A结果：{}", futureA.get(30, TimeUnit.SECONDS));
            log.info(">> 线程B结果：{}", futureB.get(30, TimeUnit.SECONDS));
        } catch (Exception e) {
            log.error(">> 死锁演示异常：{}", e.getMessage());
        }
        log.info("=== 死锁演示结束 ===");
    }

    // ========================================================================
    // 场景 3：悲观锁 SELECT FOR UPDATE
    // ========================================================================

    /**
     * 演示悲观锁 SELECT FOR UPDATE 的使用。
     *
     * SELECT FOR UPDATE 会在匹配的行上加排他锁，其他事务对该行的
     * UPDATE/DELETE 都会被阻塞，直到当前事务提交。
     *
     * 注意：必须在事务内使用，否则锁立即释放。
     *
     * @param rowId 要锁定的行 ID
     */
    @Transactional
    public void pessimisticLockDemo(Long rowId) {
        log.info("=== 悲观锁演示开始 id={} ===", rowId);

        // SELECT FOR UPDATE 加排他锁
        SysAnimalEntity locked = sysAnimalMapper.selectForUpdate(rowId);
        if (locked == null) {
            log.error(">> 行 id={} 不存在", rowId);
            return;
        }
        log.info(">> [悲观锁] 获取锁：{}", locked.getName());

        // 模拟业务处理（此时该行被锁，其他事务 UPDATE 会阻塞）
        try {
            Thread.sleep(3000);
            log.info(">> [悲观锁] 3秒处理中...（其他事务 UPDATE 会在此阻塞）");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        sysAnimalMapper.updateNameById(rowId, locked.getName() + "-locked");
        log.info(">> [悲观锁] 更新完成，事务提交释放锁");
    }

    /**
     * 多线程同时尝试用 SELECT FOR UPDATE 锁定<b>同一行</b>。
     *
     * 效果：4 个线程按顺序逐个获取锁并执行（逐个释放、逐个获取），
     * 通过日志时间戳可以观察到串行等待的过程。
     */
    public void pessimisticLockMultiThreadDemo(Long rowId) {
        List<CompletableFuture<String>> futures = new ArrayList<>();

        for (int i = 0; i < 4; i++) {
            final int threadNum = i;
            futures.add(CompletableFuture.supplyAsync(() -> transactionTemplate.execute(status -> {
                SysAnimalEntity locked = sysAnimalMapper.selectForUpdate(rowId);
                if (locked == null) return "线程" + threadNum + ": 行不存在";
                log.info(">> [悲观锁-线程{}] 获得锁", threadNum);
                try { Thread.sleep(2000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                int newAge = locked.getAge() + 1;
                sysAnimalMapper.updateAgeById(rowId, newAge);
                log.info(">> [悲观锁-线程{}] age {} -> {}, 释放锁", threadNum, locked.getAge(), newAge);
                return "线程" + threadNum + "完成";
            }), executor));
        }

        futures.forEach(f -> {
            try { log.info(">> {}", f.get(60, TimeUnit.SECONDS)); }
            catch (Exception e) { log.error(">> {}", e.getMessage()); }
        });
        log.info(">> 悲观锁多线程演示结束");
    }

    // ========================================================================
    // 场景 4：读写并发 — MVCC 快照读不加锁
    // ========================================================================

    /**
     * 演示读写并发：一个线程 UPDATE，另一个线程 SELECT。
     *
     * InnoDB MVCC 机制：
     * - 普通 SELECT（快照读）：不加锁，读取一致性快照
     * - SELECT FOR UPDATE（当前读）：加锁
     *
     * 在 REPEATABLE READ 下，事务内所有快照读基于第一次 SELECT 时的快照，
     * 因此看不到其他事务的提交（即使已提交）。
     */
    public void readWriteConcurrent() {
        final Long rowId = 1L;

        // 读线程：普通 SELECT（快照读，不加锁）
        CompletableFuture<String> readFuture = CompletableFuture.supplyAsync(() -> {
            Person p = personMapper.selectById(rowId);
            String msg = String.format("读线程[%s] 快照读: name=%s, age=%d",
                    Thread.currentThread().getName(), p.getName(), p.getAge());
            log.info(">> {}", msg);
            return msg;
        }, executor);

        // 写线程：UPDATE
        CompletableFuture<String> writeFuture = CompletableFuture.supplyAsync(() ->
                transactionTemplate.execute(status -> {
                    log.info(">> 写线程开始事务");
                    try { Thread.sleep(3000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                    personMapper.updateNameById(rowId, "updated_by_thread");
                    log.info(">> 写线程更新完成，提交");
                    return "写线程完成";
                }), executor);

        try {
            log.info(">> 读线程结果：{}", readFuture.get(60, TimeUnit.SECONDS));
            log.info(">> 写线程结果：{}", writeFuture.get(60, TimeUnit.SECONDS));
        } catch (Exception e) {
            log.error(">> 读写并发异常：{}", e.getMessage());
        }
        log.info("=== 读写并发演示结束 ===");
    }

    // ========================================================================
    // 场景 5：批量读写混合
    // ========================================================================

    /**
     * 多线程混合读写：3 个写线程 + 3 个读线程 + 4 个混合线程（先读后写）。
     *
     * 写线程：更新 t_person.age
     * 读线程：SELECT t_person 数据
     * 混合线程：先 SELECT 再 UPDATE（模拟真实业务中的读后写场景）
     */
    public void mixedReadWrite() {
        final Long rowId = 1L;
        List<CompletableFuture<String>> futures = new ArrayList<>();
        AtomicInteger readCount = new AtomicInteger(0);
        AtomicInteger writeCount = new AtomicInteger(0);

        // 3 个写线程
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            futures.add(CompletableFuture.supplyAsync(() -> transactionTemplate.execute(status -> {
                personMapper.updateAgeById(rowId, 100 + idx);
                log.info(">> [写线程{}] 更新age={}, 完成第{}次写", idx, 100 + idx, writeCount.incrementAndGet());
                return "写" + idx + "完成";
            }), executor));
        }

        // 3 个读线程：MyBatis-Plus SELECT 不会加锁
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            futures.add(CompletableFuture.supplyAsync(() -> {
                Person p = personMapper.selectById(rowId);
                log.info(">> [读线程{}] 读取age={}, 完成第{}次读", idx, p.getAge(), readCount.incrementAndGet());
                return "读" + idx + "完成";
            }, executor));
        }

        // 4 个混合线程：先读后写（模拟业务中读后写的典型场景）
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            futures.add(CompletableFuture.supplyAsync(() -> transactionTemplate.execute(status -> {
                // 先读取（快照读）
                Person p = personMapper.selectById(rowId);
                Integer currentAge = p.getAge();
                // 模拟业务处理
                try { Thread.sleep(500); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                // 后写入
                personMapper.updateAgeById(rowId, currentAge + 1);
                log.info(">> [混合线程{}] 读取age={}, 更新为={}", idx, currentAge, currentAge + 1);
                return "混合" + idx + "完成";
            }), executor));
        }

        // 等待所有线程完成
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[]{})).join();

        Person result = personMapper.selectById(rowId);
        log.info(">> 混合读写最终结果：{}", result);
        log.info("=== 批量读写混合演示结束（读{}次写{}次） ===", readCount.get(), writeCount.get());
    }

    // ========================================================================
    // 场景 6：CountDownLatch 同步并发启动
    // ========================================================================

    /**
     * 使用 {@link CountDownLatch} 让所有线程<b>同时开始</b>执行，制造最大并发冲突。
     *
     * <h3>CountDownLatch 原理</h3>
     * <p>CountDownLatch 是一个同步辅助工具：</p>
     * <ul>
     *   <li>创建时指定计数 N</li>
     *   <li>每个线程启动后调用 {@code latch.await()} 等待（阻塞）</li>
     *   <li>主线程调用 {@code latch.countDown()} N 次后，所有等待的线程<b>同时</b>放行</li>
     *   <li>这样可以确保所有线程尽可能在同一时刻争抢数据库行锁</li>
     * </ul>
     *
     * <h3>与不用的区别</h3>
     * <p>不用 CountDownLatch 时：线程按提交到线程池的顺序逐个启动，先提交的线程可能
     * 先获得锁，后提交的线程串行等待。"并发冲突"不明显。</p>
     * <p>使用 CountDownLatch 时：所有线程几乎同时启动并争抢锁，
     * 数据库的行锁竞争更激烈，更容易观察到锁等待现象。</p>
     */
    public void countDownLatchDemo() {
        final Long rowId = 1L;
        final int threadCount = 10;

        // 创建 CountDownLatch：计数 1，主线程 countDown 后所有子线程同时放行
        CountDownLatch startLatch = new CountDownLatch(1);
        List<CompletableFuture<String>> futures = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            final int threadNum = i;
            futures.add(CompletableFuture.supplyAsync(() -> {
                try {
                    // 子线程就绪后等待 startLatch，不执行后续逻辑
                    log.info(">> [线程{}] 就绪，等待并发启动信号...", threadNum);
                    startLatch.await();

                    // 收到信号后立即执行（所有线程几乎同时执行到这里）
                    return transactionTemplate.execute(status -> {
                        int affected = personMapper.updateAgeById(rowId, 500 + threadNum);
                        log.info(">> [线程{}] 执行UPDATE, age={}, 影响={}",
                                threadNum, 500 + threadNum, affected);
                        return "线程" + threadNum + "完成";
                    });
                } catch (Exception e) {
                    log.error(">> [线程{}] 异常：{}", threadNum, e.getMessage());
                    return "线程" + threadNum + "失败";
                }
            }, executor));
        }

        // 主线程短暂延迟后发出启动信号
        try {
            Thread.sleep(500); // 给所有子线程足够时间进入 await 状态
            log.info("=== 发出并发启动信号！{}个线程同时开始争抢行锁 ===", threadCount);
            startLatch.countDown();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // 等待所有线程完成
        futures.forEach(f -> {
            try { log.info(">> {}", f.get(60, TimeUnit.SECONDS)); }
            catch (Exception e) { log.error(">> {}", e.getMessage()); }
        });

        Person result = personMapper.selectById(rowId);
        log.info(">> CountDownLatch 并发演示结束，最终age={}", result.getAge());
    }

    // ========================================================================
    // 场景 7：锁等待超时
    // ========================================================================

    /**
     * 演示<b>锁等待超时</b>（innodb_lock_wait_timeout）。
     *
     * <h3>innodb_lock_wait_timeout 参数</h3>
     * <ul>
     *   <li>默认值：50 秒</li>
     *   <li>含义：事务等待行锁的最长时间，超时后抛出异常</li>
     *   <li>可动态修改：SET innodb_lock_wait_timeout = 5;</li>
     * </ul>
     *
     * <h3>行为</h3>
     * <p>线程 A 先开启事务并锁定某一行，然后长时间不提交（如 60 秒）。
     * 线程 B 尝试更新该行，等待 {@code innodb_lock_wait_timeout} 秒后超时，
     * 抛出 {@code Lock wait timeout exceeded} 异常。</p>
     *
     * <p>注意：需要将 innodb_lock_wait_timeout 设置为较小值（如 5 秒）才能快速看到效果。</p>
     */
    public void lockWaitTimeoutDemo() {
        final Long rowId = 1L;

        // 线程 A：获取锁并长时间不提交
        CompletableFuture<Void> threadA = CompletableFuture.runAsync(() -> {
            TransactionStatus status = transactionManager.getTransaction(new DefaultTransactionDefinition());
            try {
                log.info(">> [线程A] 开始事务，锁定 id={}", rowId);
                personMapper.updateAgeById(rowId, 999);
                log.info(">> [线程A] 已锁 id={}，休眠30秒不提交（模拟长时间事务）", rowId);
                Thread.sleep(30000);
                transactionManager.commit(status);
                log.info(">> [线程A] 提交，释放锁");
            } catch (Exception e) {
                log.info(">> [线程A] 异常回滚释放锁：{}", e.getMessage());
                transactionManager.rollback(status);
            }
        }, executor);

        // 等待线程 A 获取锁
        try { Thread.sleep(2000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }

        // 线程 B：尝试获取同一行的锁，预期超时
        CompletableFuture<Void> threadB = CompletableFuture.runAsync(() -> {
            TransactionStatus status = transactionManager.getTransaction(new DefaultTransactionDefinition());
            try {
                log.info(">> [线程B] 开始事务，尝试更新 id={}（可能等待或超时）", rowId);
                StopWatch sw = new StopWatch();
                sw.start();
                personMapper.updateAgeById(rowId, 888);
                sw.stop();
                transactionManager.commit(status);
                log.info(">> [线程B] 更新成功，等待耗时={}秒", sw.getTotalTimeSeconds());
            } catch (Exception e) {
                log.error(">> [线程B] 锁等待超时！异常：{}", e.getMessage());
                transactionManager.rollback(status);
            }
        }, executor);

        try {
            threadA.get(60, TimeUnit.SECONDS);
            threadB.get(60, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.error(">> 锁等待超时演示异常：{}", e.getMessage());
        }
        log.info("=== 锁等待超时演示结束 ===");
    }
}
