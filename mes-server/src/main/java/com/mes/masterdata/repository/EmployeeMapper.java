package com.mes.masterdata.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mes.masterdata.domain.entity.EmployeeEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface EmployeeMapper extends BaseMapper<EmployeeEntity> {}
