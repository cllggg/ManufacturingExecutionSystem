package com.mes.recall.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mes.recall.domain.entity.RecallRecordEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RecallRecordMapper extends BaseMapper<RecallRecordEntity> {
}
