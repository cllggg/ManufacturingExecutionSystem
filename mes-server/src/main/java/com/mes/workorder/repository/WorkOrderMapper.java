package com.mes.workorder.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mes.workorder.domain.entity.WorkOrderEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface WorkOrderMapper extends BaseMapper<WorkOrderEntity> {

    @Select("SELECT COALESCE(MAX(CAST(SUBSTRING(work_order_no, 11) AS INTEGER)), 0) " +
            "FROM work_order WHERE work_order_no LIKE 'WO' || #{datePrefix} || '%'")
    Integer getMaxSeqByDate(@Param("datePrefix") String datePrefix);

    @Update("UPDATE work_order SET status = #{targetStatus}, reported_qty = reported_qty + #{deltaReported}, " +
            "good_qty = good_qty + #{deltaGood}, defect_qty = defect_qty + #{deltaDefect}, " +
            "actual_start_time = COALESCE(actual_start_time, NOW()), " +
            "version = version + 1 WHERE id = #{id} AND version = #{version} AND status = #{currentStatus}")
    int updateQtyWithVersion(@Param("id") Long id,
                              @Param("version") Integer version,
                              @Param("currentStatus") String currentStatus,
                              @Param("targetStatus") String targetStatus,
                              @Param("deltaReported") java.math.BigDecimal deltaReported,
                              @Param("deltaGood") java.math.BigDecimal deltaGood,
                              @Param("deltaDefect") java.math.BigDecimal deltaDefect);

    @Update("UPDATE work_order SET status = #{targetStatus}, actual_end_time = NOW(), " +
            "updated_by = #{updatedBy}, updated_time = NOW(), " +
            "version = version + 1 WHERE id = #{id} AND version = #{version} AND status = #{currentStatus}")
    int updateStatusWithVersion(@Param("id") Long id,
                                @Param("version") Integer version,
                                @Param("currentStatus") String currentStatus,
                                @Param("targetStatus") String targetStatus,
                                @Param("updatedBy") Long updatedBy);

    /** 按状态统计工单数（当前租户） */
    @Select("SELECT status AS status, COUNT(*) AS cnt FROM work_order " +
            "WHERE tenant_id = #{tenantId} GROUP BY status")
    java.util.List<java.util.Map<String, Object>> countByStatus(@Param("tenantId") String tenantId);

    /** V4.0 统计工单的报工记录数 */
    @Select("SELECT COUNT(*) FROM production_report WHERE work_order_id = #{workOrderId}")
    Long countReportsByWorkOrder(@Param("workOrderId") Long workOrderId);
}