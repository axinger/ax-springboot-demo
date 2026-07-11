package com.github.axinger.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 事务相关 Bean 配置
 *
 * <p>本配置类显式声明 {@link TransactionTemplate} Bean，用于编程式事务管理。</p>
 *
 * <h3>背景说明</h3>
 * <p>Spring Boot 的 {@code TransactionAutoConfiguration} 已经自动配置了：</p>
 * <ul>
 *   <li>{@code DataSourceTransactionManager} - 单数据源事务管理器（基于连接池）</li>
 *   <li>{@code TransactionTemplate} - 编程式事务模板的默认实例</li>
 * </ul>
 * <p>当需要自定义事务模板的属性（如默认隔离级别、超时时间、传播行为）时，
 * 可以在本配置类中额外声明专属的 Bean 实例。</p>
 *
 * <h3>在 Service 中使用示例</h3>
 * <pre>
 *   &#64;Autowired
 *   private TransactionTemplate transactionTemplate;
 *
 *   public void doWork() {
 *       // 在 Lambda 中写业务逻辑
 *       // 模板自动管理事务的开启、提交、回滚
 *       transactionTemplate.execute(status -> {
 *           personService.save(person);
 *           sysAnimalService.save(animal);
 *           return null;
 *       });
 *   }
 * </pre>
 *
 * @see TransactionTemplate
 * @see PlatformTransactionManager
 */
@Configuration
public class TransactionConfig {

    /**
     * 声明编程式事务模板 Bean。
     *
     * <p>通过构造器注入 {@link PlatformTransactionManager}（Spring Boot 自动装配的
     * {@code DataSourceTransactionManager}），构建一个可复用的 {@link TransactionTemplate} 实例。</p>
     *
     * <p>该模板实例的属性可以通过 setter 自由修改：</p>
     * <ul>
     *   <li>setPropagationBehavior / setPropagationBehaviorName - 设置传播行为</li>
     *   <li>setIsolationLevel / setIsolationLevelName - 设置隔离级别</li>
     *   <li>setTimeout - 设置超时秒数</li>
     *   <li>setReadOnly - 设置是否为只读事务</li>
     * </ul>
     *
     * @param transactionManager Spring Boot 自动配置的 {@link PlatformTransactionManager}
     * @return 已配置好默认属性的 {@link TransactionTemplate} 实例
     */
    @Bean
    public TransactionTemplate transactionTemplate(PlatformTransactionManager transactionManager) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);

        // ---- 默认事务属性配置（可按需修改） ----

        // 传播行为：PROPAGATION_REQUIRED（Spring 默认值）
        // 含义：如果当前存在事务，则加入该事务；如果当前没有事务，则创建一个新事务
        template.setPropagationBehaviorName("PROPAGATION_REQUIRED");

        // 隔离级别：ISOLATION_DEFAULT（Spring 默认值）
        // 含义：使用底层数据库的默认隔离级别（MySQL InnoDB 默认为 REPEATABLE READ）
        // 其他可选值：ISOLATION_READ_UNCOMMITTED / READ_COMMITTED / REPEATABLE_READ / SERIALIZABLE
        template.setIsolationLevelName("ISOLATION_DEFAULT");

        // 取消下面注释可设置全局事务超时时间（单位：秒）
        // 如果事务执行总时长超过此值，Spring 会自动回滚
        // template.setTimeout(30);

        // 取消下面注释可设置默认只读事务（通常用于纯查询场景）
        // 只读事务中执行 INSERT/UPDATE/DELETE 会抛出异常
        // template.setReadOnly(false);

        return template;
    }
}
