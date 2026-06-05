package com.mes.recall.domain;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 批次追溯结果 VO
 * 由 RecallService.trace(lotNo) 返回
 * 包含该批次影响的所有工单/报工/不良/异常
 */
@Data
public class LotTraceVO {

    /** 批次号(主追溯键) */
    private String lotNo;

    /** 汇总统计 */
    private TraceSummary summary;

    /** 工单元单列表(冗余产品/产线/计划/已报工) */
    private List<WorkOrderItem> workOrders;

    /** 报工记录(冗余工单/数量/时间/操作员) */
    private List<ReportItem> reports;

    /** 不良记录(冗余代码/数量/严重度) */
    private List<DefectItem> defects;

    /** 异常记录(冗余类型/等级/状态) */
    private List<ExceptionItem> exceptions;

    @Data
    public static class TraceSummary {
        private int workOrderCount;
        private int reportCount;
        private int defectCount;
        private int exceptionCount;
        private BigDecimal totalReportedQty = BigDecimal.ZERO;
        private BigDecimal totalGoodQty = BigDecimal.ZERO;
        private BigDecimal totalDefectQty = BigDecimal.ZERO;
        private BigDecimal totalImpactQty = BigDecimal.ZERO;
    }

    @Data
    public static class WorkOrderItem {
        private Long id;
        private String workOrderNo;
        private String productCode;
        private String productName;
        private String lineName;
        private BigDecimal planQty;
        private BigDecimal reportedQty;
        private String status;
        private String priority;
    }

    @Data
    public static class ReportItem {
        private Long id;
        private String reportNo;
        private Long workOrderId;
        private String workOrderNo;
        private String productName;
        private String employeeName;
        private BigDecimal reportQty;
        private BigDecimal goodQty;
        private BigDecimal defectQty;
        private String reportTime;
    }

    @Data
    public static class DefectItem {
        private Long id;
        private String defectRecordNo;
        private String defectCode;
        private String defectName;
        private Long workOrderId;
        private String workOrderNo;
        private BigDecimal defectQty;
        private String severity;
        private String disposition;
        private String reworkStatus;
        private String createdTime;
    }

    @Data
    public static class ExceptionItem {
        private Long id;
        private String exceptionNo;
        private String exceptionType;
        private String exceptionLevel;
        private String currentLevel;
        private Long workOrderId;
        private String workOrderNo;
        private String status;
        private String rootCause;
        private String description;
        private String reportedTime;
    }
}
