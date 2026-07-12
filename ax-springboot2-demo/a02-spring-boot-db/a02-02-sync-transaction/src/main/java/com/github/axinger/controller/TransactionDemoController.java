package com.github.axinger.controller;

import com.github.axinger.domain.Person;
import com.github.axinger.service.PersonService;
import com.github.axinger.service.manual.MultiThreadSqlDemoService;
import com.github.axinger.service.manual.MultiThreadTransactionService;
import com.github.axinger.service.manual.ProgrammaticTransactionService;
import com.github.axinger.service.transaction.AnnotationTransactionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * Spring Boot 事务演示 REST 控制器
 *
 * <p>提供统一的 HTTP API 端点用于测试 Spring Boot 2.x 的各种事务场景，包括：</p>
 * <ul>
 *   <li><b>声明式事务</b>：基于 {@code @Transactional} 注解的事务管理</li>
 *   <li><b>编程式事务</b>：基于 {@link org.springframework.transaction.support.TransactionTemplate}
 *       和底层 {@link org.springframework.transaction.PlatformTransactionManager} 的硬编码事务管理</li>
 *   <li><b>多线程事务</b>：使用 {@link com.github.axinger.transaction.MultiplyThreadTransactionManager}
 *       实现的多线程环境事务一致性</li>
 *   <li><b>多线程 SQL 演示</b>：MySQL InnoDB 行锁竞争、死锁检测、悲观锁、读写并发等</li>
 * </ul>
 *
 * <h3>端点快速参考</h3>
 * <pre>
 *   GET /tx/help                 查看所有可用端点
 *   GET /tx                      查询所有 Person 数据（无事务）
 *   GET /tx/save?name=xxx        保存 Person（无显式事务，MyBatis-Plus 自动提交）
 *   --- 声明式事务 @Transactional ---
 *   GET /tx/annotation/commit            批量插入 20 条（正常提交）
 *   GET /tx/annotation/rollback          批量插入 20 条（模拟异常触发回滚）
 *   GET /tx/annotation/rollback-for      checked exception 回滚测试
 *   GET /tx/annotation/requires-new      REQUIRES_NEW 嵌套事务
 *   GET /tx/annotation/read-only         只读事务查询
 *   GET /tx/annotation/timeout           超时回滚
 *   GET /tx/annotation/serializable      SERIALIZABLE 隔离级别
 *   --- 编程式事务 ---
 *   GET /tx/programmatic/template-no-result     TransactionTemplate 无返回值
 *   GET /tx/programmatic/template-with-result   TransactionTemplate 有返回值
 *   GET /tx/programmatic/template-conditional?fail=true  条件回滚
 *   GET /tx/programmatic/template-exception    异常回滚
 *   GET /tx/programmatic/manual-commit         手动 commit/rollback
 *   GET /tx/programmatic/datasource-tm         DataSourceTransactionManager
 *   GET /tx/programmatic/partial              部分事务（事务内外混合）
 *   --- 多线程事务 ---
 *   GET /tx/multi/annotation-fail             @Transactional 跨线程失效（陷阱）
 *   GET /tx/multi/sql-session                 SqlSession 共享连接（线程不安全）
 *   GET /tx/multi/manager                     MultiplyThreadTransactionManager（正确）
 *   GET /tx/multi/manager-fail                MultiplyThreadTransactionManager + 异常回滚
 *   --- 多线程 SQL 演示 ---
 *   GET /tx/sql/concurrent-update?id=1         并发更新同一行（行锁竞争/串行等待）
 *   GET /tx/sql/deadlock                       死锁演示（MySQL 自动检测回滚一个事务）
 *   GET /tx/sql/pessimistic-lock?id=1          悲观锁 SELECT FOR UPDATE
 *   GET /tx/sql/pessimistic-multi?id=1         多线程同锁一行（串行等待）
 *   GET /tx/sql/read-write-concurrent          读写并发（MVCC 快照读不加锁）
 *   GET /tx/sql/mixed-read-write               3写3读+4混合线程
 *   GET /tx/sql/countdown-latch                CountDownLatch 同步并发启动
 *   GET /tx/sql/lock-wait-timeout              锁等待超时（innodb_lock_wait_timeout）
 * </pre>
 */
