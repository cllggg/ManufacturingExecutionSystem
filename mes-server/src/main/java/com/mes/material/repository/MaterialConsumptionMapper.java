package com.mes.material.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mes.material.domain.entity.MaterialConsumptionEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface MaterialConsumptionMapper extends BaseMapper<MaterialConsumptionEntity> {

    /** 按工单统计物料消耗汇总 */
    @Select("SELECT material_code, material_name, SUM(consumption_qty) AS total_qty, unit " +
            "FROM material_consumption WHERE work_order_id = #{workOrderId} " +
            "GROUP BY material_code, material_name, unit")
    List<Map<String, Object>> sumByWorkOrder(@Param("workOrderId") Long workOrderId);

    /** 按报工记录 ID 查询物料消耗列表 */
    @Select("SELECT * FROM material_consumption WHERE report_id = #{reportId}")
    List<MaterialConsumptionEntity> selectByReportId(@Param("reportId") Long reportId);

    /** 查询物料消耗偏差（实际 vs 标准） */
    @Select("SELECT material_code, material_name, " +
            "SUM(consumption_qty) AS actual_total, SUM(standard_qty) AS standard_total, " +
            "SUM(deviation_qty) AS deviation_total " +
            "FROM material_consumption WHERE work_order_id = #{workOrderId} " +
            "GROUP BY material_code, material_name")
    List<Map<String, Object>> deviationByWorkOrder(@Param("workOrderId") Long workOrderId);

    /** 删除报工关联的所有物料消耗记录 */
    @Delete("DELETE FROM material_consumption WHERE report_id = #{reportId}")
    int deleteByReportId(@Param("reportId") Long reportId);
}