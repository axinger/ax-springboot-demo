package com.github.axinger.service.manual;

import com.github.axinger.domain.Person;
import com.github.axinger.domain.SysAnimalEntity;
import com.github.axinger.service.PersonService;
import com.github.axinger.service.SysAnimalService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.List;

/**
 * 编程式事务示例（不使用 {@code @Transactional} 注解）
 *
 * <p>编程式事务允许在代码中<b>精确控制</b>事务的边界（何时开启、何时提交、何时回滚），
 * 提供了比声明式事务更细粒度的控制能力。</p>
 *
 * <h3>Spring 编程式事务的两种实现方式</h3>
 * <ol>
 *   <li><b>TransactionTemplate</b>（推荐）
 *       - Spring 封装的模板类，内部自动处理事务的开启、提交和回滚
 *       - 业务代码只需关注核心逻辑，以回调（Lambda）形式编写
 *       - 异常时自动回滚，无需手动 try-catch</li>
 *   <li><b>PlatformTransactionManager / DataSourceTransactionManager</b>（底层硬编码）
 *       - 直接操作 Spring 事务管理的底层 API
 *       - 手动调用 {@code getTransaction()}、{@code commit()}、{@code rollback()}
 *       - 灵活性最高，适合需要动态调整事务属性的场景</li>
 * </ol>
 *
 * <h3>何时使用编程式事务而非声明式事务？</h3>
 * <ul>
 *   <li><b>同一类内部自调用</b>：当 classA.methodA() 调用 classA.methodB() 需要开启新事务时
 *       （声明式事务的自调用不经过 AOP 代理，无效）</li>
 *   <li><b>动态事务控制</b>：需要根据运行时条件决定是否回滚（如仅在某些错误码时回滚）</li>
 *   <li><b>部分操作在事务外</b>：需要让某些操作（如记录审计日志）不受事务影响</li>
 *   <li><b>不同操作不同传播行为</b>：同一方法内不同代码段需要不同的事务传播行为</li>
 * </ul>
 */
@Slf4j
@Service
public class ProgrammaticTransactionService {

    /** Person 基础服务（CRUD） */
    @Autowired
    private PersonService personService;

    /** SysAnimal 基础服务（CRUD） */
    @Autowired
    private SysAnimalService sysAnimalService;

    /**
     * 数据源，用于创建 {@link DataSourceTransactionManager}。
     * 通过构造器或直接注入获取。
     */
    @Autowired
    private DataSource dataSource;

    /**
     * 编程式事务模板（推荐使用）。
     *
     * <p>注入了 Spring Boot 自动装配或 {@code @Configuration} 中声明的 {@link TransactionTemplate}。
     * 调用 {@code execute} 方法时，模板负责：</p>
     * <ol>
     *   <li>开启事务（getTransaction）</li>
     *   <li>执行业务回调（Lambda 或匿名类中的代码）</li>
     *   <li>正常返回 → 提交事务（commit）</li>
     *   <li>抛出异常 → 回滚事务（rollback）</li>
     * </ol>
     */
    @Autowired
    private TransactionTemplate transactionTemplate;

    /**
     * 底层事务管理器。
     *
     * <p>{@link PlatformTransactionManager} 是 Spring 事务管理的核心接口，
     * 定义了 {@code getTransaction}、{@code commit}、{@code rollback} 三个核心方法。
     * 常见实现类包括：</p>
     * <ul>
     *   <li>{@link DataSourceTransactionManager}：单数据源事务管理器（JDBC / MyBatis / JPA）</li>
     *   <li>{@code JtaTransactionManager}：JTA 分布式事务管理器</li>
     *   <li>{@code HibernateTransactionManager}：Hibernate 专用</li>
     * </ul>
     */
    @Autowired
    private PlatformTransactionManager transactionManager;

    // ====================================================================
    // 方式一：TransactionTemplate（推荐）
    // ====================================================================

