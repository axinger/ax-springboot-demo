package com.github.axinger.transaction;

import lombok.Builder;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.sql.DataSource;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 多线程事务一致性管理器
 *
 * <p>此类解决了 Spring 声明式事务 {@code @Transactional} 无法跨线程传播的问题。
 * 当需要在多个子线程中执行数据库操作，且要求所有操作<b>要么全部成功、要么全部回滚</b>
 * （如批量并行插入）时，{@code @Transactional} 无法满足需求，此时可使用此类。</p>
 *
 * <h3>为什么需要这类？</h3>
 * <p>Spring 的事务管理基于 {@link ThreadLocal} 将事务上下文（数据库连接、事务状态等）
 * 绑定到当前线程。当主线程通过 {@code CompletableFuture.runAsync(...)} 启动子线程时，
 * 子线程拥有独立的 {@link ThreadLocal} 上下文，无法继承主线程的事务绑定。
 * 因此 {@code @Transactional} 无法将事务传播到子线程，子线程的每次数据库操作都
 * 会自动提交（autoCommit=true），无法被主线程回滚。</p>
 *
 * <h3>实现原理（四步走）</h3>
 * <ol>
 *   <li><b>开启独立事务</b>
 *       每个子线程通过 {@link DataSourceTransactionManager#getTransaction} 独立开启新事务，
 *       子线程之间的数据库连接相互隔离、互不影响</li>
 *   <li><b>拷贝事务资源快照</b>
 *       子线程在执行业务逻辑之前，通过 {@link TransactionResource#copyTransactionResource()}
 *       拷贝当前线程的 {@link TransactionSynchronizationManager} 资源映射表，
 *       保存到列表中供后续主线程恢复使用</li>
 *   <li><b>并行执行 + 异常标记</b>
 *       所有子线程并行执行用户提交的业务任务，任意线程抛出异常后标记 {@code hasError = true}，
 *       并通过 {@link CompletableFuture#cancel} 取消其他未完成的子线程</li>
 *   <li><b>统一提交/回滚</b>
 *       主线程等待所有子线程完成后，遍历判断异常标记：
 *       {@code hasError = true} - 逐一恢复事务资源绑定并 {@code rollback}；
 *       {@code hasError = false} - 逐一恢复事务资源绑定并 {@code commit}</li>
 * </ol>
 *
 * <h3>执行流程时序图</h3>
 * <pre>
 *   主线程                    子线程1               子线程2               子线程N
 *     |                         |                    |                    |
 *     |-- 开启新事务 ----------&gt;|                    |                    |
 *     |-- 开启新事务 --------------------------------&gt;|                    |
 *     |-- 开启新事务 ----------------------------------------------------&gt;|
 *     |-- 拷贝资源快照 ----------&gt;|                    |                    |
 *     |-- 拷贝资源快照 --------------------------------&gt;|                    |
 *     |-- 拷贝资源快照 ------------------------------------------------&gt;|
 *     |-- 并行执行任务 ----------&gt;|                    |                    |
 *     |                         |-- 业务逻辑()        |-- 业务逻辑()       |-- 业务逻辑()
 *     |                         |                    |-- 抛异常!           |
 *     |&lt;-- 标记 hasError=true --|                    |                    |
 *     |                         |                    |                    |
 *     |-- 等待全部完成 ---------+--------+--------+--+
 *     |                                    |
 *     |-- hasError? -- YES --&gt; 逐一恢复事务资源绑定 &amp;&amp; ROLLBACK 全部
 *     |-- hasError? -- NO  --&gt; 逐一恢复事务资源绑定 &amp;&amp; COMMIT 全部
 * </pre>
 *
 * <h3>性能与限制</h3>
 * <ul>
 *   <li>{@link DataSourceTransactionManager} <b>不是线程安全的</b>，其内部维护了线程本地的状态。
 *       在多个子线程中并发调用 {@code getTransaction} 时理论上存在竞争条件。
 *       本实现适用于<b>少量线程并发</b>的场景（建议不超过 50 个线程）。</li>
 *   <li>对于高并发或严格的分布式事务需求，建议使用 <b>JTA</b>、<b>Seata</b>、<b>Atomikos</b>
 *       等专业的分布式事务解决方案。</li>
 *   <li>事务资源拷贝/恢复依赖 Spring 内部的 {@link TransactionSynchronizationManager}，
 *       不同 Spring 版本的实现细节可能有差异，升级 Spring 框架版本时需重新测试。</li>
 * </ul>
 *
 * <h3>使用示例</h3>
 * <pre>
 *   // 第 1 步：准备任务列表（每个任务将在独立子线程 + 独立事务中执行）
 *   List&lt;Runnable&gt; tasks = new ArrayList&lt;&gt;();
 *   for (int i = 0; i &lt; 20; i++) {
 *       int finalI = i;
 *       tasks.add(() -&gt; {
 *           SysAnimalEntity entity = new SysAnimalEntity();
 *           entity.setName("batch-" + finalI);
 *           sysAnimalMapper.insert(entity);
 *       });
 *   }
 *   // 第 2 步：执行 - 全部成功则全部提交，任意失败则全部回滚
 *   multiplyThreadTransactionManager.runAsyncButWaitUntilAllDown(tasks, executor);
 * </pre>
 */
@Component
@RequiredArgsConstructor
public class MultiplyThreadTransactionManager {

    /**
     * 数据源，用于创建 {@link DataSourceTransactionManager}。
     *
     * <p>如果是多数据源的情况（如读写分离、分库分表），需要特别注意指定具体注入哪一个 DataSource。
     * 本管理器只能管理<b>单个 DataSource</b> 上的事务，不能跨数据源。</p>
     */
    private final DataSource dataSource;

    /**
     * 异步执行多个任务，等待全部完成后统一提交或回滚各子线程上的事务。
     *
     * <p><b>核心设计思想</b>：每个子线程独立事务（而非共享同一事务），
     * 主线程统一协调最终是提交还是回滚，
     * 确保多线程操作的"全成功或全失败"原子性（All-or-Nothing）。</p>
     *
     * <p>为什么不能共享同一事务？因为 Spring 的数据库连接绑定在当前线程 ThreadLocal 中，
     * 子线程无法访问主线程的连接。每个子线程必须获取自己的数据库连接和事务。</p>
     *
     * @param tasks     异步执行的任务列表
     *                  （每个任务分配到一个子线程并拥有独立事务，不能为 null）
     * @param executor  线程池，负责执行子线程任务
     *                  （不能为 null，建议使用<b>隔离的业务线程池</b>而非全局线程池，
     *                  避免不同业务互相影响）
     * @throws IllegalArgumentException 如果 executor 为 null
     */
    public void runAsyncButWaitUntilAllDown(List<Runnable> tasks, Executor executor) {
        // ================================================================
        // 0. 参数校验：线程池不能为空，否则无法执行异步任务
        // ================================================================
        if (executor == null) {
            throw new IllegalArgumentException("线程池不能为空");
        }

        // 创建基于当前数据源的事务管理器实例（每次调用创建新实例）
        DataSourceTransactionManager transactionManager = getTransactionManager();

        // ================================================================
        // 1. 核心变量声明
        // ================================================================

        // 异常标记：任意子线程抛异常后设为 true，决定最终走回滚还是提交
        AtomicBoolean hasError = new AtomicBoolean(false);

        // 用于 await 所有子线程完成的 Future 列表
        //   - 用于阻塞主线程等待所有子线程执行完毕
        //   - 发生异常时也用于取消未完成的任务
        List<CompletableFuture<Void>> taskFutureList = new ArrayList<>(tasks.size());

        // 每个子线程开启新事务后返回的 TransactionStatus 对象
        //   - 与 tasks 列表按索引对齐（task i - transactionStatusList[i]）
        //   - 后续用于主线程统一调用 transactionManager.commit/rollback
        List<TransactionStatus> transactionStatusList = new ArrayList<>(tasks.size());

        // 每个子线程的事务资源快照（保存了 DataSource - ConnectionHolder 映射等）
        //   - 与 tasks 列表按索引对齐（task i - transactionResources[i]）
        //   - 后续用于主线程在 commit/rollback 前恢复到对应子线程的上下文
        List<TransactionResource> transactionResources = new ArrayList<>(tasks.size());

        // ================================================================
        // 2. 将每个任务提交到线程池异步执行
        // ================================================================
        tasks.forEach(task -> {
            taskFutureList.add(CompletableFuture.runAsync(() -> {
                try {
                    // --------------------------------------------------------
                    // 步骤 1：在当前子线程中开启一个新事务
                    //         内部逻辑：
                    //           a. 从连接池获取一个数据库连接
                    //           b. 设置 connection.setAutoCommit(false)
                    //           c. 将 DataSource - ConnectionHolder 映射存入当前线程 ThreadLocal
                    //           d. 返回封装好的 TransactionStatus 对象
                    // --------------------------------------------------------
                    transactionStatusList.add(openNewTransaction(transactionManager));

                    // --------------------------------------------------------
                    // 步骤 2：拷贝当前线程的事务资源快照
                    //         为什么要在执行业务逻辑前拷贝？
                    //           因为后续业务操作（如 sqlSession.getMapper()、mapper.insert()）
                    //           可能会修改当前线程的 TransactionSynchronizationManager 状态，
                    //           因此必须在业务操作前保存快照
                    // --------------------------------------------------------
                    transactionResources.add(TransactionResource.copyTransactionResource());

                    // --------------------------------------------------------
                    // 步骤 3：执行业务逻辑（用户提交的 Runnable 任务）
                    //         此方法中可以进行任意的数据库操作
                    //         所有操作都在步骤 1 开启的事务上下文中执行
                    // --------------------------------------------------------
                    task.run();

                } catch (Throwable throwable) {
                    // --------------------------------------------------------
                    // 异常处理
                    // --------------------------------------------------------
                    // 打印异常堆栈以便排查定位问题
                    throwable.printStackTrace();

                    // 标记异常：通知主线程最终统一执行回滚
                    hasError.set(Boolean.TRUE);

                    // 取消其他未开始执行的任务（已开始的任务无法通过 cancel 中断）
                    // 后续通过 hasError 标志对已开始的任务执行回滚
                    taskFutureList.forEach(cf -> cf.cancel(true));
                }
            }, executor));
        });

        // ================================================================
        // 3. 阻塞主线程，等待所有子线程执行完毕（或被取消）
        // ================================================================
        try {
            // allOf 等待所有 Future 完成；get() 阻塞当前线程
            // 如果子线程取消，这里会抛出 CancellationException，属于正常情况
            CompletableFuture.allOf(taskFutureList.toArray(new CompletableFuture[]{})).get();
        } catch (InterruptedException | ExecutionException e) {
            // 任务被中断或取消时的异常，仅打印不向上抛出
            // （最终通过 hasError 标志判断走回滚即可）
            e.printStackTrace();
        }

        // ================================================================
        // 4. 所有子线程执行完毕后，根据异常标记执行统一的 提交/回滚
        // ================================================================
        if (hasError.get()) {
            // =============================================================
            // 有异常 - 回滚所有子线程的事务
            // =============================================================
            System.out.println(">>> 发生异常，全部事务回滚");
            for (int i = 0; i < tasks.size(); i++) {
                // 恢复子线程 i 的事务资源绑定到当前主线程的上下文
                //   commit/rollback 需要在正确的线程上下文中执行，因此必须先恢复绑定
                transactionResources.get(i).restoreTransactionResource();
                // 执行回滚（撤销子线程 i 在此次事务中做的所有数据库操作）
                transactionManager.rollback(transactionStatusList.get(i));
                // 清理临时绑定的资源，避免 ThreadLocal 内存泄漏
                transactionResources.get(i).removeTransactionResource();
            }
        } else {
            // =============================================================
            // 全部正常 - 提交所有子线程的事务
            // =============================================================
            System.out.println(">>> 全部事务正常提交");
            for (int i = 0; i < tasks.size(); i++) {
                transactionResources.get(i).restoreTransactionResource();
                transactionManager.commit(transactionStatusList.get(i));
                transactionResources.get(i).removeTransactionResource();
            }
        }
    }

    // ========================================================================
    // Private helper methods（私有工具方法）
    // ========================================================================

    /**
     * 开启一个新的事务。
     *
     * <p>使用 {@link DefaultTransactionDefinition} 的默认参数：</p>
     * <ul>
     *   <li>传播行为：{@code PROPAGATION_REQUIRED}（当前无事务则新建，有则加入）</li>
     *   <li>隔离级别：{@code ISOLATION_DEFAULT}（跟随数据库默认隔离级别，MySQL 为 REPEATABLE READ）</li>
     *   <li>超时：不限制（由数据库服务器或连接池的超时配置决定）</li>
     *   <li>只读：{@code false}</li>
     * </ul>
     *
     * @param transactionManager 事务管理器实例
     * @return 新事务的 {@link TransactionStatus} 对象，后续用于 {@code commit} 或 {@code rollback}
     */
    private TransactionStatus openNewTransaction(DataSourceTransactionManager transactionManager) {
        // 使用默认的事务定义参数开启事务
        DefaultTransactionDefinition definition = new DefaultTransactionDefinition();
        return transactionManager.getTransaction(definition);
    }

    /**
     * 基于当前数据源创建 {@link DataSourceTransactionManager} 实例。
     *
     * <p>每次调用都返回一个新的管理器实例。</p>
     *
     * <p><b>线程安全说明</b>：虽然 {@link DataSourceTransactionManager} 本身不是线程安全的，
     * 但其内部通过 {@link ThreadLocal} 隔离不同线程的事务状态。只要数据源本身是线程安全的
     * （如 HikariCP、Druid 等连接池），并发调用 {@code getTransaction} 是安全的。</p>
     *
     * @return 基于当前数据源的事务管理器新实例
     */
    private DataSourceTransactionManager getTransactionManager() {
        return new DataSourceTransactionManager(dataSource);
    }

    // ========================================================================
    // Inner class: TransactionResource - 事务资源快照
    //           用于在线程之间拷贝和恢复 Spring 的事务上下文绑定
    // ========================================================================

    /**
     * 事务资源快照类。
     *
     * <p>保存 {@link TransactionSynchronizationManager} 中与<b>当前线程</b>绑定的所有事务资源状态，
     * 以便在另一个线程中恢复这些绑定关系。</p>
     *
     * <h3>为什么需要这个内部类？</h3>
     * <p>Spring 的事务状态（数据库连接、同步器、事务属性等）全部通过 {@link ThreadLocal}
     * 绑定到当前线程。当主线程需要对某子线程的事务执行 {@code commit} 或 {@code rollback} 时，
     * 它操作的应该是子线程获取的那个数据库连接。
     * 但是 {@link DataSourceTransactionManager} 的 {@code commit/rollback} 方法
     * 内部通过 {@link ThreadLocal} 查找当前线程绑定的连接资源。</p>
     *
     * <p>因此，主线程必须：</p>
     * <ol>
     *   <li>先将子线程的 {@link ThreadLocal} 资源快照恢复到自己的线程上下文中</li>
     *   <li>再调用 {@code commit/rollback}</li>
     *   <li>完成后清理这些临时绑定</li>
     * </ol>
     *
     * <h3>拷贝/恢复/清理 三步操作示意</h3>
     * <pre>
     *   // 子线程中（业务执行前）：
     *   TransactionResource snapshot = TransactionResource.copyTransactionResource();
     *
     *   // 主线程中（commit/rollback 前）：
     *   snapshot.restoreTransactionResource();  // 恢复绑定到当前线程
     *   transactionManager.commit(status);       // 执行操作
     *   snapshot.removeTransactionResource();    // 清理临时绑定
     * </pre>
     */
    @Builder
    private static class TransactionResource {

        /**
         * DataSource 到 ConnectionHolder 的资源映射表。
         *
         * <p>这是 Spring 事务管理中最核心的资源结构：</p>
         * <ul>
         *   <li><b>key</b>   = {@link DataSource} 实例（哪个数据源）</li>
         *   <li><b>value</b> = {@code ConnectionHolder}（包装了该数据源的一个数据库连接）</li>
         * </ul>
         *
         * <p>当 {@link DataSourceTransactionManager#getTransaction} 被调用时，Spring 会
         * 将这个映射存入 {@link TransactionSynchronizationManager} 的 ThreadLocal 中。
         * 后续事务操作都通过查找这个映射来获取数据库连接。</p>
         */
        private Map<Object, Object> resources = new HashMap<>();

        /**
         * 事务同步器集合。
         *
         * <p>Spring 事务生命周期钩子的注册列表，包含以下事件的回调：</p>
         * <ul>
         *   <li>{@code beforeCommit}      - 事务提交前触发</li>
         *   <li>{@code beforeCompletion}  - 事务完成前（提交或回滚均会触发）</li>
         *   <li>{@code afterCommit}       - 事务提交后触发</li>
         *   <li>{@code afterCompletion}   - 事务完成后触发（通常用于清理资源）</li>
         * </ul>
         *
         * <p>一般场景下集合为空或仅含 Spring 内部注册的同步器，
         * 不需要在此处自定义注册同步器。</p>
         */
        private Set<TransactionSynchronization> synchronizations = new HashSet<>();

        /**
         * 当前事务的名称。
         *
         * <p>通过 {@code @Transactional(name = "xxx")} 设置，用于日志和事务监控。
         * 可为 null（未设置名称时使用默认值）。</p>
         */
        private String currentTransactionName;

        /**
         * 当前事务是否为只读事务。
         *
         * <p>{@code true}  = 只读事务（只能执行 SELECT 操作，INSERT/UPDATE/DELETE 会报错）<br>
         * {@code false} = 读写事务（默认值）<br>
         * {@code null}  = 未显式设置</p>
         */
        private Boolean currentTransactionReadOnly;

        /**
         * 当前事务的隔离级别。
         *
         * <p>对应 {@link org.springframework.transaction.TransactionDefinition} 中的常量：</p>
         * <ul>
         *   <li>{@code ISOLATION_DEFAULT} = -1（使用数据库默认级别）</li>
         *   <li>{@code ISOLATION_READ_UNCOMMITTED} = 1</li>
         *   <li>{@code ISOLATION_READ_COMMITTED} = 2</li>
         *   <li>{@code ISOLATION_REPEATABLE_READ} = 4</li>
         *   <li>{@code ISOLATION_SERIALIZABLE} = 8</li>
         * </ul>
         * <p>{@code null} 表示未显式设置。</p>
         */
        private Integer currentTransactionIsolationLevel;

        /**
         * 当前线程是否实际处于活跃事务中。
         *
         * <p>{@code true}  = 当前线程已通过 {@code getTransaction} 开启了新事务<br>
         * {@code false} = 当前线程未处于事务中<br>
         * 此标志位区分"事务存在"和"事务不存在"两种状态，用于 Spring 内部判断</p>
         */
        private Boolean actualTransactionActive;

        /**
         * 拷贝当前线程的事务资源快照。
         *
         * <p><b>调用时机</b>：通常在子线程刚调用 {@link #openNewTransaction} 之后、
         * 业务逻辑执行之前调用。此时 ThreadLocal 中已绑定了 DataSource 对应的 ConnectionHolder。</p>
         *
         * <p><b>为什么不在 copy 时直接保存连接对象？</b>
         * 因为直接持有连接对象可能导致跨线程使用同一连接（线程不安全）。
         * 保存快照后，仅在实际 commit/rollback 前恢复到正确的线程上下文中。</p>
         *
         * @return 当前事务资源状态的快照对象
         */
        public static TransactionResource copyTransactionResource() {
            return TransactionResource.builder()
                    // TransactionSynchronizationManager.getResourceMap() 返回不可变集合
                    //   key = DataSource, value = ConnectionHolder
                    //   这是 Spring 事务管理中最核心的资源映射
                    .resources(TransactionSynchronizationManager.getResourceMap())

                    // 默认创建空的同步器集合
                    //   与 Spring 事务内部默认行为一致（除非显式注册自定义同步器）
                    .synchronizations(new LinkedHashSet<>())

                    // 拷贝当前事务的各项属性快照
                    .currentTransactionName(TransactionSynchronizationManager.getCurrentTransactionName())
                    .currentTransactionReadOnly(TransactionSynchronizationManager.isCurrentTransactionReadOnly())
                    .currentTransactionIsolationLevel(TransactionSynchronizationManager.getCurrentTransactionIsolationLevel())
                    .actualTransactionActive(TransactionSynchronizationManager.isActualTransactionActive())

                    .build();
        }

        /**
         * 将快照中的事务资源绑定恢复到当前线程的 ThreadLocal。
         *
         * <p><b>调用方</b>：主线程在准备对某子线程的事务执行 commit/rollback 之前调用。</p>
         *
         * <p><b>调用后效果</b>：当前线程的 ThreadLocal 会被快照中的资源覆盖。
         * 此时调用 {@code transactionManager.commit(status)} 或 {@code rollback(status)}，
         * Spring 内部就能通过当前线程的 ThreadLocal 找到正确的数据库连接。</p>
         *
         * <p><b>重要</b>：此方法执行后必须调用 {@link #removeTransactionResource()} 清理临时绑定，
         * 避免 ThreadLocal 内存泄漏和跨事务污染。</p>
         */
        public void restoreTransactionResource() {
            // 步骤 1：恢复 DataSource - ConnectionHolder 的资源绑定
            //         使当前线程可以访问快照对应的数据库连接
            resources.forEach(TransactionSynchronizationManager::bindResource);

            // 步骤 2：重新初始化同步器集合（清空旧的同步器，避免重复注册）
            TransactionSynchronizationManager.initSynchronization();

            // 步骤 3：恢复各项事务属性到当前线程 ThreadLocal
            TransactionSynchronizationManager.setActualTransactionActive(actualTransactionActive);
            TransactionSynchronizationManager.setCurrentTransactionName(currentTransactionName);
            TransactionSynchronizationManager.setCurrentTransactionIsolationLevel(currentTransactionIsolationLevel);
            TransactionSynchronizationManager.setCurrentTransactionReadOnly(currentTransactionReadOnly);
        }

        /**
         * 清理当前线程中快照绑定的非 DataSource 资源。
         *
         * <p><b>为什么要跳过 DataSource key？</b></p>
         * <p>Spring 事务管理器在事务结束（commit 或 rollback）后，会默认主动移除 DataSource 对应的资源记录。
         * 如果此处再次移除，{@link TransactionSynchronizationManager#unbindResource}
         * 会因找不到 key 而抛出 {@link IllegalStateException}。</p>
         *
         * <p><b>DataSource 连接的关闭由谁负责？</b></p>
         * <p>DataSource 连接的生命周期由连接池（HikariCP / Druid 等）管理。
         * 事务结束时 Spring 会调用 {@code connection.close()}，
         * 连接池会将其回收或真正关闭。不需要我们手动处理。</p>
         */
        public void removeTransactionResource() {
            resources.keySet().forEach(key -> {
                // 跳过 DataSource key，只清理其他资源（如 SqlSession 等资源绑定）
                if (!(key instanceof DataSource)) {
                    TransactionSynchronizationManager.unbindResource(key);
                }
            });
        }
    }
}
