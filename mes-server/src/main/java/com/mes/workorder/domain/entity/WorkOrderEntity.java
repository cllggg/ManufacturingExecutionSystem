package com.mes.workorder.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("work_order")
public class WorkOrderEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String workOrderNo;
    private Long productId;
    private String productCode;
    private String productName;
    private Long routingId;
    private BigDecimal planQty;
    private BigDecimal reportedQty;
    private BigDecimal goodQty;
    private BigDecimal defectQty;
    private Long lineId;
    private Long stationId;
    private Long teamId;
    private String priority;
    private String status;
    private LocalDateTime planStartTime;
    private LocalDateTime planEndTime;
    private LocalDateTime actualStartTime;
    private LocalDateTime actualEndTime;
    private String pauseReason;
    /** V4.0 暂停类型：material_shortage, equipment_fault, quality_issue, manpower_shortage, other */
    private String pauseType;
    /** V4.1 暂停前状态，用于恢复时精确还原 */
    private String prePauseStatus;
    private String cancelReason;
    private String remark;
    private String source;
    private String sourceId;
    private BigDecimal overreportRatio;
    /** 批次号（V3.3）用于批次级追溯与召回 */
    private String lotNo;
    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    private Long createdBy;
    private LocalDateTime createdTime;
    private Long updatedBy;
    private LocalDateTime updatedTime;

    @Version
    private Integer version;
}