    /**
     * {@link TransactionTemplate#execute} — 无返回值的事务执行。
     *
     * <p><b>使用场景</b>：执行 INSERT/UPDATE/DELETE 等写操作，不需要返回值。</p>
     *
     * <p><b>行为</b>：模板自动开启事务 → 执行 Lambda 中的批量插入 → 正常返回时自动提交。
     * 插入 5 条以 "Template-狗" 命名的 SysAnimal 数据。</p>
     *
     * <p><b>优势</b>：不需要 try-catch-finally，代码简洁，自动管理事务边界。</p>
     */
    public void templateExecuteWithoutResult() {
        // execute 传入 TransactionCallback<T>，返回 null 表示无返回值
        transactionTemplate.execute(status -> {
            // status 参数可用于在回调内手动控制（如 status.setRollbackOnly()）
            for (int i = 0; i < 5; i++) {
                SysAnimalEntity animal = new SysAnimalEntity();
                animal.setName("Template-狗" + i);
                animal.setAge(i);
                // 在事务中执行数据库操作
                sysAnimalService.save(animal);
            }
            log.info(">>> TransactionTemplate（无返回值）：5 条数据提交成功");
            // Lambda 返回 null，表示无返回值
            return null;
        });
        // execute 方法内部已根据 Lambda 是否抛异常决定 commit 或 rollback
    }

    /**
     * {@link TransactionTemplate#execute} — 有返回值的事务执行。
     *
     * <p><b>使用场景</b>：执行数据库操作后需要获取结果（如生成的 ID、影响行数等）。</p>
     *
     * <p><b>行为</b>：事务内批量插入 10 条 Person 数据，返回插入的条数。</p>
     *
     * <p><b>与无返回值的区别</b>：Lambda 中返回 Integer 而非 null，
     * execute 方法将此值返回给调用方。</p>
     *
     * @return 插入的数据条数
     */
    public Integer templateExecuteWithResult() {
        // Lambda 返回 Integer，execute 方法将此值返回
        return transactionTemplate.execute(status -> {
            int count = 0;
            for (int i = 0; i < 10; i++) {
                Person person = new Person();
                person.setName("Template-人员" + i);
                person.setAge(20 + i);
                personService.save(person);
                count++;
            }
            log.info(">>> TransactionTemplate（有返回值）插入完成，共 {} 条", count);
            // 返回值会由 execute 方法透传给调用方
            return count;
        });
    }

    /**
     * TransactionTemplate 条件回滚示例：根据业务判断手动决定是否回滚。
     *
     * <p><b>核心 API</b>：{@link TransactionStatus#setRollbackOnly()}。
     * 调用此方法后，当前事务会被标记为"仅回滚"（rollback-only），
     * 即使后续代码正常执行不抛异常，{@code transactionTemplate.execute} 返回时
     * 也会对该事务执行回滚而不是提交。</p>
     *
     * <p><b>行为</b>：先保存一条 Person "条件回滚-测试"，
     * 然后根据 {@code shouldFail} 参数决定是否调用 {@code status.setRollbackOnly()}。</p>
     *
     * <p><b>与抛异常的区别</b>：</p>
     * <ul>
     *   <li>抛异常回滚：需要 throw + 异常堆栈，适合真正的异常场景</li>
     *   <li>setRollbackOnly：不需要抛异常，适合业务条件不满足但不算异常的场景</li>
     * </ul>
     *
     * @param shouldFail true 时标记回滚，false 时正常提交
     */
    public void templateConditionalRollback(boolean shouldFail) {
        transactionTemplate.execute(status -> {
            // 先保存数据（此时数据在事务内存/缓存中，尚未提交到数据库）
            Person person = new Person();
            person.setName("条件回滚-测试");
            personService.save(person);

            // 根据业务条件决定是否回滚
            if (shouldFail) {
                // 标记当前事务为 rollback-only
                // 后续 execute 返回时会执行 rollback 而非 commit
                log.warn(">>> 业务条件不满足，手动标记回滚");
                status.setRollbackOnly();
            } else {
                log.info(">>> 业务条件满足，正常提交");
            }
            return null;
        });
    }

