package com.mes.masterdata.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mes.masterdata.domain.entity.OperationEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OperationMapper extends BaseMapper<OperationEntity> {}
