package com.github.axinger.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.github.axinger.domain.Person;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * Person 数据访问层
 *
 * <p>继承 MyBatis-Plus 的 {@link BaseMapper} 获得通用 CRUD 能力，
 * 额外定义了自定义 SQL 方法用于多线程事务场景演示：</p>
 * <ul>
 *   <li>{@link #selectForUpdate} - SELECT ... FOR UPDATE（悲观锁）</li>
 *   <li>{@link #updateAgeById} - 直接按 ID 更新 age</li>
 *   <li>{@link #updateAgeByIdAndVersion} - 乐观锁更新的 SQL 部分（version = age）</li>
 * </ul>
 */
public interface PersonMapper extends BaseMapper<Person> {

    /**
     * 使用悲观锁查询：SELECT * FROM t_person WHERE id = #{id} FOR UPDATE
     *
     * <p><b>作用</b>：对匹配的行加上排他锁（X Lock），
     * 其他事务对该行的 SELECT FOR UPDATE、UPDATE、DELETE 都会被阻塞，
     * 直到当前事务提交或回滚释放锁。</p>
     *
     * <p><b>注意</b>：必须在事务内调用（{@code @Transactional} 或编程式事务），
     * 否则锁会在语句执行后立即释放（因为 autoCommit=true），失去锁的意义。</p>
     *
     * @param id 要锁定的行 ID
     * @return 锁定的 Person 记录，不存在返回 null
     */
    @Select("SELECT id, age, name FROM t_person WHERE id = #{id} FOR UPDATE")
    Person selectForUpdate(@Param("id") Long id);

    /**
     * 按 ID 更新 age 字段（直接更新，不加锁）
     *
     * @param id  要更新的行 ID
     * @param age 新的 age 值
     * @return 影响的行数（0 表示行不存在）
     */
    @Update("UPDATE t_person SET age = #{age} WHERE id = #{id}")
    int updateAgeById(@Param("id") Long id, @Param("age") Integer age);

    /**
     * 按 ID 更新 name 字段
     *
     * @param id   要更新的行 ID
     * @param name 新的 name 值
     * @return 影响的行数
     */
    @Update("UPDATE t_person SET name = #{name} WHERE id = #{id}")
    int updateNameById(@Param("id") Long id, @Param("name") String name);

    /**
     * 悲观锁 + 更新：先锁定行，再更新 age
     * 注意：实际使用时需要配合 selectForUpdate + 业务逻辑中的条件判断
     *
     * @param id  要更新的行 ID
     * @param age 新的 age 值
     * @return 影响的行数
     */
    @Update("UPDATE t_person SET age = #{age} WHERE id = #{id} FOR UPDATE")
    int updateAgeByIdForUpdate(@Param("id") Long id, @Param("age") Integer age);
}




