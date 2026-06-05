package com.mes.exception.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mes.exception.domain.entity.ExceptionRecordEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ExceptionRecordMapper extends BaseMapper<ExceptionRecordEntity> {

    @Select("SELECT * FROM exception_record WHERE status IN ('pending', 'accepted') " +
            "AND timeout_at IS NOT NULL AND timeout_at <= NOW() AND timeout_notified = FALSE " +
            "ORDER BY timeout_at ASC LIMIT #{limit}")
    List<ExceptionRecordEntity> findTimeoutRecords(@Param("limit") int limit);

    @Update("UPDATE exception_record SET timeout_notified = TRUE WHERE id = #{id}")
    int markTimeoutNotified(@Param("id") Long id);
}