    /**
     * TransactionTemplate 抛出异常触发自动回滚示例。
     *
     * <p><b>行为</b>：保存一条 Person "异常回滚-测试"后，主动抛出 {@link RuntimeException}。
     * {@link TransactionTemplate} 内部捕获到异常后，自动调用 rollback 回滚事务。</p>
     *
     * <p><b>注意</b>：如果抛出的异常来自 {@link TransactionCallback#doInTransaction} 内部
     * 但未在外部捕获，异常会继续向上传播。本方法声明了未检查的异常传递。</p>
     */
    public void templateRollbackOnException() {
        transactionTemplate.execute(new TransactionCallback<Object>() {
            @Override
            public Object doInTransaction(TransactionStatus status) {
                // 在事务内执行数据库操作
                Person person = new Person();
                person.setName("异常回滚-测试");
                personService.save(person);

                // 抛出异常：TransactionTemplate 内部 catch 后自动调用 rollback
                // 等价于 Lambda 版本中 throw new RuntimeException(...)
                throw new RuntimeException("模拟异常，TransactionTemplate 自动回滚");
            }
        });
        // 如果上面的 Lambda 抛了 RuntimeException且未被 TransactionTemplate 捕获，
        // 实际上 TransactionTemplate.execute 内部会 catch RuntimeException 并执行 rollback
        // 然后抛出 TransactionException 给调用方
    }

    // ====================================================================
    // 方式二：PlatformTransactionManager / DataSourceTransactionManager
    //        底层硬编码事务管理
    // ====================================================================

    /**
     * 手动使用 {@link PlatformTransactionManager} 控制事务的完整流程。
     *
     * <p><b>这是 Spring 事务的最底层 API</b>，{@link TransactionTemplate} 底层就是
     * 基于它实现的。手动控制适合需要精确控制事务边界的场景。</p>
     *
     * <h3>标准编程模式（必须严格遵守）</h3>
     * <pre>
     *   // 1. 创建事务定义（传播行为、隔离级别等）
     *   DefaultTransactionDefinition def = new DefaultTransactionDefinition();
     *   def.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
     *   def.setIsolationLevel(TransactionDefinition.ISOLATION_DEFAULT);
     *
     *   // 2. 开启事务，获取 TransactionStatus
     *   TransactionStatus status = transactionManager.getTransaction(def);
     *
     *   try {
     *       // 3. 执行业务逻辑（数据库操作）
     *       personService.save(person);
     *       sysAnimalService.save(animal);
     *
     *       // 4. 正常完成 → 提交事务
     *       transactionManager.commit(status);
     *   } catch (Exception e) {
     *       // 5. 异常 → 回滚事务
     *       transactionManager.rollback(status);
     *   }
     * </pre>
     *
     * <p><b>行为</b>：同时保存一份 Person（"李四"）和一份 SysAnimal（"金毛"），
     * 模拟跨表事务操作。</p>
     */
    public void manualCommitRollback() {
        // --------------------------------------------------------
        // 步骤 1：创建事务定义并配置属性
        // --------------------------------------------------------
        DefaultTransactionDefinition definition = new DefaultTransactionDefinition();
        // 传播行为：REQUIRED（默认值）- 有事务则加入，无事务则新建
        definition.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        // 隔离级别：DEFAULT - 使用数据库默认隔离级别
        definition.setIsolationLevel(TransactionDefinition.ISOLATION_DEFAULT);

        // --------------------------------------------------------
        // 步骤 2：开启事务
        //        内部逻辑：从连接池获取连接 → setAutoCommit(false) → 绑定到当前线程 ThreadLocal
        // --------------------------------------------------------
        TransactionStatus status = transactionManager.getTransaction(definition);

        try {
            // --------------------------------------------------------
            // 步骤 3：执行业务逻辑（在事务内）
            // --------------------------------------------------------
            Person person = new Person();
            person.setName("手动事务-李四");
            person.setAge(28);
            personService.save(person);

            SysAnimalEntity animal = new SysAnimalEntity();
            animal.setName("手动事务-金毛");
            animal.setAge(3);
            sysAnimalService.save(animal);

            // --------------------------------------------------------
            // 步骤 4：正常完成 → 手动提交事务
            //        内部逻辑：connection.commit() → 释放连接归还连接池
            // --------------------------------------------------------
            transactionManager.commit(status);
            log.info(">>> 手动事务：提交成功");

        } catch (Exception e) {
            // --------------------------------------------------------
            // 步骤 5：异常处理 → 手动回滚事务
            //         内部逻辑：connection.rollback() → 释放连接归还连接池
            // --------------------------------------------------------
            transactionManager.rollback(status);
            log.error(">>> 手动事务：回滚成功，原因：{}", e.getMessage());
        }
    }

