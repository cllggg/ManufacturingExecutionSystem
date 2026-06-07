package com.mes.traceability.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 追溯查询服务
 * 将 Controller 中的业务逻辑下沉到 Service 层，便于复用和测试
 */
@Service
@RequiredArgsConstructor
public class TraceabilityService {

    private final WorkOrderMapper workOrderMapper;
    private final ProductionLineMapper productionLineMapper;
    private final ProductionReportMapper reportMapper;
    private final QualityDefectMapper defectMapper;
    private final ExceptionRecordMapper exceptionMapper;

    /**
     * 按工单号正向追溯
     */
    public Map<String, Object> traceByWorkOrderNo(String workOrderNo) {
        WorkOrderEntity wo = workOrderMapper.selectOne(
                new LambdaQueryWrapper<WorkOrderEntity>()
                        .eq(WorkOrderEntity::getWorkOrderNo, workOrderNo)
                        .last("LIMIT 1"));
        if (wo == null) {
            return new HashMap<>();
        }
        return buildWorkOrderDetail(wo);
    }

    /**
     * 按序列号/批次号反向追溯
     */
    public Map<String, Object> traceBySerial(String serialNo) {
        Map<String, Object> result = new HashMap<>();
        QualityDefectEntity d = defectMapper.selectOne(
                new LambdaQueryWrapper<QualityDefectEntity>()
                        .like(QualityDefectEntity::getAttachmentUrl, serialNo)
                        .last("LIMIT 1"));
        if (d == null) {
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
        return result;
    }

    /**
     * 按产品ID追溯历史工单
     */
    public List<WorkOrderEntity> traceByProduct(Long productId) {
        return workOrderMapper.selectList(
                new LambdaQueryWrapper<WorkOrderEntity>()
                        .eq(WorkOrderEntity::getProductId, productId)
                        .orderByDesc(WorkOrderEntity::getCreatedTime));
    }

    /**
     * 组装工单 + 关联追溯数据
     */
    private Map<String, Object> buildWorkOrderDetail(WorkOrderEntity wo) {
        Map<String, Object> data = new HashMap<>();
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
            BigDecimal pct = reported.multiply(BigDecimal.valueOf(100))
                    .divide(plan, 1, java.math.RoundingMode.HALF_UP);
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