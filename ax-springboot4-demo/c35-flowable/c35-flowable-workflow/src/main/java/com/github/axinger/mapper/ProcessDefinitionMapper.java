package com.github.axinger.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.github.axinger.entity.ProcessDefinitionEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 流程定义扩展 Mapper
 *
 * @author xing
 */
@Mapper
public interface ProcessDefinitionMapper extends BaseMapper<ProcessDefinitionEntity> {
}