    /**
     * 直接使用 {@link DataSourceTransactionManager} 手动操作单数据源事务。
     *
     * <p><b>与 {@link PlatformTransactionManager} 的区别</b>：</p>
     * <ul>
     *   <li>{@link PlatformTransactionManager} 是接口，解耦了具体的事务实现</li>
     *   <li>{@link DataSourceTransactionManager} 是实现类，专门用于 JDBC / MyBatis</li>
     *   <li>直接使用时，可以不通过 Spring 容器注入，手动 {@code new} 创建实例</li>
     * </ul>
     *
     * <p><b>行为</b>：手动创建 {@link DataSourceTransactionManager}，
     * 插入 5 条以 "DST-鱼" 命名的动物数据。</p>
     */
    public void dataSourceTransactionManagerManual() {
        // 手动创建 DataSourceTransactionManager（通常应该通过容器注入，此处仅为演示）
        DataSourceTransactionManager dstManager = new DataSourceTransactionManager(dataSource);

        // 使用默认事务定义
        DefaultTransactionDefinition definition = new DefaultTransactionDefinition();
        TransactionStatus status = dstManager.getTransaction(definition);

        try {
            // 在事务内执行批量插入
            List<SysAnimalEntity> animals = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                SysAnimalEntity animal = new SysAnimalEntity();
                animal.setName("DST-鱼" + i);
                animals.add(animal);
                sysAnimalService.save(animal);
            }

            // 提交事务
            dstManager.commit(status);
            log.info(">>> DataSourceTransactionManager：{} 条数据提交成功", animals.size());

        } catch (Exception e) {
            // 回滚事务
            dstManager.rollback(status);
            log.error(">>> DataSourceTransactionManager：回滚成功");
        }
    }

    /**
     * 手动事务 + 部分操作在事务外 — 演示"事务内外混合"模式。
     *
     * <h3>为什么需要事务外操作？</h3>
     * <p>某些操作（如记录审计日志、发送消息通知）应该在事务提交/回滚之前或之后执行，
     * 且不受事务结果影响（即使数据被回滚，日志仍应保留）。
     * 如果将这些操作放在事务内，它们也会被一起回滚。</p>
     *
     * <p><b>行为</b>：</p>
     * <ol>
     *   <li>【事务外】记录操作日志（不受事务影响，始终保留）</li>
     *   <li>【事务内】保存 Person "王五"</li>
     *   <li>【事务内】根据校验结果决定 commit 或 setRollbackOnly</li>
     *   <li>【事务外】发送操作完成通知（不受事务影响）</li>
     * </ol>
     */
    public void manualPartialTransaction() {
        // ================================================================
        // 【事务外】执行不受事务影响的操作 — 审计日志
        //         这些操作无论事务成功还是失败，都会执行并保留
        // ================================================================
        log.info(">>> [事务外] 记录操作日志");

        // ================================================================
        // 【事务内】在事务保护下执行业务操作
        // ================================================================
        DefaultTransactionDefinition definition = new DefaultTransactionDefinition();
        TransactionStatus status = transactionManager.getTransaction(definition);

        try {
            // 在事务内保存数据（失败可回滚）
            Person person = new Person();
            person.setName("部分事务-王五");
            person.setAge(35);
            personService.save(person);

            // 模拟业务校验：根据业务规则决定是否回滚
            boolean invalid = person.getAge() < 0;

            if (invalid) {
                // 校验失败 → 标记回滚
                status.setRollbackOnly();
                log.warn(">>> 数据校验失败，标记回滚");
            } else {
                // 校验通过 → 提交事务
                transactionManager.commit(status);
                log.info(">>> 部分事务：提交成功");
            }

        } catch (Exception e) {
            // 异常回滚
            transactionManager.rollback(status);
            log.error(">>> 部分事务：异常回滚");
        }

        // ================================================================
        // 【事务外】执行不受事务影响的操作 — 发送通知
        //         无论上面的事务是提交还是回滚，通知都会发送
        // ================================================================
        log.info(">>> [事务外] 发送操作完成通知");
    }
}
