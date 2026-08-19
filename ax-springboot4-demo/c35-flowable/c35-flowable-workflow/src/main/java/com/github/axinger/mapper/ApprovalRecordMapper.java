package com.github.axinger.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.github.axinger.entity.ApprovalRecordEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 审批记录 Mapper
 *
 * @author xing
 */
@Mapper
public interface ApprovalRecordMapper extends BaseMapper<ApprovalRecordEntity> {
}
