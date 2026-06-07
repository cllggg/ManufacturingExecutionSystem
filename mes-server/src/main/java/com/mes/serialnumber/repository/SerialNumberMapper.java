package com.mes.serialnumber.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mes.serialnumber.domain.entity.SerialNumberEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SerialNumberMapper extends BaseMapper<SerialNumberEntity> {
}
