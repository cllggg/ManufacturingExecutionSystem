package com.mes.traceability.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mes.common.response.R;
import com.mes.exception.domain.entity.ExceptionRecordEntity;
import com.mes.exception.repository.ExceptionRecordMapper;
import com.mes.masterdata.domain.entity.ProductionLineEntity;
import com.mes.masterdata.repository.ProductionLineMapper;
import com.mes.quality.domain.entity.QualityDefectEntity;
import com.mes.quality.repository.QualityDefectMapper;
import com.mes.report.domain.entity.ProductionReportEntity;
import com.mes.report.repository.ProductionReportMapper;
import com.mes.workorder.domain.entity.WorkOrderEntity;
import com.mes.workorder.repository.WorkOrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 追溯查询接口
 * <p>支持工单号正向追溯、序列号反向追溯、产品维度追溯</p>
 */
@RestController
@RequestMapping("/api/v1/traceability")
@RequiredArgsConstructor
public class TraceabilityController {

    private final WorkOrderMapper workOrderMapper;
    private final ProductionLineMapper productionLineMapper;
    private final ProductionReportMapper reportMapper;
    private final QualityDefectMapper defectMapper;
    private final ExceptionRecordMapper exceptionMapper;

    /**
     * 按工单号正向追溯：返回工单详情 + 报工记录 + 不良记录 + 异常记录
     */
    @GetMapping("/{workOrderNo}")
    @PreAuthorize("hasAuthority('trace:view') or hasAuthority('*:*:*')")
    public R<Map<String, Object>> chain(@PathVariable String workOrderNo) {
        WorkOrderEntity wo = workOrderMapper.selectOne(
                new LambdaQueryWrapper<WorkOrderEntity>()
                        .eq(WorkOrderEntity::getWorkOrderNo, workOrderNo)
                        .last("LIMIT 1"));
        if (wo == null) {
            return R.ok(new HashMap<>());
        }
        Map<String, Object> data = buildWorkOrderDetail(wo);
        return R.ok(data);
    }

    /**
     * 反向追溯：根据序列号/批次号查工单（演示用，按 SN 模糊匹配异常/不良中的 attachmentUrl 字段）
     * <p>实际生产中应由序列号主数据表提供，本系统未建该表，因此用不良/异常表作为兜底</p>
     */
    @GetMapping("/serial/{serialNo}")
    @PreAuthorize("hasAuthority('trace:view') or hasAuthority('*:*:*')")
    public R<Map<String, Object>> bySerial(@PathVariable String serialNo) {
        Map<String, Object> result = new HashMap<>();
        // 尝试在不良表 attachment_url 中搜索
        QualityDefectEntity d = defectMapper.selectOne(
                new LambdaQueryWrapper<QualityDefectEntity>()
                        .like(QualityDefectEntity::getAttachmentUrl, serialNo)
                        .last("LIMIT 1"));
        if (d == null) {
            // 尝试在异常表 attachment_url 中搜索
            ExceptionRecordEntity e = exceptionMapper.selectOne(
                    new LambdaQueryWrapper<ExceptionRecordEntity>()
                            .like(ExceptionRecordEntity::getAttachmentUrl, serialNo)
                            .last("LIMIT 1"));
            if (e != null && e.getWorkOrderId() != null) {
                WorkOrderEntity wo = workOrderMapper.selectById(e.getWorkOrderId());
                if (wo != null) {
                    result = buildWorkOrderDetail(wo);
                    result.put("matchSource", "exception");
                }
            }
        } else if (d.getWorkOrderId() != null) {
            WorkOrderEntity wo = workOrderMapper.selectById(d.getWorkOrderId());
            if (wo != null) {
                result = buildWorkOrderDetail(wo);
                result.put("matchSource", "defect");
            }
        }
        if (result.isEmpty()) {
            result.put("serialNo", serialNo);
            result.put("notFound", true);
        }
        return R.ok(result);
    }

    /**
     * 产品维度追溯：列出该产品下所有历史工单
     */
    @GetMapping("/product/{productId}")
    @PreAuthorize("hasAuthority('trace:view') or hasAuthority('*:*:*')")
    public R<List<WorkOrderEntity>> byProduct(@PathVariable Long productId) {
        List<WorkOrderEntity> list = workOrderMapper.selectList(
                new LambdaQueryWrapper<WorkOrderEntity>()
                        .eq(WorkOrderEntity::getProductId, productId)
                        .orderByDesc(WorkOrderEntity::getCreatedTime));
        return R.ok(list);
    }

    /**
     * 组装工单 + 关联追溯数据
     */
    private Map<String, Object> buildWorkOrderDetail(WorkOrderEntity wo) {
        Map<String, Object> data = new HashMap<>();
        // 工单基础信息（前端 WorkOrderVO 字段命名）
        data.put("id", wo.getId());
        data.put("workOrderNo", wo.getWorkOrderNo());
        data.put("productId", wo.getProductId());
        data.put("productCode", wo.getProductCode());
        data.put("productName", wo.getProductName());
        data.put("planQty", wo.getPlanQty());
        data.put("reportedQty", wo.getReportedQty());
        data.put("goodQty", wo.getGoodQty());
        data.put("defectQty", wo.getDefectQty());
        data.put("lineId", wo.getLineId());
        data.put("status", wo.getStatus());
        data.put("priority", wo.getPriority());
        data.put("planStartTime", wo.getPlanStartTime());
        data.put("planEndTime", wo.getPlanEndTime());
        data.put("actualStartTime", wo.getActualStartTime());
        data.put("actualEndTime", wo.getActualEndTime());
        data.put("createdTime", wo.getCreatedTime());
        // 计算进度
        BigDecimal plan = wo.getPlanQty() == null ? BigDecimal.ZERO : wo.getPlanQty();
        BigDecimal reported = wo.getReportedQty() == null ? BigDecimal.ZERO : wo.getReportedQty();
        if (plan.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal pct = reported.multiply(BigDecimal.valueOf(100)).divide(plan, 1, java.math.RoundingMode.HALF_UP);
            data.put("progressPercent", pct);
        } else {
            data.put("progressPercent", BigDecimal.ZERO);
        }
        // 产线
        if (wo.getLineId() != null) {
            ProductionLineEntity line = productionLineMapper.selectById(wo.getLineId());
            if (line != null) {
                data.put("lineName", line.getName());
            }
        }
        // 报工记录
        List<ProductionReportEntity> reports = reportMapper.selectList(
                new LambdaQueryWrapper<ProductionReportEntity>()
                        .eq(ProductionReportEntity::getWorkOrderId, wo.getId())
                        .orderByAsc(ProductionReportEntity::getReportTime));
        data.put("reports", reports);
        // 不良记录
        List<QualityDefectEntity> defects = defectMapper.selectList(
                new LambdaQueryWrapper<QualityDefectEntity>()
                        .eq(QualityDefectEntity::getWorkOrderId, wo.getId())
                        .orderByDesc(QualityDefectEntity::getCreatedTime));
        data.put("defects", defects);
        // 异常记录
        List<ExceptionRecordEntity> exceptions = exceptionMapper.selectList(
                new LambdaQueryWrapper<ExceptionRecordEntity>()
                        .eq(ExceptionRecordEntity::getWorkOrderId, wo.getId())
                        .orderByDesc(ExceptionRecordEntity::getReportedTime));
        data.put("exceptions", exceptions);
        return data;
    }
}
