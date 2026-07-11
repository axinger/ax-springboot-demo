package com.github.axinger.service.transaction;

import com.github.axinger.domain.Person;
import com.github.axinger.domain.SysAnimalEntity;
import com.github.axinger.service.PersonService;
import com.github.axinger.service.SysAnimalService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 声明式事务示例（基于 {@code @Transactional} 注解）
 *
 * <p>Spring 通过 AOP（面向切面编程）代理机制实现声明式事务管理。
 * 原理：当调用标注了 {@code @Transactional} 的方法时，Spring AOP 代理会先开启事务，
 * 然后执行方法体中的业务逻辑，最后根据方法是否抛出异常决定提交或回滚。</p>
 *
 * <h3>声明式事务的核心优势</h3>
 * <ul>
 *   <li><b>无侵入</b>：业务代码中不需要出现任何事务管理代码（commit/rollback），
 *       事务控制完全由 Spring 框架通过 AOP 代理处理</li>
 *   <li><b>低耦合</b>：事务管理与业务逻辑分离，修改事务配置（如隔离级别）不需要改动业务代码</li>
 *   <li><b>一致性</b>：所有数据库操作要么全部成功提交，要么全部回滚，保证数据一致性</li>
 * </ul>
 *
 * <h3>{@code @Transactional} 常用参数</h3>
 * <table border="1">
 *   <tr><th>参数</th><th>说明</th><th>默认值</th></tr>
 *   <tr><td>propagation</td><td>传播行为：当此方法被另一个事务方法调用时，如何参与事务</td><td>REQUIRED</td></tr>
 *   <tr><td>isolation</td><td>隔离级别：控制事务之间的可见性，防止脏读/不可重复读/幻读</td><td>DEFAULT（数据库默认）</td></tr>
 *   <tr><td>rollbackFor</td><td>触发回滚的异常类型</td><td>RuntimeException + Error</td></tr>
 *   <tr><td>noRollbackFor</td><td>不回滚的异常类型</td><td>无</td></tr>
 *   <tr><td>readOnly</td><td>是否只读事务（优化查询性能）</td><td>false</td></tr>
 *   <tr><td>timeout</td><td>超时秒数，超过后自动回滚</td><td>-1（无限制）</td></tr>
 * </table>
 *
 * <h3>重要注意事项</h3>
 * <ul>
 *   <li><b>AOP 代理限制</b>：只有 {@code public} 方法上的 {@code @Transactional} 才会生效，
 *       private/protected 方法上的注解会被忽略</li>
 *   <li><b>自调用无效</b>：同一个类内部的方法调用（{@code this.method()}）不会经过 AOP 代理，
 *       事务注解无效。需要将事务方法抽取到独立的 Bean 中</li>
 *   <li><b>异常类型限制</b>：默认只对 {@link RuntimeException} 和 {@link Error} 回滚，
 *       checked exception（如 IOException）不会触发回滚，需要显式设置 {@code rollbackFor = Exception.class}</li>
 * </ul>
 */
@Slf4j
@Service
public class AnnotationTransactionService {

    /** Person 基础服务（CRUD） */
    @Autowired
    private PersonService personService;

    /** SysAnimal 基础服务（CRUD） */
    @Autowired
    private SysAnimalService sysAnimalService;

    // ====================================================================
    // 1. 基础用法：最简单的声明式事务
    // ====================================================================

    /**
     * 异常回滚示例：批量插入 20 条数据，第 20 条时模拟异常，触发整体回滚。
     *
     * <p><b>行为</b>：使用默认的 {@code PROPAGATION_REQUIRED} 传播行为和数据库默认隔离级别。
     * 循环插入 20 条 SysAnimal 数据，在第 19 条时通过 {@code 1/0} 模拟除以零异常（ArithmeticException），
     * 该异常是 {@link RuntimeException} 的子类，会被 Spring 自动捕获并触发回滚。</p>
     *
     * <p><b>预期结果</b>：数据库中没有新增任何数据（全部回滚）。
     * 但 MySQL 的自增 ID 会被占用（回滚不回收自增 ID），下次插入时 ID 会从 21 开始。</p>
     */
    @Transactional
    public void basicBatchInsertWithRollback() {
        for (int i = 0; i < 20; i++) {
            SysAnimalEntity entity = new SysAnimalEntity();
            entity.setName("声明式-狗" + i);
            entity.setAge(i);
            if (i == 19) {
                // 模拟异常：ArithmeticException（除以零）
                // 这是 RuntimeException 的子类，会被 @Transactional 自动回滚
                int a = 1 / 0;
            }
            sysAnimalService.save(entity);
        }
    }

