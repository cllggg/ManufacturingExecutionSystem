package com.mes.masterdata.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mes.masterdata.domain.entity.ProductionLineEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ProductionLineMapper extends BaseMapper<ProductionLineEntity> {}
