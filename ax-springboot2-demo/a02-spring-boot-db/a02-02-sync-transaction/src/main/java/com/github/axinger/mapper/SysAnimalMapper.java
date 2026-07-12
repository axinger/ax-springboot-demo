package com.github.axinger.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.github.axinger.domain.SysAnimalEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * SysAnimal 数据访问层
 *
 * <p>继承 MyBatis-Plus 的 {@link BaseMapper} 获得通用 CRUD 能力，
 * 额外定义了 TRUNCATE 和多线程场景演示用的自定义 SQL：</p>
 * <ul>
 *   <li>{@link #truncate} - 清空表（DDL 操作，无法回滚）</li>
 *   <li>{@link #selectForUpdate} - SELECT ... FOR UPDATE（悲观锁）</li>
 *   <li>{@link #updateNameById} - 按 ID 更新 name</li>
 *   <li>{@link #updateAgeById} - 按 ID 更新 age</li>
 * </ul>
 */
public interface SysAnimalMapper extends BaseMapper<SysAnimalEntity> {

    /**
     * 清空 sys_animal 表（TRUNCATE 是 DDL 操作）。
     *
     * <p><b>注意</b>：TRUNCATE 不属于事务性操作，无法通过事务回滚恢复数据。
     * 此方法主要用于测试前重置数据。</p>
     */
    @Select("TRUNCATE TABLE sys_animal;")
    void truncate();

    /**
     * 使用悲观锁查询：SELECT * FROM sys_animal WHERE id = #{id} FOR UPDATE
     *
     * <p><b>作用</b>：对匹配的行加上排他锁（X Lock），
     * 其他事务对该行的 UPDATE/DELETE/SELECT FOR UPDATE 都会被阻塞。
     * 必须在事务内调用，否则锁会立即释放。</p>
     *
     * @param id 要锁定的行 ID
     * @return 锁定的 SysAnimal 记录，不存在返回 null
     */
    @Select("SELECT id, name, age FROM sys_animal WHERE id = #{id} FOR UPDATE")
    SysAnimalEntity selectForUpdate(@Param("id") Long id);

    /**
     * 按 ID 更新 name 字段
     *
     * @param id   要更新的行 ID
     * @param name 新的 name 值
     * @return 影响的行数
     */
    @Update("UPDATE sys_animal SET name = #{name} WHERE id = #{id}")
    int updateNameById(@Param("id") Long id, @Param("name") String name);

    /**
     * 按 ID 更新 age 字段
     *
     * @param id  要更新的行 ID
     * @param age 新的 age 值
     * @return 影响的行数
     */
    @Update("UPDATE sys_animal SET age = #{age} WHERE id = #{id}")
    int updateAgeById(@Param("id") Long id, @Param("age") Integer age);
}