    /**
     * 正常提交示例：批量插入 20 条数据，无异常，全部提交。
     *
     * <p><b>行为</b>：同样使用默认的事务配置，循环插入 20 条 SysAnimal 数据，
     * 方法正常退出后 Spring 自动提交事务。</p>
     *
     * <p><b>预期结果</b>：数据库中新增 20 条记录。</p>
     */
    @Transactional
    public void basicBatchInsertCommit() {
        for (int i = 0; i < 20; i++) {
            SysAnimalEntity entity = new SysAnimalEntity();
            entity.setName("声明式-正常" + i);
            entity.setAge(i);
            sysAnimalService.save(entity);
        }
        log.info(">>> 声明式事务：20 条数据全部提交成功");
    }

    // ====================================================================
    // 2. rollbackFor - 指定触发回滚的异常类型
    // ====================================================================

    /**
     * 默认情况下 {@code @Transactional} 只对 {@link RuntimeException} 和 {@link Error} 回滚。
     * 通过 {@code rollbackFor = Exception.class} 显式指定对 checked exception 也回滚。
     *
     * <p><b>背景</b>：checked exception（如 IOException、SQLException）不会被子类继承，
     * 不继承自 RuntimeException，因此默认不回滚。
     * 如果业务方法抛出 checked exception 后需要也必须回滚，必须显式声明。</p>
     *
     * <p><b>行为</b>：先保存一条 Person（"小明"），然后抛出 checked Exception。
     * 由于设置了 {@code rollbackFor = Exception.class}，事务会回滚，Person 不会入库。</p>
     *
     * <p><b>对比</b>：如果去掉 {@code rollbackFor = Exception.class}，throw 的 checked exception 不会触发回滚，
     * "小明"仍然会入库。</p>
     *
     * @throws Exception 业务模拟的受检异常
     */
    @Transactional(rollbackFor = Exception.class)
    public void rollbackForCheckedException() throws Exception {
        // 保存一条数据
        Person person = new Person();
        person.setName("小明");
        person.setAge(25);
        personService.save(person);

        // 抛出一个 checked（受检）异常
        // 因为配置了 rollbackFor = Exception.class，此异常会触发回滚
        throw new Exception("模拟 checked exception，要求回滚");
    }

    /**
     * 对比示例：不加 {@code rollbackFor} 的 checked exception 不会触发回滚。
     *
     * <p><b>行为</b>：保存一条 Person（"小红"），然后抛出 checked Exception。
     * 由于使用的是默认配置（不加 rollbackFor），
     * {@code throw new Exception()} 不会触发事务回滚。</p>
     *
     * <p><b>预期结果</b>：Person "小红"会入库！这说明 checked exception
     * 默认不会触发 Spring 声明式事务的回滚。</p>
     *
     * @throws Exception 业务模拟的受检异常
     */
    @Transactional
    public void noRollbackForCheckedException() throws Exception {
        Person person = new Person();
        person.setName("小红");
        person.setAge(22);
        personService.save(person);

        // 不加 rollbackFor 配置，此 checked exception 不会触回滚
        // 事务会在方法返回时正常提交，但此处方法提前退出（抛异常），Spring 仍会提交
        throw new Exception("模拟 checked exception，不回滚（默认配置）");
    }

    // ====================================================================
    // 3. Propagation.REQUIRES_NEW - 挂起当前事务，开启全新独立事务
    // ====================================================================

    /**
     * 嵌套事务示例：外层 {@code REQUIRED}，内层 {@code REQUIRES_NEW}。
     *
     * <p><b>传播行为说明</b>：
     * <ul>
     *   <li><b>REQUIRED</b>（外层默认）：如果当前有事务就加入；没有就新建</li>
     *   <li><b>REQUIRES_NEW</b>（内层显式）：无论当前是否有事务，
     *       都<b>挂起</b>调用方的事务，然后开启一个<b>全新的独立事务</b>。
     *       内层事务的提交/回滚不影响外层事务</li>
     * </ul>
     * </p>
     *
     * <p><b>行为</b>：外层先保存 Person "张三"，然后调用内层方法（独立事务）批量保存动物。
     * 内层方法在第 10 条时抛出异常触发内层回滚，但
     * 由于内层是 REQUIRES_NEW，内层回滚不会影响外层事务。</p>
     *
     * <p><b>预期结果</b>：Person "张三"成功入库（外层事务提交），
     * 动物表无新增数据（内层事务回滚）。</p>
     */
    @Transactional
    public void nestedWithRequiresNew() {
        // ----- 外层事务操作 -----
        Person person = new Person();
        person.setName("外层事务-张三");
        person.setAge(30);
        personService.save(person);
        log.info(">>> Person 已保存（外层事务，尚未提交）");

        try {
            // ----- 内层事务操作（REQUIRES_NEW 独立事务）-----
            // 即使这里抛异常，也只回滚内层事务，不影响外层
            innerSaveAnimalWithRequiresNew();
        } catch (Exception e) {
            log.warn(">>> 内层事务异常（已回滚），外层继续：{}", e.getMessage());
        }

        // ----- 外层事务继续 -----
        log.info(">>> 外层事务准备提交");
        // Person 会成功入库，但动物不会
    }

