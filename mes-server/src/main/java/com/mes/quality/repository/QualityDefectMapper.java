package com.mes.quality.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mes.quality.domain.entity.QualityDefectEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface QualityDefectMapper extends BaseMapper<QualityDefectEntity> {

    /**
     * 不良代码TopN统计
     */
    @Select("SELECT qd.defect_code_id AS defectCodeId, dc.code AS defectCode, dc.name AS defectName, " +
            "dc.category AS defectCategory, SUM(qd.defect_qty) AS totalDefectQty, COUNT(*) AS defectCount " +
            "FROM quality_defect qd " +
            "LEFT JOIN defect_code dc ON qd.defect_code_id = dc.id " +
            "WHERE qd.tenant_id = #{tenantId} " +
            "GROUP BY qd.defect_code_id, dc.code, dc.name, dc.category " +
            "ORDER BY totalDefectQty DESC LIMIT #{topN}")
    List<Map<String, Object>> selectDefectTop(@Param("tenantId") String tenantId, @Param("topN") int topN);

    /**
     * 不良代码TopN统计（带时间窗口）
     */
    @Select("SELECT qd.defect_code_id AS defectCodeId, dc.code AS defectCode, dc.name AS defectName, " +
            "dc.category AS defectCategory, SUM(qd.defect_qty) AS totalDefectQty, COUNT(*) AS defectCount " +
            "FROM quality_defect qd " +
            "LEFT JOIN defect_code dc ON qd.defect_code_id = dc.id " +
            "WHERE qd.tenant_id = #{tenantId} AND qd.created_time >= #{since} " +
            "GROUP BY qd.defect_code_id, dc.code, dc.name, dc.category " +
            "ORDER BY totalDefectQty DESC LIMIT #{topN}")
    List<Map<String, Object>> selectDefectTopSince(@Param("tenantId") String tenantId,
                                                    @Param("since") LocalDateTime since,
                                                    @Param("topN") int topN);
}