package com.mes.material.controller;

import com.mes.common.response.R;
import com.mes.material.domain.entity.MaterialConsumptionEntity;
import com.mes.material.service.MaterialConsumptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 物料消耗控制器 - V4.1
 * 提供物料消耗记录查询、按工单/报工汇总、偏差分析等接口
 */
@RestController
@RequiredArgsConstructor
public class MaterialConsumptionController {

    private final MaterialConsumptionService materialConsumptionService;

    /**
     * 按报工记录查询物料消耗
     */
    @GetMapping("/api/v1/reports/{reportId}/materials")
    @PreAuthorize("hasAuthority('report:view') or hasAuthority('*:*:*')")
    public R<List<MaterialConsumptionEntity>> listByReport(@PathVariable Long reportId) {
        return R.ok(materialConsumptionService.getByReportId(reportId));
    }

    /**
     * 按工单查询物料消耗列表
     */
    @GetMapping("/api/v1/work-orders/{workOrderId}/materials")
    @PreAuthorize("hasAuthority('workOrder:view') or hasAuthority('*:*:*')")
    public R<List<Map<String, Object>>> listByWorkOrder(@PathVariable Long workOrderId) {
        return R.ok(materialConsumptionService.sumByWorkOrder(workOrderId));
    }

    /**
     * 按工单查询物料消耗偏差（投入产出分析）
     */
    @GetMapping("/api/v1/work-orders/{workOrderId}/material-deviation")
    @PreAuthorize("hasAuthority('workOrder:view') or hasAuthority('*:*:*')")
    public R<List<Map<String, Object>>> deviationByWorkOrder(@PathVariable Long workOrderId) {
        return R.ok(materialConsumptionService.deviationByWorkOrder(workOrderId));
    }
}