    /**
     * 内层事务方法：使用 {@code Propagation.REQUIRES_NEW} 传播行为。
     *
     * <p>此方法会在一个<b>全新的独立事务</b>中执行，与调用方的事务完全隔离。
     * 此方法的提交/回滚不影响调用方。</p>
     *
     * <p><b>行为</b>：批量插入动物，在第 10 条时抛出异常，触发回滚。
     * 所有 15 条动物数据都会被回滚。</p>
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void innerSaveAnimalWithRequiresNew() {
        for (int i = 0; i < 15; i++) {
            SysAnimalEntity animal = new SysAnimalEntity();
            animal.setName("嵌套内层-猫" + i);
            animal.setAge(i);
            sysAnimalService.save(animal);
            if (i == 10) {
                // 模拟异常，触发内层事务回滚（REQUIRES_NEW 的独立事务）
                throw new RuntimeException("内层事务在第 10 条回滚");
            }
        }
    }

    // ====================================================================
    // 4. readOnly - 只读事务优化
    // ====================================================================

    /**
     * 只读事务示例：适用于查询操作。
     *
     * <p><b>{@code readOnly = true} 的作用：</b></p>
     * <ul>
     *   <li>Spring 会在事务开启时调用 {@code connection.setReadOnly(true)}</li>
     *   <li>数据库引擎（如 MySQL InnoDB）收到 readOnly 标志后，
     *       可以对查询进行<b>优化</b>（如不使用锁、不走 undo log）</li>
     *   <li>尝试执行 INSERT/UPDATE/DELETE 会抛出异常（取决于具体数据库）</li>
     * </ul>
     *
     * <p><b>注意</b>：只读事务仍然会开启一个完整的事务（包括连接获取、事务同步器等），
     * 只是告诉数据库这个事务只做读操作。</p>
     *
     * @return Person 列表
     */
    @Transactional(readOnly = true)
    public List<Person> readOnlyQuery() {
        List<Person> list = personService.list();
        log.info(">>> 只读查询返回 {} 条数据", list.size());
        return list;
    }

    // ====================================================================
    // 5. timeout - 事务超时
    // ====================================================================

    /**
     * 事务超时示例：如果方法执行超过 {@code timeout} 秒，事务自动回滚。
     *
     * <p><b>重要细节：{@code timeout} 的计时起点</b></p>
     * <p>不是从调用{@link org.springframework.transaction.PlatformTransactionManager#getTransaction}时开始，
     * 而是从<b>进入代理方法（即标注 @Transactional 的方法）的瞬间</b>开始计时。</p>
     *
     * <p><b>行为</b>：先保存一条 Person "超时测试"，然后休眠 5 秒。
     * 由于设定了 timeout = 3，第 3 秒时事务超时自动回滚。
     * Spring 在方法返回前检测到超时，会回滚事务。</p>
     *
     * <p><b>预期结果</b>：Person "超时测试"不会入库（事务已回滚）。</p>
     *
     * @throws InterruptedException 休眠被中断时抛出
     */
    @Transactional(timeout = 3)
    public void timeoutRollback() throws InterruptedException {
        Person person = new Person();
        person.setName("超时测试");
        personService.save(person);
        // 休眠 5 秒，超过 3 秒超时时间
        Thread.sleep(5000);
        // 走到这里时事务已超时回滚，person 不会入库
    }

    // ====================================================================
    // 6. Isolation - 自定义隔离级别
    // ====================================================================

    /**
     * 使用 {@code SERIALIZABLE} 最高隔离级别执行批量插入。
     *
     * <h3>数据库事务隔离级别说明</h3>
     * <table border="1">
     *   <tr><th>隔离级别</th><th>脏读</th><th>不可重复读</th><th>幻读</th></tr>
     *   <tr><td>READ_UNCOMMITTED</td><td>可能</td><td>可能</td><td>可能</td></tr>
     *   <tr><td>READ_COMMITTED</td><td>不可能</td><td>可能</td><td>可能</td></tr>
     *   <tr><td>REPEATABLE_READ（MySQL默认）</td><td>不可能</td><td>不可能</td><td>可能</td></tr>
     *   <tr><td>SERIALIZABLE</td><td>不可能</td><td>不可能</td><td>不可能</td></tr>
     * </table>
     *
     * <p><b>SERIALIZABLE</b>：最高的事务隔离级别，通过强制事务串行执行来避免一切并发问题。
     * 代价是<b>并发性能最低</b>，因为多个事务不能同时操作同一张表。</p>
     *
     * <p><b>适用场景</b>：并发冲突严重、需要绝对数据一致性的场景（如金融账务）。
     * 一般场景不推荐使用，优先使用 REPEATABLE_READ 或 READ_COMMITTED。</p>
     */
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void serializableIsolationInsert() {
        for (int i = 0; i < 5; i++) {
            SysAnimalEntity animal = new SysAnimalEntity();
            animal.setName("串行化-鸟" + i);
            sysAnimalService.save(animal);
        }
        log.info(">>> SERIALIZABLE 隔离级别下插入完成");
    }
}
