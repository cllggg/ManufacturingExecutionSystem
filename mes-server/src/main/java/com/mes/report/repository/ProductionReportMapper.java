package com.mes.report.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mes.report.domain.ProductionReportVO;
import com.mes.report.domain.entity.ProductionReportEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ProductionReportMapper extends BaseMapper<ProductionReportEntity> {

    /**
     * 分页查询报工列表（含工单号、产线名、操作员名等关联信息）
     * 通过 dataScope 三个参数实现行级过滤：均传 null 表示不过滤。
     *   - lineIdFilter : 只查该产线
     *   - teamIdFilter : 只查该产线下所有报工（通过 employee 关联 emp.team_id）
     *   - employeeIdFilter : 只查该员工
     * @deprecated V3.13 改用 pageReportWithDetails，避免内存分页
     */
    @Deprecated
    @Select("SELECT r.id, r.report_no, r.work_order_id, w.work_order_no, " +
            "r.operation_id, o.name AS operation_name, " +
            "r.line_id, l.name AS line_name, " +
            "r.station_id, r.equipment_id, eq.name AS equipment_name, " +
            "r.employee_id, e.name AS employee_name, " +
            "e.team_id AS employee_team_id, " +
            "r.report_qty, r.good_qty, r.defect_qty, " +
            "r.report_time, r.remark, r.created_by, u.real_name AS created_by_name, " +
            "r.created_time " +
            "FROM production_report r " +
            "LEFT JOIN work_order w ON r.work_order_id = w.id " +
            "LEFT JOIN operation o ON r.operation_id = o.id " +
            "LEFT JOIN production_line l ON r.line_id = l.id " +
            "LEFT JOIN equipment eq ON r.equipment_id = eq.id " +
            "LEFT JOIN employee e ON r.employee_id = e.id " +
            "LEFT JOIN sys_user u ON r.created_by = u.id " +
            "WHERE r.tenant_id = #{tenantId} " +
            "AND (CAST(#{workOrderId} AS BIGINT) IS NULL OR r.work_order_id = CAST(#{workOrderId} AS BIGINT)) " +
            "AND (CAST(#{employeeId} AS BIGINT) IS NULL OR r.employee_id = CAST(#{employeeId} AS BIGINT)) " +
            "AND (CAST(#{lineIdFilter} AS BIGINT) IS NULL OR r.line_id = CAST(#{lineIdFilter} AS BIGINT)) " +
            "AND (CAST(#{teamIdFilter} AS BIGINT) IS NULL OR e.team_id = CAST(#{teamIdFilter} AS BIGINT)) " +
            "AND (CAST(#{operationId} AS BIGINT) IS NULL OR r.operation_id = CAST(#{operationId} AS BIGINT)) " +
                "AND (CAST(#{equipmentId} AS BIGINT) IS NULL OR r.equipment_id = CAST(#{equipmentId} AS BIGINT)) " +
                "ORDER BY r.created_time DESC")
        List<ProductionReportVO> selectReportWithDetails(@Param("tenantId") String tenantId,
                                                        @Param("workOrderId") Long workOrderId,
                                                        @Param("employeeId") Long employeeId,
                                                        @Param("lineIdFilter") Long lineIdFilter,
                                                        @Param("teamIdFilter") Long teamIdFilter,
                                                        @Param("operationId") Long operationId,
                                                        @Param("equipmentId") Long equipmentId);

    /**
     * V3.13 - 数据库级分页查询报工列表（替代 selectReportWithDetails + 内存分页）
     */
    @Select("SELECT r.id, r.report_no, r.work_order_id, w.work_order_no, " +
            "r.operation_id, o.name AS operation_name, " +
            "r.line_id, l.name AS line_name, " +
            "r.station_id, r.equipment_id, eq.name AS equipment_name, " +
            "r.employee_id, e.name AS employee_name, " +
            "e.team_id AS employee_team_id, " +
            "r.report_qty, r.good_qty, r.defect_qty, " +
            "r.report_time, r.remark, r.created_by, u.real_name AS created_by_name, " +
            "r.created_time, r.lot_no " +
            "FROM production_report r " +
            "LEFT JOIN work_order w ON r.work_order_id = w.id " +
            "LEFT JOIN operation o ON r.operation_id = o.id " +
            "LEFT JOIN production_line l ON r.line_id = l.id " +
            "LEFT JOIN equipment eq ON r.equipment_id = eq.id " +
            "LEFT JOIN employee e ON r.employee_id = e.id " +
            "LEFT JOIN sys_user u ON r.created_by = u.id " +
            "WHERE r.tenant_id = #{tenantId} " +
            "AND (CAST(#{workOrderId} AS BIGINT) IS NULL OR r.work_order_id = CAST(#{workOrderId} AS BIGINT)) " +
            "AND (CAST(#{employeeId} AS BIGINT) IS NULL OR r.employee_id = CAST(#{employeeId} AS BIGINT)) " +
            "AND (CAST(#{lineIdFilter} AS BIGINT) IS NULL OR r.line_id = CAST(#{lineIdFilter} AS BIGINT)) " +
            "AND (CAST(#{teamIdFilter} AS BIGINT) IS NULL OR e.team_id = CAST(#{teamIdFilter} AS BIGINT)) " +
            "AND (CAST(#{operationId} AS BIGINT) IS NULL OR r.operation_id = CAST(#{operationId} AS BIGINT)) " +
            "AND (CAST(#{equipmentId} AS BIGINT) IS NULL OR r.equipment_id = CAST(#{equipmentId} AS BIGINT)) " +
            "AND (#{lotNo} IS NULL OR r.lot_no = #{lotNo}) " +
            "ORDER BY r.created_time DESC")
    IPage<ProductionReportVO> pageReportWithDetails(Page<ProductionReportVO> page,
                                                    @Param("tenantId") String tenantId,
                                                    @Param("workOrderId") Long workOrderId,
                                                    @Param("employeeId") Long employeeId,
                                                    @Param("lineIdFilter") Long lineIdFilter,
                                                    @Param("teamIdFilter") Long teamIdFilter,
                                                    @Param("operationId") Long operationId,
                                                    @Param("equipmentId") Long equipmentId,
                                                    @Param("lotNo") String lotNo);

    /** V4.0 Dashboard 数据口径修正：按报工日期聚合良品/不良/总数 */
    @Select("SELECT DATE(report_time) AS report_date, " +
            "SUM(report_qty) AS total_qty, SUM(good_qty) AS good_qty, SUM(defect_qty) AS defect_qty " +
            "FROM production_report WHERE tenant_id = #{tenantId} " +
            "AND report_time >= #{from} AND report_time < #{to} " +
            "GROUP BY DATE(report_time) ORDER BY report_date")
    List<java.util.Map<String, Object>> aggregateByDate(@Param("tenantId") String tenantId,
                                                         @Param("from") java.time.LocalDateTime from,
                                                         @Param("to") java.time.LocalDateTime to);

    /** V4.1 计算本月平均工时（小时），基于报工记录的时间跨度 */
    @Select("SELECT COALESCE(ROUND(AVG(EXTRACT(EPOCH FROM (r.report_time - w.actual_start_time)) / 3600.0)::numeric, 2), 0) " +
            "FROM production_report r " +
            "JOIN work_order w ON r.work_order_id = w.id AND w.actual_start_time IS NOT NULL " +
            "WHERE r.tenant_id = #{tenantId} AND r.report_time >= #{monthStart}")
    java.math.BigDecimal calcAvgWorkHoursMonth(@Param("tenantId") String tenantId,
                                                @Param("monthStart") java.time.LocalDateTime monthStart);
}