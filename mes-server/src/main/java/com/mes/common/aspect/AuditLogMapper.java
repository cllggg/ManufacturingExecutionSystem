package com.mes.common.aspect;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mes.system.domain.entity.AuditLogEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AuditLogMapper extends BaseMapper<AuditLogEntity> {
}