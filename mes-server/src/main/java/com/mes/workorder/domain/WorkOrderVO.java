package com.mes.workorder.domain;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class WorkOrderVO {

    private Long id;
    private String workOrderNo;
    private Long productId;
    private String productCode;
    private String productName;
    private Long routingId;
    private String routingName;
    private BigDecimal planQty;
    private BigDecimal reportedQty;
    private BigDecimal goodQty;
    private BigDecimal defectQty;
    private Long lineId;
    private String lineName;
    private Long stationId;
    private Long teamId;
    private String teamName;
    private String priority;
    private String priorityLabel;
    private String status;
    private String statusLabel;
    private LocalDateTime planStartTime;
    private LocalDateTime planEndTime;
    private LocalDateTime actualStartTime;
    private LocalDateTime actualEndTime;
    private String pauseReason;
    /** V4.0 暂停类型：material_shortage, equipment_fault, quality_issue, manpower_shortage, other */
    private String pauseType;
    private String cancelReason;
    private String remark;
    private String source;
    private String createdByName;
    private LocalDateTime createdTime;
    private Integer version;
    private BigDecimal progressPercent;
    private BigDecimal overreportRatio;
    /** V3.3 批次号 */
    private String lotNo;
    /** V3.7 工艺路线进度(列表展示用,按需懒加载) */
    private RoutingProgressVO routingProgress;
}