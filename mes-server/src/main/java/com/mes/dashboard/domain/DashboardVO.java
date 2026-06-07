package com.mes.dashboard.domain;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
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
        /** V4.1 今日计划产量（所有生产中工单 planQty 之和） */
        private BigDecimal todayPlanQty;
        /** V4.1 今日开工工单数 */
        private Long todayStartCount;
        /** V4.1 今日完工工单数 */
        private Long todayCompleteCount;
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
        /** V4.1 平均工时（小时） */
        private BigDecimal avgWorkHours;
        /** V4.1 返工率（%） */
        private BigDecimal reworkRate;
        /** V4.1 报废率（%） */
        private BigDecimal scrapRate;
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
        /** V4.1 异常准时关闭率（%） */
        private BigDecimal onTimeCloseRate;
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

    /** V3.7 工序维度的良率/产量/节拍统计(用于 Dashboard 工序良率柱图) */
    @Data
    public static class OperationQualityItem {
        private Long operationId;
        private String operationCode;
        private String operationName;
        private BigDecimal reportQty;
        private BigDecimal goodQty;
        private BigDecimal defectQty;
        private BigDecimal yieldRate;  // 0-100, 良品率百分比
        private Long reportCount;     // 报工次数
    }

    /**
     * V3.9 - 设备维度 OEE 评分项
     * OEE 简版定义: 质量(quality) × 利用率(utilization) × 100
     * - 质量 = goodQty / reportQty
     * - 利用率 = 该设备日均报工数 / 全部设备日均报工数中位数,封顶 1.0
     * (因系统暂未对接设备停机/计划运行时间表,本指标提供「设备间相对健康度」参考)
     */
    @Data
    public static class EquipmentOEEItem {
        private Long equipmentId;
        private String equipmentCode;
        private String equipmentName;
        private Long lineId;
        private String lineName;
        private BigDecimal reportQty;
        private BigDecimal goodQty;
        private BigDecimal defectQty;
        private BigDecimal qualityRate;   // 0-100
        private BigDecimal utilization;   // 0-1
        private BigDecimal oeeScore;      // 0-100 综合分
        private Long reportCount;
        private Long activeDays;         // 涉及的不同日报工天数
    }

    /**
     * V3.11 - 单设备 OEE 深钻
     * 包含设备基础信息 + 时间窗内日报工趋势 + 关联异常/不良计数
     */
    @Data
    public static class EquipmentOEEDetail {
        // 设备本体
        private Long equipmentId;
        private String equipmentCode;
        private String equipmentName;
        private Long lineId;
        private String lineName;
        private String status;          // active/maintain/scrapped
        private String spec;            // 设备规格
        // 期间汇总
        private Integer days;
        private BigDecimal totalReportQty;
        private BigDecimal totalGoodQty;
        private BigDecimal totalDefectQty;
        private BigDecimal qualityRate;     // 0-100
        private BigDecimal utilization;     // 0-1
        private BigDecimal oeeScore;        // 0-100
        private Long reportCount;
        private Long activeDays;
        private Long exceptionCount;        // 期间异常次数
        private Long defectCount;           // 期间不良记录数
        // 趋势
        private List<EquipmentOEETrendPoint> trend;
        // 最近 N 条异常
        private List<EquipmentOEEException> recentExceptions;
        // V3.12 同比/环比对比
        /** 上一窗口同期 OEE(同长度 days,紧邻该窗口之前) */
        private BigDecimal prevOeeScore;
        /** 上一窗口同期良品率 */
        private BigDecimal prevQualityRate;
        /** 上一窗口同期报工数 */
        private Long prevReportCount;
        /** OEE 同比/环比变化(百分点) */
        private BigDecimal oeeDelta;
        /** 良品率变化(百分点) */
        private BigDecimal qualityDelta;
    }

    @Data
    public static class EquipmentOEETrendPoint {
        private String date;           // yyyy-MM-dd
        private BigDecimal reportQty;
        private BigDecimal goodQty;
        private BigDecimal defectQty;
        private BigDecimal qualityRate;
        private BigDecimal oeeScore;
    }

    @Data
    public static class EquipmentOEEException {
        private Long id;
        private String exceptionNo;
        private String typeName;       // 异常类型名
        private String level;          // L1-L4
        private String status;         // open/handling/closed
        private LocalDateTime createdTime;
    }
}