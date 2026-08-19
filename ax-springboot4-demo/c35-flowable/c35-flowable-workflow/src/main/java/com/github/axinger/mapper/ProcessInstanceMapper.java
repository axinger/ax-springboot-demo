package com.github.axinger.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.github.axinger.entity.ProcessInstanceEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 流程实例 Mapper
 *
 * @author xing
 */
@Mapper
public interface ProcessInstanceMapper extends BaseMapper<ProcessInstanceEntity> {

    /**
     * 根据流程实例ID查询
     *
     * @param processInstanceId 流程实例ID
     * @return 流程实例实体
     */
    @Select("SELECT * FROM wf_process_instance WHERE process_instance_id = #{processInstanceId} AND deleted = 0 LIMIT 1")
    ProcessInstanceEntity findByProcessInstanceId(@Param("processInstanceId") String processInstanceId);
}
