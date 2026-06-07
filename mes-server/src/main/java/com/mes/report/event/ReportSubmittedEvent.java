package com.mes.report.event;

import com.mes.report.domain.entity.ProductionReportEntity;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 报工提交事件 - 用于解耦报工与不良创建的循环依赖
 * 在报工事务提交后发布，由监听器异步创建不良记录
 */
@Data
@AllArgsConstructor
public class ReportSubmittedEvent {
    private ProductionReportEntity report;
    private BigDecimal defectQty;
    private Long lineId;
    private Long stationId;
    private Long equipmentId;
    private String lotNo;
    private String workOrderNo;
}