package com.github.axinger.service.manual;

import com.github.axinger.domain.SysAnimalEntity;
import com.github.axinger.mapper.SysAnimalMapper;
import com.github.axinger.service.SysAnimalService;
import com.github.axinger.transaction.MultiplyThreadTransactionManager;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StopWatch;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * 多线程事务示例
 *
 * <p>演示在多线程环境下事务的各种场景，包括正确用法和常见陷阱：</p>
 * <ul>
 *   <li>{@link #multiThreadAnnotationFail()} - {@code @Transactional} 在多线程中
 *       无法跨线程传播（<b>陷阱演示，请勿在生产使用</b>）</li>
 *   <li>{@link #sqlSessionSharedConnection()} - SqlSession 共享连接手动事务控制
 *       （<b>线程不安全，仅供学习参考</b>）</li>
 *   <li>{@link #multiThreadTransactionManager()} -
 *       {@link MultiplyThreadTransactionManager} 统一事务管理（<b>正确方式</b>）</li>
 * </ul>
 *
 * <h3>核心结论</h3>
 * <table border="1">
 *   <tr><th>方式</th><th>是否回滚</th><th>原因</th></tr>
 *   <tr><td>@Transactional + 多线程</td><td>NO</td><td>Spring 事务基于 ThreadLocal，子线程不继承</td></tr>
 *   <tr><td>SqlSession 共享连接</td><td>理论 YES 实际 NO</td><td>SqlSession 不是线程安全对象，多线程共享连接导致状态混乱</td></tr>
 *   <tr><td>MultiplyThreadTransactionManager</td><td>YES</td><td>每个子线程独立事务，主线程统一 commit/rollback</td></tr>
 * </table>
 */
@Slf4j
@Service
public class MultiThreadTransactionService {

    /**
     * 业务线程池（从自定义的 executor-config-spring-boot-starter 注入）。
     *
     * <p>建议使用<b>隔离的业务线程池</b>而非全局 ForkJoinPool.commonPool()，
     * 避免多线程事务操作与其他异步任务竞争线程资源。</p>
     */
    @Autowired
    private Executor executor;

    /**
     * MyBatis 的 {@link SqlSessionFactory}，用于手动创建 {@link SqlSession}。
     *
     * <p>通常不建议直接操作 {@link SqlSessionFactory}，多数情况下使用
     * MyBatis-Plus 的 {@link com.baomidou.mybatisplus.extension.service.IService} 即可。
     * 这里主要用于演示底层手动事务控制。</p>
     */
    @Autowired
    private SqlSessionFactory sqlSessionFactory;

    /**
     * SysAnimal 基础服务（通过 MyBatis-Plus 通用 CRUD 操作，自动管理连接）。
     */
    @Autowired
    private SysAnimalService sysAnimalService;

    /**
     * SysAnimal 的 MyBatis Mapper 接口（直接操作 SQL）。
     * 用于需要绕过 Spring 事务管理直接操作数据库的场景。
     */
    @Autowired
    private SysAnimalMapper sysAnimalMapper;

    /**
     * 多线程事务管理器（自定义工具类）。
     *
     * <p>Spring 事务无法跨线程传播，{@link MultiplyThreadTransactionManager} 通过
     * 每个子线程独立开启事务 + 主线程统一协调 commit/rollback 的方式，
     * 实现了多线程事务的最终一致性。</p>
     */
    @Autowired
    private MultiplyThreadTransactionManager multiplyThreadTransactionManager;

    // ====================================================================
    // 1. @Transactional + 多线程 = 子线程不参与事务（WARNING: 事务不跨线程）
    //    ERROR-PRONE: 演示 @Transactional 在多线程中无效的陷阱
    // ====================================================================

    /**
     * 演示 {@code @Transactional} 在<b>多线程环境</b>下的失效问题。
     *
     * <h3>问题根源</h3>
     * <p>Spring 事务通过 ThreadLocal 绑定当前线程的数据库连接。
     * 主线程开启了事务并保存了数据库连接到自己的 ThreadLocal 中。
     * 但是，子线程通过 {@code CompletableFuture.runAsync(...)} 启动时，
     * 子线程有<b>独立</b>的 ThreadLocal 上下文，无法访问主线程的连接。</p>
     *
     * <p>因此，子线程调用 {@link SysAnimalMapper#insert} 时，
     * MyBatis-Plus 会从连接池中获取一个<b>新的</b>连接，
     * 该连接 autoCommit=true（每条 SQL 独立提交），
     * 与主线程的事务完全无关。</p>
     *
     * <h3>行为</h3>
     * <p>启动 10 个子线程并行插入 "跨线程失效-狗" 数据。
     * 每个子线程各自获取连接、自动提交，数据立即落库。
     * 即使主线程后续抛异常触发 rollback，也不会影响已经提交的数据。</p>
     *
     * <h3>预期结果</h3>
     * <p>10 条数据全部入库（无法被外层回滚），证明 {@code @Transactional} 跨线程无效。</p>
     *
     * <p><b>⚠️ 告诫：绝对不要在生产代码中使用这种模式！</b></p>
     */
    @org.springframework.transaction.annotation.Transactional
    public void multiThreadAnnotationFail() {
        // 用于等待所有子线程完成的 Future 列表
        List<CompletableFuture<Void>> futures = new ArrayList<>();

        // 启动多个子线程执行数据库插入操作
        for (int i = 0; i < 10; i++) {
            final int index = i;
            futures.add(CompletableFuture.runAsync(() -> {
                // 在子线程中执行 insert
                // 问题：这里的 insert 不受主线程 @Transactional 的保护！
                // 数据会立即自动提交，无法被回滚
                SysAnimalEntity entity = new SysAnimalEntity();
                entity.setName("跨线程失效-狗" + index);
                sysAnimalMapper.insert(entity);
            }, executor));
        }

        // 等待所有子线程执行完毕
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        // 到此，10 条数据已全部各自入库，外层 @Transactional 形同虚设
        log.warn(">>> 子线程数据已全部各自提交（无法回滚！）");
    }

    // ====================================================================
    // 2. SqlSession 共享连接手动控制（WARNING: 线程不安全）
    //    DEMO-ONLY: 底层原理演示，请勿在生产使用
    // ====================================================================

    /**
     * 多线程共享同一个 {@link SqlSession} 的手动事务控制。
     *
     * <h3>原理</h3>
     * <p>手动打开一个 {@link SqlSession}（autoCommit=false），
     * 然后让所有子线程共享这个 SqlSession 执行数据库操作。
     * 最后统一 commit 或 rollback。</p>
     *
     * <h3>为什么这很危险？</h3>
     * <p>{@link SqlSession} <b>不是线程安全</b>的对象：</p>
     * <ul>
     *   <li>其内部维护了 {@code connection}、{@code dirty}、{@code cursorList} 等非线程安全状态</li>
     *   <li>多个子线程同时调用 {@code sqlSession.getMapper().insert()} 时，
     *       会并发操作同一个数据库连接，可能导致数据错乱或连接异常</li>
     *   <li>即使操作成功了，也可能因为 MyBatis 内部缓存状态不一致导致后续问题</li>
     * </ul>
     *
     * <h3>行为</h3>
     * <p>打开一个手动提交的 SqlSession，启动 20 个子线程各自调用此 SqlSession 插入数据。
     * 第 18 个子线程抛出异常触发 rollback。</p>
     *
     * <p><b>⚠️ 此方法仅供学习理解原理，严禁用于生产环境！</b></p>
     *
     * @throws SQLException 获取数据库连接异常时抛出
     */
    public void sqlSessionSharedConnection() throws SQLException {
        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        // 打开一个手动提交（autoCommit=false）的 SqlSession
        // 注意：这个 SqlSession 实例是线程不安全的！
        SqlSession sqlSession = sqlSessionFactory.openSession(false);

        try {
            // 禁用连接的自动提交（closeSession 参数 false 已设置，再显式调用确保不自动提交）
            sqlSession.getConnection().setAutoCommit(false);

            // 启动多个子线程共享此 SqlSession
            List<CompletableFuture<Void>> futureList = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                int finalI = i;
                futureList.add(CompletableFuture.runAsync(() -> {
                    try {
                        // 危险：多线程共享同一个 SqlSession 实例
                        SysAnimalMapper mapper = sqlSession.getMapper(SysAnimalMapper.class);
                        SysAnimalEntity entity = new SysAnimalEntity();
                        entity.setName("共享SqlSession-狗" + finalI);
                        if (finalI == 18) {
                            throw new RuntimeException("模拟第18条失败！");
                        }
                        mapper.insert(entity);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }, executor));
            }

            // 等待所有子线程执行完毕
            CompletableFuture.allOf(futureList.toArray(new CompletableFuture[0])).join();

            // 全部成功 → 提交
            sqlSession.commit();
            stopWatch.stop();
            log.info(">>> 共享SqlSession 成功，耗时={}秒", stopWatch.getTotalTimeSeconds());

        } catch (Exception e) {
            // 异常 → 回滚（注意：由于并发问题，回滚可能不完全）
            log.error(">>> SqlSession rollback：{}", e.getMessage());
            sqlSession.rollback();
            stopWatch.stop();
            log.info(">>> 共享SqlSession 异常，耗时={}秒", stopWatch.getTotalTimeSeconds());
        } finally {
            // 关闭 SqlSession，释放连接
            sqlSession.close();
        }
    }

    // ====================================================================
    // 3. MultiplyThreadTransactionManager 多线程事务管理（RECOMMENDED: 正确方式）
    // ====================================================================

    /**
     * 使用 {@link MultiplyThreadTransactionManager} 实现多线程事务一致性。
     *
     * <p><b>行为</b>：创建 20 个任务，每个任务插入一条 "多线程事务-狗"，
     * 所有任务提交到 {@link MultiplyThreadTransactionManager} 执行。
     * 每个子线程独立事务，全部成功则全部提交，任意失败则全部回滚。</p>
     *
     * <p><b>预期结果</b>：全部 20 条数据成功入库（无异常）。</p>
     *
     * <h3>与错误方式的对比</h3>
     * <table border="1">
     *   <tr><th>对比项</th><th>错误方式（@Transactional）</th><th>正确方式（MTM）</th></tr>
     *   <tr><td>事务传播</td><td>主线程事务无法传到子线程</td><td>每个子线程独立开启事务</td></tr>
     *   <tr><td>commit 时机</td><td>每条 SQL 各自 autoCommit</td><td>所有子线程完成后统一 commit</td></tr>
     *   <tr><td>回滚能力</td><td>无法回滚（已各自提交）</td><td>任意失败全部回滚</td></tr>
     * </table>
     */
    public void multiThreadTransactionManager() {
        // 准备任务列表
        List<Runnable> tasks = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            int finalI = i;
            tasks.add(() -> {
                // 每个任务在独立子线程中执行，拥有独立的事务和数据库连接
                SysAnimalEntity animal = new SysAnimalEntity();
                animal.setName("多线程事务-狗" + finalI);
                animal.setAge(finalI);
                sysAnimalMapper.insert(animal);
                log.info(">>> 子线程 {} 插入一条数据", Thread.currentThread().getName());
            });
        }
        // 通过 MultiplyThreadTransactionManager 统一执行和管理事务
        multiplyThreadTransactionManager.runAsyncButWaitUntilAllDown(tasks, executor);
    }

    /**
     * 模拟多线程事务中某个线程异常时的整体回滚。
     *
     * <p><b>行为</b>：创建 10 个任务，第 7 个任务抛出异常。
     * {@link MultiplyThreadTransactionManager} 检测到异常后，
     * 会回滚所有子线程的事务（包括之前已成功执行的任务）。</p>
     *
     * <p><b>预期结果</b>：数据库中无新增数据（全部回滚）。
     * 这证明了多线程事务的"All-or-Nothing"原子性。</p>
     */
    public void multiThreadTransactionManagerWithFailure() {
        List<Runnable> tasks = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            int finalI = i;
            tasks.add(() -> {
                // 正常插入
                SysAnimalEntity animal = new SysAnimalEntity();
                animal.setName("多线程失败-猫" + finalI);
                sysAnimalMapper.insert(animal);

                // 第 7 个任务模拟异常
                if (finalI == 7) {
                    throw new RuntimeException("子线程 " + Thread.currentThread().getName() + " 模拟异常");
                }
            });
        }
        // MultiplyThreadTransactionManager 会根据异常标记全部回滚
        multiplyThreadTransactionManager.runAsyncButWaitUntilAllDown(tasks, executor);
    }
}
