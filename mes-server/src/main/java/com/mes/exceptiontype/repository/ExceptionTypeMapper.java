package com.mes.exceptiontype.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mes.exceptiontype.domain.entity.ExceptionTypeEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ExceptionTypeMapper extends BaseMapper<ExceptionTypeEntity> {
}