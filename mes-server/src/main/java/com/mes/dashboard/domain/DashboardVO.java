package com.mes.dashboard.domain;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class DashboardVO {

    @Data
    public static class ProductionDashboardData {
        private Long totalWorkOrders;
        private Long inProcessWorkOrders;
        private Long completedWorkOrders;
        private Long overdueWorkOrders;
        private BigDecimal todayGoodQty;
        private BigDecimal todayDefectQty;
        private BigDecimal todayYield;
        private List<LineProgressItem> lineProgressList;
    }

    @Data
    public static class LineProgressItem {
        private Long lineId;
        private String lineName;
        private Long workOrderId;
        private String workOrderNo;
        private String productName;
        private BigDecimal planQty;
        private BigDecimal reportedQty;
        private BigDecimal progressPercent;
        private String status;
    }

    @Data
    public static class QualityDashboardData {
        private BigDecimal todayDefectQty;
        private Long todayDefectCount;
        private List<DefectTopItem> defectTopList;
    }

    @Data
    public static class DefectTopItem {
        private String defectCode;
        private String defectName;
        private BigDecimal totalQty;
    }

    @Data
    public static class ExceptionDashboardData {
        private Long pendingCount;
        private Long acceptedCount;
        private Long processedCount;
        private Long timeoutCount;
    }

    @Data
    public static class LineStatusItem {
        private Long lineId;
        private String lineName;
        private Boolean busy;
        private Long workOrderId;
        private String workOrderNo;
        private String productName;
    }

    @Data
    public static class TrendItem {
        private String date;
        private BigDecimal planQty;
        private BigDecimal goodQty;
        private BigDecimal defectQty;
        private BigDecimal yield;
    }

    @Data
    public static class LineUtilizationItem {
        private Long lineId;
        private String lineName;
        private BigDecimal utilization;
        private String status;
    }

    @Data
    public static class DefectTopSummaryItem {
        private String code;
        private String name;
        private Long count;
        private BigDecimal totalQty;
    }
}