@Slf4j
@RestController
@RequestMapping("/tx")
public class TransactionDemoController {

    /** Person 基础服务（CRUD，无额外事务注解） */
    @Autowired
    private PersonService personService;

    /** 声明式事务服务（@Transactional 注解方式） */
    @Autowired
    private AnnotationTransactionService annotationTransactionService;

    /** 编程式事务服务（TransactionTemplate + 手动控制） */
    @Autowired
    private ProgrammaticTransactionService programmaticTransactionService;

    /** 多线程事务服务（各种多线程事务场景） */
    @Autowired
    private MultiThreadTransactionService multiThreadTransactionService;

    /** 多线程 SQL 演示服务（InnoDB 行锁/死锁/悲观锁等） */
    @Autowired
    private MultiThreadSqlDemoService multiThreadSqlDemoService;

    // ====================================================================
    // 基础接口：查询 / 保存（无显式事务，MyBatis-Plus 默认自动提交）
    // ====================================================================

    /**
     * 查询所有 Person 数据（无显式事务）。
     *
     * <p><b>用途</b>：配合各事务测试接口，查看事务效果（数据是否入库）。</p>
     *
     * @return {code: 200, message: "success", personList: [...]}
     */
    @GetMapping
    public Map<String, Object> queryAllPersons() {
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "success");
        result.put("personList", personService.list());
        return result;
    }

    /**
     * 基础保存 Person（无显式事务）。
     *
     * <p>MyBatis-Plus 默认每条 SQL 自动提交（autoCommit=true），
     * 不需要额外的事务管理。</p>
     *
     * @param name Person 姓名，默认 "xiaoming"
     * @return {code: 200, saved: true/false}
     */
    @GetMapping("/save")
    public Map<String, Object> basicSave(@RequestParam(defaultValue = "xiaoming") String name) {
        Person person = new Person();
        person.setName(name);
        person.setAge(25);
        boolean saved = personService.save(person);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("saved", saved);
        return result;
    }

    // ====================================================================
    // 一、声明式事务（@Transactional）端点
    // ====================================================================

    /**
     * 测试声明式事务 - 正常提交。
     *
     * @return 提交成功提示
     */
    @GetMapping("/annotation/commit")
    public Map<String, Object> annotationCommit() {
        // 调用 @Transactional 方法，Service 层负责事务管理
        annotationTransactionService.basicBatchInsertCommit();
        return ok("声明式事务：20 条数据全部提交，检查数据库确认");
    }

    /**
     * 测试声明式事务 - 异常回滚。
     *
     * <p>在 Service 方法内部通过 1/0 模拟异常，触发 @Transactional 自动回滚。
     * 异常会被 Controller 层 catch 防止上抛为 500 错误。</p>
     *
     * @return 回滚完成提示
     */
    @GetMapping("/annotation/rollback")
    public Map<String, Object> annotationRollback() {
        try {
            // Service 内部会抛出 RuntimeException，此处 catch 处理
            annotationTransactionService.basicBatchInsertWithRollback();
        } catch (Exception e) {
            log.warn("声明式事务回滚：{}", e.getMessage());
        }
        return ok("声明式事务：模拟异常回滚完成，检查数据库应无新增数据");
    }

    /**
     * 测试 rollbackFor 参数 - checked exception 回滚。
     *
     * <p>使用 {@code @Transactional(rollbackFor = Exception.class)} 显式指定
     * 对 checked exception 也触发回滚。</p>
     *
     * @return 回滚完成提示
     */
    @GetMapping("/annotation/rollback-for")
    public Map<String, Object> annotationRollbackFor() {
        try {
            annotationTransactionService.rollbackForCheckedException();
        } catch (Exception e) {
            log.warn("rollbackFor 回滚：{}", e.getMessage());
        }
        return ok("rollbackFor=Exception.class：checked exception 已回滚，检查数据库无小明记录");
    }

    /**
     * 测试 REQUIRES_NEW 嵌套事务传播行为。
     *
     * <p>外层 REQUIRED，内层 REQUIRES_NEW。内层回滚不影响外层提交。</p>
     *
     * @return 嵌套事务执行完成提示
     */
    @GetMapping("/annotation/requires-new")
    public Map<String, Object> annotationRequiresNew() {
        annotationTransactionService.nestedWithRequiresNew();
        return ok("REQUIRES_NEW 嵌套事务：Person(张三) 已提交，动物表已全部回滚");
    }

    /**
     * 测试只读事务查询。
     *
     * <p>{@code @Transactional(readOnly = true)} 适用于纯查询操作，
     * 数据库可以对只读事务做查询优化。</p>
     *
     * @return Person 列表数据
     */
    @GetMapping("/annotation/read-only")
    public Map<String, Object> annotationReadOnly() {
        var list = annotationTransactionService.readOnlyQuery();
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("data", list);
        result.put("message", "只读事务查询结果");
        return result;
    }

    /**
     * 测试事务超时自动回滚。
     *
     * <p>{@code @Transactional(timeout = 3)} 方法执行超过 3 秒自动触发回滚。
     * 方法内部休眠 5 秒，触发超时。</p>
     *
     * @return 超时回滚完成提示
     */
    @GetMapping("/annotation/timeout")
    public Map<String, Object> annotationTimeout() {
        try {
            annotationTransactionService.timeoutRollback();
        } catch (Exception e) {
            log.warn("超时回滚：{}", e.getMessage());
        }
        return ok("timeout=3s：事务超时回滚完成，检查数据库无超时测试记录");
    }

    /**
     * 测试 SERIALIZABLE 隔离级别。
     *
     * <p>使用最高隔离级别执行批量插入，可以避免所有并发问题（脏读/幻读等），
     * 但并发性能最低。</p>
     *
     * @return 插入完成提示
     */
    @GetMapping("/annotation/serializable")
    public Map<String, Object> annotationSerializable() {
        annotationTransactionService.serializableIsolationInsert();
        return ok("SERIALIZABLE 隔离级别插入完成，检查数据库");
    }

    // ====================================================================
    // 二、编程式事务端点
    // ====================================================================

    /**
     * TransactionTemplate 无返回值 - 自动管理事务边界。
     *
     * @return 执行成功提示
     */
    @GetMapping("/programmatic/template-no-result")
    public Map<String, Object> templateNoResult() {
        programmaticTransactionService.templateExecuteWithoutResult();
        return ok("TransactionTemplate 无返回值：5 条 Template-狗 已提交");
    }

    /**
     * TransactionTemplate 有返回值 - 返回插入条数。
     *
     * @return 包含插入数量的响应
     */
    @GetMapping("/programmatic/template-with-result")
    public Map<String, Object> templateWithResult() {
        Integer count = programmaticTransactionService.templateExecuteWithResult();
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("insertedCount", count);
        result.put("message", "TransactionTemplate 有返回值，共插入 " + count + " 条");
        return result;
    }

    /**
     * TransactionTemplate 条件回滚 - 通过 setRollbackOnly() 手动控制。
     *
     * @param fail true 标记回滚，false 正常提交
     * @return 操作结果提示
     */
    @GetMapping("/programmatic/template-conditional")
    public Map<String, Object> templateConditional(@RequestParam(defaultValue = "true") boolean fail) {
        programmaticTransactionService.templateConditionalRollback(fail);
        return ok("条件回滚：fail=" + fail + "，手动" + (fail ? "回滚" : "提交") + "完成");
    }

    /**
     * TransactionTemplate 异常回滚 - 抛异常触发自动回滚。
     *
     * @return 回滚完成提示
     */
    @GetMapping("/programmatic/template-exception")
    public Map<String, Object> templateException() {
        try {
            programmaticTransactionService.templateRollbackOnException();
        } catch (Exception e) {
            log.warn("异常回滚：{}", e.getMessage());
        }
        return ok("TransactionTemplate 异常回滚完成");
    }

    /**
     * 手动 commit/rollback - 直接使用 PlatformTransactionManager。
     *
     * @return 操作完成提示
     */
    @GetMapping("/programmatic/manual-commit")
    public Map<String, Object> manualCommit() {
        programmaticTransactionService.manualCommitRollback();
        return ok("手动 commit/rollback：PlatformTransactionManager 用例完成");
    }

    /**
     * DataSourceTransactionManager 手动操作。
     *
     * @return 操作完成提示
     */
    @GetMapping("/programmatic/datasource-tm")
    public Map<String, Object> dataSourceTm() {
        programmaticTransactionService.dataSourceTransactionManagerManual();
        return ok("DataSourceTransactionManager：5 条 DST-鱼 已提交");
    }

    /**
     * 部分事务（事务内外混合）- 演示哪些操作在事务外。
     *
     * @return 操作完成提示
     */
    @GetMapping("/programmatic/partial")
    public Map<String, Object> manualPartial() {
        programmaticTransactionService.manualPartialTransaction();
        return ok("部分事务：事务外操作(日志+通知)已实现，事务内王五已提交");
    }

    // ====================================================================
    // 三、多线程事务端点
    // ====================================================================

    /**
     * 演示 @Transactional 跨线程失效的陷阱。
     *
     * <p><b>警告</b>：此端点用于演示错误模式，即使在 catch 中吞掉异常，
     * 子线程的数据仍然已提交到数据库。</p>
     *
     * @return 提示信息
     */
    @GetMapping("/multi/annotation-fail")
    public Map<String, Object> multiAnnotationFail() {
        multiThreadTransactionService.multiThreadAnnotationFail();
        return ok("WARNING @Transactional 跨线程失效：子线程数据已各自提交，无法统一回滚");
    }

    /**
     * 演示 SqlSession 共享连接的线程不安全问题。
     *
     * <p><b>警告</b>：此端点仅供学习参考底层原理，不可用于生产环境。</p>
     *
     * @return 提示信息
     */
    @GetMapping("/multi/sql-session")
    public Map<String, Object> multiSqlSession() {
        try {
            multiThreadTransactionService.sqlSessionSharedConnection();
        } catch (Exception e) {
            log.warn("SqlSession 共享连接异常：{}", e.getMessage());
        }
        return ok("WARNING SqlSession 共享连接（线程不安全），仅供学习，不能用于生产");
    }

    /**
     * 使用 MultiplyThreadTransactionManager 实现正确的多线程事务。
     *
     * <p>每个子线程独立事务，全部成功则全部提交。</p>
     *
     * @return 操作完成提示
     */
    @GetMapping("/multi/manager")
    public Map<String, Object> multiManager() {
        multiThreadTransactionService.multiThreadTransactionManager();
        return ok("OK MultiplyThreadTransactionManager：20 条数据全部统一提交");
    }

    /**
     * 测试 MultiplyThreadTransactionManager 在子线程异常时的整体回滚。
     *
     * <p>模拟第 7 个子线程抛出异常，所有 10 个子线程的数据都会被回滚。</p>
     *
     * @return 回滚完成提示
     */
    @GetMapping("/multi/manager-fail")
    public Map<String, Object> multiManagerFail() {
        multiThreadTransactionService.multiThreadTransactionManagerWithFailure();
        return ok("OK MultiplyThreadTransactionManager：模拟异常，全部回滚完成");
    }

    // ====================================================================
    // 三、多线程 SQL 演示端点（InnoDB 行锁 / 死锁 / 悲观锁等）
    // ====================================================================

    /**
     * 并发更新同一行（行锁竞争）。
     *
     * 多个子线程同时 UPDATE 同一行 age 字段，InnoDB 行锁导致串行等待。
     * 总耗时约 5 秒（5 线程各休眠 1 秒），最终的 age 由最后获得锁的线程决定。
     *
     * @param id 要更新的 Person 行 ID（需在 t_person 表中存在）
     */
    @GetMapping("/sql/concurrent-update")
    public Map<String, Object> sqlConcurrentUpdate(@RequestParam(defaultValue = "1") Long id) {
        multiThreadSqlDemoService.concurrentUpdateSameRow(id);
        return ok("并发更新同一行 id=" + id + "：已完成，请查看日志中的行锁等待过程");
    }

    /**
     * 死锁演示。
     *
     * 线程 A 和线程 B 以相反的顺序更新两行数据，导致循环等待 → 死锁。
     * InnoDB 通过等待图自动检测死锁，选择代价较小的事务回滚。
     * 预期结果：一个线程成功提交，一个线程抛出死锁异常被回滚。
     */
    @GetMapping("/sql/deadlock")
    public Map<String, Object> sqlDeadlock() {
        multiThreadSqlDemoService.deadlockDemo();
        return ok("死锁演示：已完成，请查看日志中 MySQL 死锁检测日志");
    }

    /**
     * 悲观锁 SELECT FOR UPDATE 演示。
     *
     * 在事务内执行 SELECT ... FOR UPDATE 对行加排他锁，
     * 其他事务对该行的 UPDATE/DELETE 会被阻塞 3 秒（模拟业务处理时间）。
     *
     * @param id 要锁定的 sys_animal 行 ID（需在 sys_animal 表中存在）
     */
    @GetMapping("/sql/pessimistic-lock")
    public Map<String, Object> sqlPessimisticLock(@RequestParam(defaultValue = "1") Long id) {
        multiThreadSqlDemoService.pessimisticLockDemo(id);
        return ok("悲观锁 id=" + id + "：锁释放、事务提交完成");
    }

    /**
     * 多线程同时请求悲观锁（同一行）。
     *
     * 4 个线程同时尝试 SELECT FOR UPDATE 锁定同一行。
     * 第一个获取锁的线程先执行（休眠 2 秒），其余线程逐个等待。
     */
    @GetMapping("/sql/pessimistic-multi")
    public Map<String, Object> sqlPessimisticMulti(@RequestParam(defaultValue = "1") Long id) {
        multiThreadSqlDemoService.pessimisticLockMultiThreadDemo(id);
        return ok("悲观锁多线程 id=" + id + "：4 个线程串行执行完毕，请查看日志");
    }

    /**
     * 读写并发演示（InnoDB MVCC 快照读不加锁）。
     *
     * 写线程 UPDATE + 休眠模拟处理，读线程立即执行 SELECT（快照读）。
     * 预期：读线程不会被写线程阻塞（InnoDB MVCC 机制）。
     */
    @GetMapping("/sql/read-write-concurrent")
    public Map<String, Object> sqlReadWriteConcurrent() {
        multiThreadSqlDemoService.readWriteConcurrent();
        return ok("读写并发演示：读线程（快照读）不应被写线程阻塞");
    }

    /**
     * 批量读写混合演示。
     *
     * 3 个写线程 + 3 个读线程 + 4 个混合线程（先读后写），共 10 个线程并发执行。
     * 用于模拟真实业务中多线程混合读写数据库的场景。
     */
    @GetMapping("/sql/mixed-read-write")
    public Map<String, Object> sqlMixedReadWrite() {
        multiThreadSqlDemoService.mixedReadWrite();
        return ok("批量读写混合：3写+3读+4混合共 10 个线程并发执行完毕");
    }

    /**
     * CountDownLatch 同步并发启动。
     *
     * 10 个线程通过 CountDownLatch 同步，同时开始争抢同一行锁。
     * 通过日志时间戳可以观察到锁等待的串行排队过程。
     */
    @GetMapping("/sql/countdown-latch")
    public Map<String, Object> sqlCountdownLatch() {
        multiThreadSqlDemoService.countDownLatchDemo();
        return ok("CountDownLatch 并发启动：10 个线程同时争抢行锁");
    }

    /**
     * 锁等待超时演示。
     *
     * 线程 A 锁定一行并长时间不提交（休眠 30 秒），线程 B 尝试更新同一行。
     * 当等待时间超过 innodb_lock_wait_timeout（默认 50 秒）时，
     * 线程 B 抛出锁等待超时异常。
     *
     * 注意：需要先执行 SET GLOBAL innodb_lock_wait_timeout = 5; 才能看到快速超时效果。
     */
    @GetMapping("/sql/lock-wait-timeout")
    public Map<String, Object> sqlLockWaitTimeout() {
        multiThreadSqlDemoService.lockWaitTimeoutDemo();
        return ok("锁等待超时演示：已完成（需要先设置 innodb_lock_wait_timeout）");
    }

    // ====================================================================
    // 帮助 / 私有方法
    // ====================================================================

    /**
     * 列出所有可用的 REST 端点及其说明。
     *
     * @return {code: 200, endpoints: [端点列表]}
     */
    @GetMapping("/help")
    public Map<String, Object> help() {
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("endpoints", new String[]{
            "GET /tx                         - 查询所有 Person（无事务）",
            "GET /tx/save?name=xxx           - 保存 Person（无显式事务）",
            "--- 声明式事务 @Transactional ---",
            "GET /tx/annotation/commit       批量插入 20 条（正常提交）",
            "GET /tx/annotation/rollback     批量插入 20 条（异常回滚）",
            "GET /tx/annotation/rollback-for checked exception 回滚",
            "GET /tx/annotation/requires-new REQUIRES_NEW 嵌套事务",
            "GET /tx/annotation/read-only    只读事务查询",
            "GET /tx/annotation/timeout      超时回滚",
            "GET /tx/annotation/serializable  SERIALIZABLE 隔离级别",
            "--- 编程式事务 ---",
            "GET /tx/programmatic/template-no-result     TransactionTemplate 无返回值",
            "GET /tx/programmatic/template-with-result   TransactionTemplate 有返回值",
            "GET /tx/programmatic/template-conditional?fail=true  条件回滚",
            "GET /tx/programmatic/template-exception    异常回滚",
            "GET /tx/programmatic/manual-commit         手动 commit/rollback",
            "GET /tx/programmatic/datasource-tm         DataSourceTransactionManager",
            "GET /tx/programmatic/partial              部分事务（事务内外混合）",
            "--- 多线程事务 ---",
            "GET /tx/multi/annotation-fail   @Transactional 跨线程失效（陷阱演示）",
            "GET /tx/multi/sql-session       SqlSession 共享连接（线程不安全）",
            "GET /tx/multi/manager           MultiplyThreadTransactionManager（正确）",
            "GET /tx/multi/manager-fail      MultiplyThreadTransactionManager + 异常回滚",
            "--- 多线程 SQL 演示 ---",
            "GET /tx/sql/concurrent-update?id=1  并发更新同一行（行锁竞争）",
            "GET /tx/sql/deadlock                死锁演示（MySQL 自动检测）",
            "GET /tx/sql/pessimistic-lock?id=1   悲观锁 SELECT FOR UPDATE",
            "GET /tx/sql/pessimistic-multi?id=1  多线程同锁一行（串行等待）",
            "GET /tx/sql/read-write-concurrent   读写并发（MVCC 快照读）",
            "GET /tx/sql/mixed-read-write        3写3读+4混合线程",
            "GET /tx/sql/countdown-latch         CountDownLatch 同步并发启动",
            "GET /tx/sql/lock-wait-timeout       锁等待超时演示"
        });
        return result;
    }

    /**
     * 构造标准成功响应。
     *
     * @param message 响应消息
     * @return {code: 200, message: xxx}
     */
    private Map<String, Object> ok(String message) {
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", message);
        return result;
    }
}
